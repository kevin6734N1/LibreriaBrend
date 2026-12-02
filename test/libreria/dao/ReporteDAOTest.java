package libreria.dao;

import libreria.models.Pedido;
import libreria.models.PedidoResumen;
import libreria.models.Producto;
import libreria.models.Reportes;
import libreria.util.ConexionBD;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Contratos de los reportes (Fase 4: ReporteDAO separado de PedidoDAO,
 * DTOs tipados). Regla D5: los ingresos SOLO cuentan pedidos con
 * comprobante; un PENDIENTE o CANCELADO nunca es ingreso.
 *
 * Requiere DB_NAME=libreria_brenda_test con fixtures cargados. Cada test
 * crea sus propias ventas confirmadas y las limpia al terminar; las
 * aserciones son por DELTA (antes vs despues) para no depender del
 * estado residual de otros tests.
 */
class ReporteDAOTest {

    private static final ZoneId ZONA_LIMA = ZoneId.of("America/Lima");
    private static final String DESDE_EL_INICIO = "2000-01-01";

    private final ReporteDAO reporteDAO = new ReporteDAO();
    private final PedidoDAO pedidoDAO = new PedidoDAO();

    @BeforeAll
    static void verificarBaseDePruebas() {
        BaseDatosPruebas.asumirDisponible();
    }

    @Test
    void obtenerStats_cuentaSoloVentasConComprobante() throws SQLException {
        String sufijo = String.valueOf(System.currentTimeMillis());
        int clienteId = -1;
        try (Connection con = ConexionBD.getConexion()) {
            clienteId = insertarCliente(con, sufijo);

            Reportes.Stats antes = reporteDAO.obtenerStats(DESDE_EL_INICIO);

            // PENDIENTE sin comprobante: NO debe mover los ingresos (D5).
            Pedido pendiente = pedidoConItems(2);
            assertTrue(pedidoDAO.crear(pendiente, clienteId, null), "el pedido debe crearse");

            // CONFIRMADO con comprobante: SI es venta real.
            Pedido confirmado = pedidoConItems(1);
            assertTrue(pedidoDAO.crear(confirmado, clienteId, null), "el pedido debe crearse");
            assertTrue(pedidoDAO.cambiarEstado(confirmado.getId(), "CONFIRMADO", 1), "se confirma");

            Reportes.Stats despues = reporteDAO.obtenerStats(DESDE_EL_INICIO);

            assertEquals(antes.getPedidos() + 1, despues.getPedidos(),
                    "solo el pedido con comprobante cuenta como venta");
            assertEquals(antes.getIngresos() + confirmado.getTotal(),
                    despues.getIngresos(), 0.001, "el ingreso es el total de la venta confirmada");
            assertTrue(despues.getTicket() > 0, "ticket promedio positivo");
        } finally {
            limpiar(clienteId);
        }
    }

    @Test
    void ventasPorDia_agrupaLaVentaDeHoy() throws SQLException {
        String sufijo = String.valueOf(System.currentTimeMillis());
        int clienteId = -1;
        try (Connection con = ConexionBD.getConexion()) {
            clienteId = insertarCliente(con, sufijo);

            Pedido confirmado = pedidoConItems(1);
            assertTrue(pedidoDAO.crear(confirmado, clienteId, null), "el pedido debe crearse");
            assertTrue(pedidoDAO.cambiarEstado(confirmado.getId(), "CONFIRMADO", 1), "se confirma");

            String hoy = LocalDate.now(ZONA_LIMA).toString();
            List<Reportes.EtiquetaValor> ventas = reporteDAO.ventasPorDia(DESDE_EL_INICIO);

            Reportes.EtiquetaValor filaDeHoy = ventas.stream()
                    .filter(v -> hoy.equals(v.getLabel()))
                    .findFirst().orElse(null);
            assertNotNull(filaDeHoy, "la venta de hoy aparece en el grafico de linea");
            assertTrue(filaDeHoy.getValor() >= confirmado.getTotal(),
                    "la fila de hoy acumula al menos la venta recien confirmada");
        } finally {
            limpiar(clienteId);
        }
    }

    @Test
    void pedidosPorEstado_devuelveLosEstadosReales() throws SQLException {
        String sufijo = String.valueOf(System.currentTimeMillis());
        int clienteId = -1;
        try (Connection con = ConexionBD.getConexion()) {
            clienteId = insertarCliente(con, sufijo);

            Pedido pendiente = pedidoConItems(1);
            assertTrue(pedidoDAO.crear(pendiente, clienteId, null), "el pedido debe crearse");
            Pedido confirmado = pedidoConItems(1);
            assertTrue(pedidoDAO.crear(confirmado, clienteId, null), "el pedido debe crearse");
            assertTrue(pedidoDAO.cambiarEstado(confirmado.getId(), "CONFIRMADO", 1), "se confirma");

            List<Reportes.EtiquetaValor> estados = reporteDAO.pedidosPorEstado();

            assertTrue(estados.stream().anyMatch(e -> "PENDIENTE".equals(e.getLabel())),
                    "la dona incluye los PENDIENTE");
            assertTrue(estados.stream().anyMatch(e -> "CONFIRMADO".equals(e.getLabel())),
                    "la dona incluye los CONFIRMADO");
        } finally {
            limpiar(clienteId);
        }
    }

    @Test
    void topYVentasPorCategoria_reflejanLaVentaConfirmada() throws SQLException {
        String sufijo = String.valueOf(System.currentTimeMillis());
        int clienteId = -1;
        try (Connection con = ConexionBD.getConexion()) {
            clienteId = insertarCliente(con, sufijo);

            // Producto fixture 1 (categoria Cuadernos, precio 5.00).
            Pedido confirmado = pedidoConItems(2);
            assertTrue(pedidoDAO.crear(confirmado, clienteId, null), "el pedido debe crearse");
            assertTrue(pedidoDAO.cambiarEstado(confirmado.getId(), "CONFIRMADO", 1), "se confirma");

            List<Reportes.TopProducto> top = reporteDAO.topProductos(5);
            Reportes.TopProducto productoFixture = top.stream()
                    .filter(p -> "Producto de prueba 01".equals(p.getNombre()))
                    .findFirst().orElse(null);
            assertNotNull(productoFixture, "el producto vendido entra al top");
            assertTrue(productoFixture.getUnidades() >= 2,
                    "las unidades acumulan las vendidas (D5: solo con comprobante)");

            List<Reportes.EtiquetaValor> porCategoria = reporteDAO.ventasPorCategoria();
            assertTrue(porCategoria.stream().anyMatch(c -> "Cuadernos".equals(c.getLabel())),
                    "la categoria del producto vendido aparece con ingresos");

            List<Reportes.TopCliente> topClientes = reporteDAO.topClientes(5);
            assertTrue(topClientes.stream().anyMatch(c -> c.getNombre().contains("Reportero Temporal")),
                    "el cliente de la venta confirmada entra al top");
        } finally {
            limpiar(clienteId);
        }
    }

    @Test
    void clientesNuevosPorMes_incluyeElMesActual() throws SQLException {
        String sufijo = String.valueOf(System.currentTimeMillis());
        int clienteId = -1;
        try (Connection con = ConexionBD.getConexion()) {
            clienteId = insertarCliente(con, sufijo);

            String mesActual = LocalDate.now(ZONA_LIMA).toString().substring(0, 7); // yyyy-MM
            List<Reportes.EtiquetaValor> meses = reporteDAO.clientesNuevosPorMes();

            assertTrue(meses.stream().anyMatch(m -> mesActual.equals(m.getLabel())),
                    "el cliente recien registrado aparece en su mes");
        } finally {
            limpiar(clienteId);
        }
    }

    @Test
    void listarPedidos_devuelveDTOConCamposCompletos() throws SQLException {
        // Contrato del DTO PedidoResumen (Fase 4): el panel admin recibe
        // cliente, montos y direccion sin casts ciegos de Map.
        String sufijo = String.valueOf(System.currentTimeMillis());
        int clienteId = -1;
        try (Connection con = ConexionBD.getConexion()) {
            clienteId = insertarCliente(con, sufijo);
            Pedido confirmado = pedidoConItems(1);
            assertTrue(pedidoDAO.crear(confirmado, clienteId, null), "el pedido debe crearse");
            assertTrue(pedidoDAO.cambiarEstado(confirmado.getId(), "CONFIRMADO", 1), "se confirma");

            List<PedidoResumen> recientes = pedidoDAO.listarRecientes(5);
            PedidoResumen fila = recientes.stream()
                    .filter(p -> confirmado.getId().equals(p.getId()))
                    .findFirst().orElse(null);
            assertNotNull(fila, "el pedido aparece en los recientes");
            assertEquals("Reportero Temporal", fila.getCliente(), "trae el nombre del cliente");
            assertEquals("CONFIRMADO", fila.getEstado());
            assertEquals(15.00, fila.getTotal(), 0.001, "1 x S/5 con envio S/10");
            assertNotNull(fila.getFecha());
        } finally {
            limpiar(clienteId);
        }
    }

    // =================================================================
    // Helpers
    // =================================================================

    private Pedido pedidoConItems(int cantidad) {
        Pedido pedido = new Pedido();
        pedido.setDireccionEntrega("Av. Pruebas 100, Lima");
        pedido.setMetodoPago("Yape");
        Producto p = new Producto(1, "Producto de prueba 01", "Fixture ficticio", 5.00,
                                  100, "Cuadernos", "images/productos.png");
        java.util.List<Pedido.ItemPedido> items = new java.util.ArrayList<>();
        items.add(new Pedido.ItemPedido(p, cantidad));
        pedido.setItems(items);
        pedido.calcularTotal();
        return pedido;
    }

    private int insertarCliente(Connection con, String sufijo) throws SQLException {
        String sql = "INSERT INTO clientes (nombres, apellidos, dni, email, telefono, direccion, password_hash, activo) " +
                     "VALUES ('Reportero', 'Temporal', ?, ?, '900000999', 'Av. Prueba 1, Lima', " +
                     "'$2a$10$Svoeojut3iUXPxxUHN2Dm.YojMY7P6mYd.QaCGHrcpppsFSopIc9S', 1)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, "4" + sufijo.substring(Math.max(0, sufijo.length() - 7)));
            ps.setString(2, "reportero." + sufijo + "@test.local");
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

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
            try (Statement st = con.createStatement()) {
                st.executeUpdate("UPDATE productos SET stock = 100 WHERE id = 1 AND stock <> 100");
            }
        } catch (SQLException ignored) {
            // La limpieza no debe ocultar el resultado del test.
        }
    }
}
