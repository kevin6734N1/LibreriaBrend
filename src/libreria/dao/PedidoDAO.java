package libreria.dao;

import libreria.models.Pedido;
import libreria.models.PedidoResumen;
import libreria.util.ConexionBD;

import java.sql.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * PedidoDAO - Libreria Brenda
 * Acceso a datos para las tablas "pedidos" y "pedido_items": las operaciones
 * transaccionales de dinero (crear/cancelar/cambiar estado) y las lecturas
 * de listados del cliente y del panel admin.
 *
 * Fase 4: las queries agregadas de reportes se movieron a ReporteDAO y los
 * Map&lt;String,Object&gt; fueron reemplazados por el DTO PedidoResumen.
 */
public class PedidoDAO {

    private static final Logger LOG = Logger.getLogger(PedidoDAO.class.getName());

    // =================================================================
    //  CRUD BASICO
    // =================================================================

    /**
     * Crea un pedido nuevo junto con sus items, dentro de una transaccion.
     * Antes de insertar los items, descuenta el stock de cada producto
     * (ProductoDAO.descontarStock, que ya trae su propia validacion
     * "stock >= cantidad" en el UPDATE). Si algun producto no tiene stock
     * suficiente, se hace rollback de todo el pedido y se lanza
     * StockInsuficienteException con el nombre del producto que fallo.
     *
     * @throws StockInsuficienteException si algun item pide mas stock del disponible
     * @throws CodigoPromoInvalidoException si el codigo promocional ya no se puede usar
     */
    public boolean crear(Pedido pedido, int clienteId, String codigoPromo) {
        String sqlPedido = "INSERT INTO pedidos (id, cliente_id, fecha, estado, subtotal, descuento, envio, total, direccion_entrega, metodo_pago) " +
                            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        String sqlItem = "INSERT INTO pedido_items (pedido_id, producto_id, cantidad, precio_unitario) " +
                          "VALUES (?, ?, ?, ?)";

        Connection con = null;
        try {
            con = ConexionBD.getConexion();
            con.setAutoCommit(false); // inicia transaccion

            try (PreparedStatement ps = con.prepareStatement(sqlPedido)) {
                ps.setString(1, pedido.getId());
                ps.setInt(2, clienteId);
                ps.setTimestamp(3, new Timestamp(pedido.getFecha().getTime()));
                ps.setString(4, pedido.getEstado().name());
                ps.setDouble(5, pedido.getSubtotal());
                ps.setDouble(6, pedido.getDescuento());
                ps.setDouble(7, pedido.getEnvio());
                // El total ya viene calculado (subtotal - descuento + envio) desde
                // Pedido.calcularTotal(); no se recalcula aquí para no perder el descuento.
                ps.setDouble(8, pedido.getTotal());
                ps.setString(9, pedido.getDireccionEntrega());
                ps.setString(10, pedido.getMetodoPago());
                ps.executeUpdate();
            }

            // Descontar stock ANTES de registrar los items: si algo no alcanza,
            // se aborta todo el pedido (ver catch de StockInsuficienteException).
            ProductoDAO productoDAO = new ProductoDAO();
            for (Pedido.ItemPedido item : pedido.getItems()) {
                int productoId = item.getProducto().getId();
                boolean hayStock = productoDAO.descontarStock(con, productoId, item.getCantidad());
                if (!hayStock) {
                    String nombre = productoDAO.obtenerNombre(con, productoId);
                    con.rollback();
                    throw new StockInsuficienteException(nombre, item.getCantidad());
                }
            }

            try (PreparedStatement ps = con.prepareStatement(sqlItem)) {
                for (Pedido.ItemPedido item : pedido.getItems()) {
                    ps.setString(1, pedido.getId());
                    ps.setInt(2, item.getProducto().getId());
                    ps.setInt(3, item.getCantidad());
                    ps.setDouble(4, item.getPrecioUnitario());
                    ps.addBatch();
                }
                ps.executeBatch();
            }

            // Registrar el uso del codigo promocional en la MISMA transaccion: si la
            // PK (codigo, cliente_id) rechaza el insert, se revierte todo el pedido
            // (incluido el descuento de stock).
            if (codigoPromo != null && !codigoPromo.isEmpty()) {
                try {
                    new CodigoPromoDAO().registrarUso(con, codigoPromo, clienteId, pedido.getId());
                } catch (SQLIntegrityConstraintViolationException dupe) {
                    con.rollback();
                    throw new CodigoPromoInvalidoException("Este código ya fue usado o ya no es válido.");
                }
            }

            con.commit();
            return true;

        } catch (SQLException e) {
            if (con != null) {
                try { con.rollback(); } catch (SQLException ex) { LOG.log(Level.SEVERE, "Fallo el rollback", ex); }
            }
            LOG.log(Level.SEVERE, "Error de BD en PedidoDAO", e);
            return false;
        } finally {
            if (con != null) {
                try { con.setAutoCommit(true); } catch (SQLException ignored) {}
                ConexionBD.cerrar(con);
            }
        }
    }

    /** Lista todos los pedidos de un cliente especifico (para pedidos.jsp del cliente). */
    public List<PedidoResumen> listarPorCliente(int clienteId) {
        String sql = "SELECT p.id, p.fecha, p.estado, p.subtotal, p.descuento, p.envio, p.total, p.direccion_entrega, p.metodo_pago " +
                     "FROM pedidos p WHERE p.cliente_id = ? ORDER BY p.fecha DESC";
        return ejecutarLista(sql, true, clienteId);
    }

    private static final String SQL_PEDIDOS_ADMIN =
        "SELECT p.id, c.nombres, c.apellidos, p.fecha, p.estado, p.subtotal, p.descuento, p.envio, p.total, " +
        "p.direccion_entrega, p.metodo_pago " +
        "FROM pedidos p JOIN clientes c ON c.id = p.cliente_id ";

    /** Cuenta todos los pedidos (encabezado del panel admin, sin materializarlos). */
    public int contarTodos() {
        String sql = "SELECT COUNT(*) FROM pedidos";
        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error de BD en PedidoDAO", e);
        }
        return 0;
    }

    /** Una pagina de pedidos para el panel admin (sin items), mas recientes primero. */
    public List<PedidoResumen> listarPagina(int limite, int offset) {
        return ejecutarLista(SQL_PEDIDOS_ADMIN + "ORDER BY p.fecha DESC, p.id DESC LIMIT ? OFFSET ?", false, limite, offset);
    }

    /** Los ultimos pedidos para el dashboard admin (sin items). */
    public List<PedidoResumen> listarRecientes(int limite) {
        return ejecutarLista(SQL_PEDIDOS_ADMIN + "ORDER BY p.fecha DESC, p.id DESC LIMIT ?", false, limite);
    }

    /**
     * Mapea encabezados de pedidos (Fase 3: fusion de los dos ejecutarLista*
     * que duplicaban el mapeo). La columna "cliente" solo existe en el
     * SELECT del panel admin; cuando esta, se incluye.
     *
     * Con incluirItems=true, los items de TODOS los pedidos se cargan en
     * UNA sola query (adjuntarItems): antes era una query por pedido, el
     * N+1 del historial del cliente (auditoria #14).
     */
    private List<PedidoResumen> ejecutarLista(String sql, boolean incluirItems, Object... params) {
        List<PedidoResumen> lista = new ArrayList<>();
        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {

            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);

            try (ResultSet rs = ps.executeQuery()) {

                // La columna del nombre del cliente solo esta en el SELECT del
                // panel admin; findColumn no necesita fila actual.
                boolean hayCliente;
                try {
                    rs.findColumn("nombres");
                    hayCliente = true;
                } catch (SQLException sinColumnaCliente) {
                    hayCliente = false;
                }

                while (rs.next()) {
                    lista.add(mapear(rs, hayCliente));
                }
            }

            if (incluirItems) adjuntarItems(con, lista);
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "No se pudo listar pedidos", e);
        }
        return lista;
    }

    /** Mapper unico ResultSet -> PedidoResumen (Fase 4). */
    private static PedidoResumen mapear(ResultSet rs, boolean hayCliente) throws SQLException {
        PedidoResumen p = new PedidoResumen();
        p.setId(rs.getString("id"));
        if (hayCliente) {
            p.setCliente(rs.getString("nombres") + " " + rs.getString("apellidos"));
        }
        p.setFecha(rs.getTimestamp("fecha"));
        p.setEstado(rs.getString("estado"));
        p.setSubtotal(rs.getDouble("subtotal"));
        p.setDescuento(rs.getDouble("descuento"));
        p.setEnvio(rs.getDouble("envio"));
        p.setTotal(rs.getDouble("total"));
        p.setDireccion(rs.getString("direccion_entrega"));
        p.setPago(rs.getString("metodo_pago"));
        return p;
    }

    /**
     * Adjunta a cada pedido sus items con una sola query IN (...) para toda
     * la pagina, en vez de una query por pedido. Los pedidos sin items
     * quedan con lista vacia (el frontend siempre itera p.items).
     */
    private void adjuntarItems(Connection con, List<PedidoResumen> pedidos) throws SQLException {
        if (pedidos.isEmpty()) return;

        StringBuilder sql = new StringBuilder(
            "SELECT pi.pedido_id, pr.nombre, pr.imagen, pi.cantidad, pi.precio_unitario " +
            "FROM pedido_items pi JOIN productos pr ON pr.id = pi.producto_id WHERE pi.pedido_id IN (");
        for (int i = 0; i < pedidos.size(); i++) sql.append(i == 0 ? "?" : ",?");
        sql.append(")");

        Map<String, List<PedidoResumen.Item>> porPedido = new LinkedHashMap<>();
        try (PreparedStatement ps = con.prepareStatement(sql.toString())) {
            for (int i = 0; i < pedidos.size(); i++) ps.setString(i + 1, pedidos.get(i).getId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    PedidoResumen.Item it = new PedidoResumen.Item();
                    it.setNombre(rs.getString("nombre"));
                    it.setImg(rs.getString("imagen"));
                    it.setQty(rs.getInt("cantidad"));
                    it.setPrecio(rs.getDouble("precio_unitario"));
                    porPedido.computeIfAbsent(rs.getString("pedido_id"), k -> new ArrayList<>()).add(it);
                }
            }
        }
        for (PedidoResumen p : pedidos) {
            List<PedidoResumen.Item> items = porPedido.get(p.getId());
            if (items != null) p.setItems(items);
        }
    }

    // Estados en los que un pedido ya se considera una venta real y por lo
    // tanto debe tener su comprobante emitido (si todavia no lo tiene).
    private static final List<String> ESTADOS_VENTA_CONFIRMADA =
        List.of("CONFIRMADO", "ENVIADO", "ENTREGADO");

    /**
     * Cancela un pedido SOLO si pertenece al cliente indicado Y su estado
     * actual es PENDIENTE. Ambas condiciones van en el propio UPDATE (no en
     * un SELECT previo) para que la verificacion y el cambio sean atomicos:
     * asi no hay ventana entre "leer estado" y "escribir estado" en la que
     * otra peticion pueda colarse (ej. el admin confirmandolo justo en ese
     * instante).
     *
     * Los efectos de cancelar (D2: reponer stock + liberar cupon + anular
     * comprobante) son los mismos para cliente y admin: vive en
     * ejecutarCancelacion(), compartido con cambiarEstado.
     *
     * @return true si se cancelo (existia, era del cliente y estaba
     *         PENDIENTE); false si no existe, no es del cliente, o ya no
     *         esta en PENDIENTE (ya fue confirmado/enviado/entregado/
     *         cancelado antes).
     */
    public boolean cancelarPedidoCliente(String pedidoId, int clienteId) {
        return ejecutarCancelacion(
                pedidoId,
                "UPDATE pedidos SET estado = 'CANCELADO' " +
                "WHERE id = ? AND cliente_id = ? AND estado = 'PENDIENTE'",
                ps -> { ps.setString(1, pedidoId); ps.setInt(2, clienteId); });
    }

    /** Parametros del UPDATE de cancelacion (cada llamador impone su guard). */
    private interface ParametrosCancelacion {
        void aplicar(PreparedStatement ps) throws SQLException;
    }

    /**
     * Cancelacion transaccional unificada (D2): marca CANCELADO con el guard
     * que el llamador exige y, SOLO si el UPDATE afecto filas, repone el
     * stock, libera el cupon y anula el comprobante dentro de la MISMA
     * transaccion. Una cancelacion rechazada no toca inventario, cupones
     * ni comprobantes; reintentarla sobre un pedido ya cancelado es un
     * no-op (el UPDATE afecta 0 filas) y no infla el inventario.
     */
    private boolean ejecutarCancelacion(String pedidoId, String sqlUpdate, ParametrosCancelacion params) {
        String sqlItems = "SELECT producto_id, cantidad FROM pedido_items WHERE pedido_id = ?";
        String sqlReponerStock = "UPDATE productos SET stock = stock + ? WHERE id = ?";
        String sqlLiberaPromo = "DELETE FROM codigos_promo_usos WHERE pedido_id = ?";
        String sqlAnulaComprobante = "DELETE FROM comprobantes WHERE pedido_id = ?";

        Connection con = null;
        try {
            con = ConexionBD.getConexion();
            con.setAutoCommit(false);

            int filas = 0;
            try (PreparedStatement ps = con.prepareStatement(sqlUpdate)) {
                params.aplicar(ps);
                filas = ps.executeUpdate();
            }

            if (filas > 0) {
                // Reponer el stock que el pedido habia descontado al crearse.
                try (PreparedStatement ps = con.prepareStatement(sqlItems);
                     PreparedStatement reponer = con.prepareStatement(sqlReponerStock)) {
                    ps.setString(1, pedidoId);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            reponer.setInt(1, rs.getInt("cantidad"));
                            reponer.setInt(2, rs.getInt("producto_id"));
                            reponer.addBatch();
                        }
                    }
                    reponer.executeBatch();
                }

                // Liberar el codigo promocional usado por este pedido (si lo tuvo):
                // el cliente puede volver a usarlo.
                try (PreparedStatement ps = con.prepareStatement(sqlLiberaPromo)) {
                    ps.setString(1, pedidoId);
                    ps.executeUpdate();
                }

                // Anular el comprobante si existia (D5): la venta deja de
                // contar como ingreso en reportes. Al no existir transicion
                // CANCELADO -> CONFIRMADO (D1), un comprobante borrado no
                // puede reemitirse para un pedido cancelado.
                try (PreparedStatement ps = con.prepareStatement(sqlAnulaComprobante)) {
                    ps.setString(1, pedidoId);
                    ps.executeUpdate();
                }
            }

            con.commit();
            return filas > 0;

        } catch (SQLException e) {
            if (con != null) {
                try { con.rollback(); } catch (SQLException ex) { LOG.log(Level.SEVERE, "Fallo el rollback", ex); }
            }
            LOG.log(Level.SEVERE, "Error de BD en PedidoDAO", e);
            return false;
        } finally {
            if (con != null) {
                try { con.setAutoCommit(true); } catch (SQLException ignored) {}
                ConexionBD.cerrar(con);
            }
        }
    }

    /**
     * Cambia el estado de un pedido validandolo contra el enum (D1).
     * - Estado invalido o null -> false SIN tocar la BD (antes: NPE o
     *   SQLException segun el caso, y el servlet redirigia como exito).
     * - CANCELADO -> cancelacion transaccional unificada (D2): el admin
     *   cancela con los mismos efectos que el cliente, permitido solo
     *   desde PENDIENTE o CONFIRMADO (ENVIADO/ENTREGADO no se cancelan).
     * - CONFIRMADO/ENVIADO/ENTREGADO -> emite comprobante idempotente (D5).
     * - true solo si el UPDATE afecto filas.
     *
     * @param administradorId id del admin logueado que hizo el cambio (para
     *                        dejar registro de quien confirmo la venta). Null
     *                        si no aplica.
     */
    public boolean cambiarEstado(String pedidoId, String nuevoEstado, Integer administradorId) {
        Pedido.Estado destino = parsearEstado(nuevoEstado);
        if (destino == null || pedidoId == null || pedidoId.isEmpty()) {
            return false;
        }

        if (destino == Pedido.Estado.CANCELADO) {
            return ejecutarCancelacion(
                    pedidoId,
                    "UPDATE pedidos SET estado = 'CANCELADO' " +
                    "WHERE id = ? AND estado IN ('PENDIENTE', 'CONFIRMADO')",
                    ps -> ps.setString(1, pedidoId));
        }

        String sqlUpdate = "UPDATE pedidos SET estado = ? WHERE id = ?";
        String sqlTotal  = "SELECT total FROM pedidos WHERE id = ?";

        Connection con = null;
        try {
            con = ConexionBD.getConexion();
            con.setAutoCommit(false);

            int filas = 0;
            try (PreparedStatement ps = con.prepareStatement(sqlUpdate)) {
                ps.setString(1, destino.name());
                ps.setString(2, pedidoId);
                filas = ps.executeUpdate();
            }

            if (ESTADOS_VENTA_CONFIRMADA.contains(destino.name()) && filas > 0) {
                ComprobanteDAO comprobanteDAO = new ComprobanteDAO();
                if (!comprobanteDAO.existeParaPedido(con, pedidoId)) {
                    double total = 0;
                    try (PreparedStatement ps = con.prepareStatement(sqlTotal)) {
                        ps.setString(1, pedidoId);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) total = rs.getDouble("total");
                        }
                    }
                    comprobanteDAO.emitir(con, pedidoId, total, administradorId);
                }
            }

            con.commit();
            return filas > 0;

        } catch (SQLException e) {
            if (con != null) {
                try { con.rollback(); } catch (SQLException ex) { LOG.log(Level.SEVERE, "Fallo el rollback", ex); }
            }
            LOG.log(Level.SEVERE, "Error de BD en PedidoDAO", e);
            return false;
        } finally {
            if (con != null) {
                try { con.setAutoCommit(true); } catch (SQLException ignored) {}
                ConexionBD.cerrar(con);
            }
        }
    }

    /** Estado valido contra el enum, o null si el texto no es un estado real (D1). */
    private static Pedido.Estado parsearEstado(String s) {
        if (s == null) return null;
        try {
            return Pedido.Estado.valueOf(s.trim().toUpperCase());
        } catch (IllegalArgumentException noEsEstado) {
            return null;
        }
    }
}
