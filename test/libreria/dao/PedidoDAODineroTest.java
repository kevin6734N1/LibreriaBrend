package libreria.dao;

import libreria.models.Comprobante;
import libreria.models.Pedido;
import libreria.models.Producto;
import libreria.util.ConexionBD;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Red de seguridad del flujo de dinero (Fase 1 del refactor):
 * los tests materializan los contratos decididos en el Sprint 0
 * (docs/producto/sprint0/decisiones-negocio.md).
 *
 * Requiere DB_NAME=libreria_brenda_test con fixtures_test.sql cargados.
 * Usa productos fixture (1: precio 5.00 stock 100; 14: stock 0) y crea
 * clientes/pedidos temporales que se limpian al terminar; el stock de los
 * productos tocados se restaura a su valor de fixture.
 */
class PedidoDAODineroTest {

    // Fixtures de database/fixtures_test.sql sobre los que se monta todo.
    private static final int PROD_5_SOLES = 1;    // precio 5.00, stock 100
    private static final int PROD_SIN_STOCK = 14; // stock 0

    private final PedidoDAO dao = new PedidoDAO();

    @BeforeAll
    static void verificarBaseDePruebas() {
        BaseDatosPruebas.asumirDisponible();
    }

    // =================================================================
    // Contrato RF-09 / D6: crear con stock insuficiente -> rollback total
    // =================================================================

    @Test
    void crearConStockInsuficiente_haceRollbackTotalYNombraAlProducto() throws SQLException {
        String sufijo = String.valueOf(System.currentTimeMillis());
        int clienteId = -1;
        try (Connection con = ConexionBD.getConexion()) {
            clienteId = insertarCliente(con, sufijo);
            final int cid = clienteId;
            Pedido pedido = pedidoConItems(new ItemProd(PROD_5_SOLES, "Producto de prueba 01", 5.00, 3),
                                           new ItemProd(PROD_SIN_STOCK, "Producto sin stock", 15.00, 1));

            StockInsuficienteException fallo = assertThrows(StockInsuficienteException.class,
                    () -> dao.crear(pedido, cid, null));

            // El primer item SÍ tenia stock y se descontó dentro de la transacción:
            // el rollback debe devolverlo. Nada del pedido puede quedar en pie.
            assertTrue(fallo.getMessage().contains("Producto sin stock"),
                    "El error debe nombrar al producto sin stock: " + fallo.getMessage());
            assertFalse(pedidoExiste(con, pedido.getId()), "el rollback debe borrar el pedido");
            assertEquals(0, contarItems(con, pedido.getId()), "el rollback debe borrar los items");
            assertEquals(100, stock(con, PROD_5_SOLES), "el rollback debe reponer el stock descontado");
            assertEquals(0, stock(con, PROD_SIN_STOCK));
        } finally {
            limpiar(clienteId);
        }
    }

    // =================================================================
    // Contrato RF-11 / D2: cancelar (cliente) repone stock, libera cupon
    // =================================================================

    @Test
    void cancelarPedidoCliente_reponeStockLiberaCuponYNoDejaComprobante() throws SQLException {
        String sufijo = String.valueOf(System.currentTimeMillis());
        int clienteId = -1;
        try (Connection con = ConexionBD.getConexion()) {
            clienteId = insertarCliente(con, sufijo);
            Pedido pedido = pedidoConItems(new ItemProd(PROD_5_SOLES, "Producto de prueba 01", 5.00, 3));
            aplicarCupon(con, pedido, clienteId, "BIENVENIDA10");

            assertTrue(dao.crear(pedido, clienteId, "BIENVENIDA10"), "el pedido debe crearse");
            assertEquals(97, stock(con, PROD_5_SOLES), "crear descuenta el stock");
            assertEquals(1, contarUsosCupon(con, "BIENVENIDA10", clienteId), "el cupon queda consumido");

            assertTrue(dao.cancelarPedidoCliente(pedido.getId(), clienteId), "la cancelacion debe aplicar");

            assertEquals("CANCELADO", estadoPedido(con, pedido.getId()));
            assertEquals(100, stock(con, PROD_5_SOLES), "cancelar repone el stock completo");
            assertEquals(0, contarUsosCupon(con, "BIENVENIDA10", clienteId), "cancelar libera el cupon");
            assertEquals(0, contarComprobantes(con, pedido.getId()), "un PENDIENTE nunca emitio comprobante");
        } finally {
            limpiar(clienteId);
        }
    }

    @Test
    void cancelarPedidoCliente_rechazaPedidoAjenoSinEfectos() throws SQLException {
        String sufijo = String.valueOf(System.currentTimeMillis());
        int clienteA = -1;
        int clienteB = -1;
        try (Connection con = ConexionBD.getConexion()) {
            clienteA = insertarCliente(con, "7" + ultimosSiete(sufijo), "ajeno." + sufijo + ".a@test.local");
            clienteB = insertarCliente(con, "6" + ultimosSiete(sufijo), "ajeno." + sufijo + ".b@test.local");
            Pedido pedido = pedidoConItems(new ItemProd(PROD_5_SOLES, "Producto de prueba 01", 5.00, 2));
            assertTrue(dao.crear(pedido, clienteA, null), "el pedido de A debe crearse");

            assertFalse(dao.cancelarPedidoCliente(pedido.getId(), clienteB),
                    "B no puede cancelar el pedido de A");

            assertEquals("PENDIENTE", estadoPedido(con, pedido.getId()), "el pedido queda intacto");
            assertEquals(98, stock(con, PROD_5_SOLES), "el stock no se repone por un rechazo");
        } finally {
            limpiar(clienteA, clienteB);
        }
    }

    @Test
    void cancelarPedidoCliente_rechazaPedidoYaConfirmadoSinEfectos() throws SQLException {
        String sufijo = String.valueOf(System.currentTimeMillis());
        int clienteId = -1;
        try (Connection con = ConexionBD.getConexion()) {
            clienteId = insertarCliente(con, sufijo);
            Pedido pedido = pedidoConItems(new ItemProd(PROD_5_SOLES, "Producto de prueba 01", 5.00, 2));
            assertTrue(dao.crear(pedido, clienteId, null), "el pedido debe crearse");
            assertTrue(dao.cambiarEstado(pedido.getId(), "CONFIRMADO", 1), "el admin confirma");

            assertFalse(dao.cancelarPedidoCliente(pedido.getId(), clienteId),
                    "un CONFIRMADO no se cancela por la via del cliente (D1)");

            assertEquals("CONFIRMADO", estadoPedido(con, pedido.getId()));
            assertEquals(98, stock(con, PROD_5_SOLES), "el stock sigue comprometido con la venta");
            assertEquals(1, contarComprobantes(con, pedido.getId()), "la venta sigue respaldada");
        } finally {
            limpiar(clienteId);
        }
    }

    // =================================================================
    // Contrato D5: CONFIRMADO emite 1 comprobante, no duplica al repetir
    // =================================================================

    @Test
    void confirmarPedido_emiteUnSoloComprobanteYNoDuplicaAlRepetir() throws SQLException {
        String sufijo = String.valueOf(System.currentTimeMillis());
        int clienteId = -1;
        try (Connection con = ConexionBD.getConexion()) {
            clienteId = insertarCliente(con, sufijo);
            // 2 x S/5.00 = subtotal 10; envio S/10 por estar bajo el umbral; total S/20.
            Pedido pedido = pedidoConItems(new ItemProd(PROD_5_SOLES, "Producto de prueba 01", 5.00, 2));
            assertTrue(dao.crear(pedido, clienteId, null), "el pedido debe crearse");

            assertTrue(dao.cambiarEstado(pedido.getId(), "CONFIRMADO", 1));

            assertEquals(1, contarComprobantes(con, pedido.getId()), "exactamente un comprobante");
            Comprobante comprobante = comprobanteDe(con, pedido.getId());
            assertEquals(20.00, comprobante.getMonto(), 0.001, "el comprobante respalda el total");
            assertEquals("BOLETA", comprobante.getTipoComprobante());
            assertEquals("B001", comprobante.getSerie());
            assertTrue(comprobante.getNumeroCompleto().matches("B001-\\d{6}"),
                    "el correlativo es serie + 6 digitos (D5): " + comprobante.getNumeroCompleto());
            assertEquals(1, comprobante.getAdministradorId(), "registra quien confirmo la venta");

            assertTrue(dao.cambiarEstado(pedido.getId(), "ENVIADO", 1));
            assertEquals(1, contarComprobantes(con, pedido.getId()),
                    "avanzar a ENVIADO no debe emitir un segundo comprobante");
            assertEquals("ENVIADO", estadoPedido(con, pedido.getId()));
        } finally {
            limpiar(clienteId);
        }
    }

    // =================================================================
    // Contrato RF-08 / D4: cupon ya usado por el cliente -> rollback total
    // =================================================================

    @Test
    void crearConCuponYaUsadoPorElCliente_haceRollbackTotal() throws SQLException {
        String sufijo = String.valueOf(System.currentTimeMillis());
        int clienteId = -1;
        try (Connection con = ConexionBD.getConexion()) {
            clienteId = insertarCliente(con, sufijo);
            final int cid = clienteId;
            Pedido primero = pedidoConItems(new ItemProd(PROD_5_SOLES, "Producto de prueba 01", 5.00, 2));
            Pedido segundo = pedidoConItems(new ItemProd(PROD_5_SOLES, "Producto de prueba 01", 5.00, 1));
            aplicarCupon(con, primero, cid, "LIBRO5");
            aplicarCupon(con, segundo, cid, "LIBRO5");
            assertTrue(dao.crear(primero, cid, "LIBRO5"), "el primer uso del cupon es valido");

            CodigoPromoInvalidoException fallo = assertThrows(CodigoPromoInvalidoException.class,
                    () -> dao.crear(segundo, cid, "LIBRO5"));

            assertTrue(fallo.getMessage().contains("ya fue usado"),
                    "el rechazo debe explicarse al cliente: " + fallo.getMessage());
            assertFalse(pedidoExiste(con, segundo.getId()), "el rollback debe borrar el segundo pedido");
            assertEquals(0, contarItems(con, segundo.getId()), "el rollback debe borrar sus items");
            assertEquals(98, stock(con, PROD_5_SOLES),
                    "solo descuenta el primer pedido (2 unid.); el segundo se revierte completo");
            assertEquals(1, contarUsosCupon(con, "LIBRO5", clienteId),
                    "el cupon queda consumido una sola vez");
        } finally {
            limpiar(clienteId);
        }
    }

    // =================================================================
    // Contrato D2 (mitad admin): activo desde Fase 2, cuando
    // PedidoDAO unifico la cancelacion en un solo metodo transaccional.
    // Fue el "rojo congelado" de Fase 1 (fallo: expected 100, was 97).
    // =================================================================

    @Test
    void cancelarPedidoAdminConfirmado_mismosEfectosQueCliente() throws SQLException {
        String sufijo = String.valueOf(System.currentTimeMillis());
        int clienteId = -1;
        try (Connection con = ConexionBD.getConexion()) {
            clienteId = insertarCliente(con, sufijo);
            Pedido pedido = pedidoConItems(new ItemProd(PROD_5_SOLES, "Producto de prueba 01", 5.00, 3));
            aplicarCupon(con, pedido, clienteId, "BIENVENIDA10");
            assertTrue(dao.crear(pedido, clienteId, "BIENVENIDA10"), "el pedido debe crearse");
            assertTrue(dao.cambiarEstado(pedido.getId(), "CONFIRMADO", 1), "el admin confirma");

            assertTrue(dao.cambiarEstado(pedido.getId(), "CANCELADO", 1), "el admin cancela");

            assertEquals("CANCELADO", estadoPedido(con, pedido.getId()));
            assertEquals(100, stock(con, PROD_5_SOLES), "D2: cancelar admin repone el stock");
            assertEquals(0, contarUsosCupon(con, "BIENVENIDA10", clienteId), "D2: cancelar admin libera el cupon");
            assertEquals(0, contarComprobantes(con, pedido.getId()), "D2: cancelar admin anula el comprobante");
        } finally {
            limpiar(clienteId);
        }
    }

    // =================================================================
    // Contrato D1 / auditoria #3: cambiarEstado valida contra el enum,
    // no opera a ciegas y devuelve false si no aplico.
    // =================================================================

    @Test
    void cambiarEstadoConEstadoInvalidoONull_rechazaSinEfectos() throws SQLException {
        String sufijo = String.valueOf(System.currentTimeMillis());
        int clienteId = -1;
        try (Connection con = ConexionBD.getConexion()) {
            clienteId = insertarCliente(con, sufijo);
            Pedido pedido = pedidoConItems(new ItemProd(PROD_5_SOLES, "Producto de prueba 01", 5.00, 2));
            assertTrue(dao.crear(pedido, clienteId, null), "el pedido debe crearse");

            assertFalse(dao.cambiarEstado(pedido.getId(), "FOO", 1),
                    "un estado que no existe en el enum se rechaza (antes: exito a ciegas)");
            assertFalse(dao.cambiarEstado(pedido.getId(), null, 1),
                    "estado null se rechaza (antes: NullPointerException)");

            assertEquals("PENDIENTE", estadoPedido(con, pedido.getId()), "el pedido queda intacto");
            assertEquals(98, stock(con, PROD_5_SOLES), "el stock queda intacto");
            assertEquals(0, contarComprobantes(con, pedido.getId()), "no se emite nada");
        } finally {
            limpiar(clienteId);
        }
    }

    @Test
    void cambiarEstadoPedidoInexistente_devuelveFalseSinCrearNada() throws SQLException {
        try (Connection con = ConexionBD.getConexion()) {
            assertFalse(dao.cambiarEstado("PED-NO-EXISTE-9999", "CONFIRMADO", 1),
                    "cero filas afectadas = false (antes: true aunque no existiera)");

            assertEquals(0, contarComprobantes(con, "PED-NO-EXISTE-9999"),
                    "un comprobante para un pedido inexistente es un bug");
        }
    }

    @Test
    void cancelarPedidoAdminYaEnviadoONull_rechazaSinEfectos() throws SQLException {
        String sufijo = String.valueOf(System.currentTimeMillis());
        int clienteId = -1;
        try (Connection con = ConexionBD.getConexion()) {
            clienteId = insertarCliente(con, sufijo);
            Pedido pedido = pedidoConItems(new ItemProd(PROD_5_SOLES, "Producto de prueba 01", 5.00, 2));
            assertTrue(dao.crear(pedido, clienteId, null), "el pedido debe crearse");
            assertTrue(dao.cambiarEstado(pedido.getId(), "CONFIRMADO", 1), "se confirma");
            assertTrue(dao.cambiarEstado(pedido.getId(), "ENVIADO", 1), "se despacha");

            assertFalse(dao.cambiarEstado(pedido.getId(), "CANCELADO", 1),
                    "D1: un ENVIADO no se cancela (la mercaderia ya salio)");
            assertFalse(dao.cambiarEstado(null, "CANCELADO", 1), "pedido null se rechaza sin NPE");

            assertEquals("ENVIADO", estadoPedido(con, pedido.getId()));
            assertEquals(98, stock(con, PROD_5_SOLES), "la venta sigue comprometiendo el stock");
            assertEquals(1, contarComprobantes(con, pedido.getId()), "la venta sigue respaldada");
        } finally {
            limpiar(clienteId);
        }
    }

    // =================================================================
    // Helpers (mismo estilo que ClienteDAOPedidosTest)
    // =================================================================

    /** Item de prueba: producto fixture con su precio literal. */
    private record ItemProd(int id, String nombre, double precio, int cantidad) {}

    private Pedido pedidoConItems(ItemProd... items) {
        Pedido pedido = new Pedido();
        pedido.setDireccionEntrega("Av. Pruebas 100, Lima");
        pedido.setMetodoPago("Yape");
        List<Pedido.ItemPedido> lista = new ArrayList<>();
        for (ItemProd it : items) {
            Producto p = new Producto(it.id(), it.nombre(), "Fixture ficticio", it.precio(),
                                      100, "Cuadernos", "images/productos.png");
            lista.add(new Pedido.ItemPedido(p, it.cantidad()));
        }
        pedido.setItems(lista);
        pedido.calcularTotal();
        return pedido;
    }

    /**
     * Sigue el flujo real de PedidoServlet: validar() calcula el descuento y
     * este se congela en el pedido antes de persistir.
     */
    private void aplicarCupon(Connection con, Pedido pedido, int clienteId, String codigo) {
        double subtotal = 0;
        for (Pedido.ItemPedido it : pedido.getItems()) subtotal += it.getSubtotal();
        CodigoPromoDAO.Resultado r = new CodigoPromoDAO().validar(codigo, clienteId, subtotal);
        assertTrue(r.ok, "el cupon " + codigo + " debe ser valido aqui: " + r.error);
        pedido.setDescuento(r.descuento);
        pedido.calcularTotal();
    }

    private int insertarCliente(Connection con, String dni, String email) throws SQLException {
        String sql = "INSERT INTO clientes (nombres, apellidos, dni, email, telefono, direccion, password_hash, activo) " +
                     "VALUES ('Cliente', 'Dinero Temporal', ?, ?, '900000999', 'Av. Prueba 1, Lima', " +
                     "'$2a$10$Svoeojut3iUXPxxUHN2Dm.YojMY7P6mYd.QaCGHrcpppsFSopIc9S', 1)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, dni);
            ps.setString(2, email);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private int insertarCliente(Connection con, String sufijo) throws SQLException {
        return insertarCliente(con, "7" + ultimosSiete(sufijo), "dinero." + sufijo + "@test.local");
    }

    private boolean pedidoExiste(Connection con, String pedidoId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT 1 FROM pedidos WHERE id = ?")) {
            ps.setString(1, pedidoId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    private String estadoPedido(Connection con, String pedidoId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT estado FROM pedidos WHERE id = ?")) {
            ps.setString(1, pedidoId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getString(1);
            }
        }
    }

    private int stock(Connection con, int productoId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT stock FROM productos WHERE id = ?")) {
            ps.setInt(1, productoId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private int contarItems(Connection con, String pedidoId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT COUNT(*) FROM pedido_items WHERE pedido_id = ?")) {
            ps.setString(1, pedidoId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private int contarUsosCupon(Connection con, String codigo, int clienteId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT COUNT(*) FROM codigos_promo_usos WHERE codigo = ? AND cliente_id = ?")) {
            ps.setString(1, codigo);
            ps.setInt(2, clienteId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private int contarComprobantes(Connection con, String pedidoId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT COUNT(*) FROM comprobantes WHERE pedido_id = ?")) {
            ps.setString(1, pedidoId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private Comprobante comprobanteDe(Connection con, String pedidoId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT id, tipo_comprobante, serie, monto, administrador_id FROM comprobantes WHERE pedido_id = ?")) {
            ps.setString(1, pedidoId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                Comprobante c = new Comprobante();
                c.setId(rs.getInt("id"));
                c.setTipoComprobante(rs.getString("tipo_comprobante"));
                c.setSerie(rs.getString("serie"));
                c.setMonto(rs.getDouble("monto"));
                int admin = rs.getInt("administrador_id");
                c.setAdministradorId(rs.wasNull() ? null : admin);
                return c;
            }
        }
    }

    /** Borra los pedidos (cascada a items y comprobantes), los clientes y restaura el stock fixture. */
    private void limpiar(int... ids) {
        try (Connection con = ConexionBD.getConexion()) {
            try (PreparedStatement pedidos = con.prepareStatement(
                    "DELETE FROM pedidos WHERE cliente_id = ?")) {
                for (int id : ids) {
                    if (id <= 0) continue;
                    pedidos.setInt(1, id);
                    pedidos.executeUpdate();
                }
            }
            try (PreparedStatement clientes = con.prepareStatement(
                    "DELETE FROM clientes WHERE id = ?")) {
                for (int id : ids) {
                    if (id <= 0) continue;
                    clientes.setInt(1, id);
                    clientes.executeUpdate();
                }
            }
            // Los clientes temporales ya cayeron con sus usos de cupon (FK CASCADE);
            // el stock solo se restaura si un pedido quedo sin cancelar.
            try (Statement st = con.createStatement()) {
                st.executeUpdate("UPDATE productos SET stock = 100 WHERE id = " + PROD_5_SOLES + " AND stock <> 100");
            }
        } catch (SQLException ignored) {
            // La limpieza no debe ocultar el resultado del test.
        }
    }

    private String ultimosSiete(String valor) {
        return valor.substring(Math.max(0, valor.length() - 7));
    }
}
