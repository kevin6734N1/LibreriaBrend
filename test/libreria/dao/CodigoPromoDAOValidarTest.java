package libreria.dao;

import libreria.util.ConexionBD;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Contratos del cupon (RF-08 / D4 del Sprint 0): vigencia, estado activo,
 * limite de un uso por cliente y regla anti-envio.
 *
 * Requiere DB_NAME=libreria_brenda_test con fixtures_test.sql cargados
 * (BIENVENIDA10 10%, LIBRO5 S/5 hasta 2030, VENCIDO20 20% vencido).
 * Cada test usa un cliente temporal propio; el "uso previo" se siembra
 * directo en codigos_promo_usos, que es exactamente lo que validar consulta.
 */
class CodigoPromoDAOValidarTest {

    private final CodigoPromoDAO dao = new CodigoPromoDAO();

    @BeforeAll
    static void verificarBaseDePruebas() {
        BaseDatosPruebas.asumirDisponible();
    }

    @Test
    void validarCuponVigente_aplicaElDescuentoEsperado() throws SQLException {
        String sufijo = String.valueOf(System.currentTimeMillis());
        int clienteId = -1;
        try (Connection con = ConexionBD.getConexion()) {
            clienteId = insertarCliente(con, sufijo);

            CodigoPromoDAO.Resultado r = dao.validar("BIENVENIDA10", clienteId, 50.00);

            assertTrue(r.ok, "10% de un carrito vigente debe aplicar");
            assertEquals(5.00, r.descuento, 0.001, "10% de S/50.00");
        } finally {
            limpiar(clienteId);
        }
    }

    @Test
    void validarCuponVencido_seRechazaConMotivo() throws SQLException {
        String sufijo = String.valueOf(System.currentTimeMillis());
        int clienteId = -1;
        try (Connection con = ConexionBD.getConexion()) {
            clienteId = insertarCliente(con, sufijo);

            CodigoPromoDAO.Resultado r = dao.validar("VENCIDO20", clienteId, 50.00);

            assertFalse(r.ok, "VENCIDO20 expiro en 2020");
            assertTrue(r.error.contains("venci"), "el motivo debe ser claro: " + r.error);
            assertEquals(0.00, r.descuento, 0.001, "rechazo sin descuento");
        } finally {
            limpiar(clienteId);
        }
    }

    @Test
    void validarCuponInexistente_seRechaza() throws SQLException {
        String sufijo = String.valueOf(System.currentTimeMillis());
        int clienteId = -1;
        try (Connection con = ConexionBD.getConexion()) {
            clienteId = insertarCliente(con, sufijo);

            CodigoPromoDAO.Resultado r = dao.validar("NOEXISTE99", clienteId, 50.00);

            assertFalse(r.ok);
            assertTrue(r.error.contains("no existe"), "el motivo debe ser claro: " + r.error);
        } finally {
            limpiar(clienteId);
        }
    }

    @Test
    void validarCuponYaUsadoPorElCliente_seRechaza() throws SQLException {
        String sufijo = String.valueOf(System.currentTimeMillis());
        int clienteId = -1;
        try (Connection con = ConexionBD.getConexion()) {
            clienteId = insertarCliente(con, sufijo);
            sembrarUsoPrevio(con, "BIENVENIDA10", clienteId);

            CodigoPromoDAO.Resultado r = dao.validar("BIENVENIDA10", clienteId, 50.00);

            assertFalse(r.ok, "un cupon es usable una sola vez por cliente (D4)");
            assertTrue(r.error.contains("Ya usaste"), "el motivo debe ser claro: " + r.error);
        } finally {
            limpiar(clienteId);
        }
    }

    @Test
    void validarCuponQueDejariaSinEnvioGratis_seRechaza() throws SQLException {
        String sufijo = String.valueOf(System.currentTimeMillis());
        int clienteId = -1;
        try (Connection con = ConexionBD.getConexion()) {
            clienteId = insertarCliente(con, sufijo);

            // Subtotal S/32 alcanzaba envio gratis; LIBRO5 lo deja en S/27 < S/30
            // y el cliente pagaria S/10 de envio que antes no pagaba (D3).
            CodigoPromoDAO.Resultado r = dao.validar("LIBRO5", clienteId, 32.00);

            assertFalse(r.ok, "el cupon no puede encarecer el envio");
            assertTrue(r.error.contains("env"), "el motivo debe explicar el envio: " + r.error);
        } finally {
            limpiar(clienteId);
        }
    }

    @Test
    void validarSobreCarritoVacio_seRechaza() throws SQLException {
        String sufijo = String.valueOf(System.currentTimeMillis());
        int clienteId = -1;
        try (Connection con = ConexionBD.getConexion()) {
            clienteId = insertarCliente(con, sufijo);

            CodigoPromoDAO.Resultado r = dao.validar("BIENVENIDA10", clienteId, 0.00);

            assertFalse(r.ok, "no hay nada que descontar");
            assertTrue(r.error.contains("vacío"), "el motivo debe ser claro: " + r.error);
        } finally {
            limpiar(clienteId);
        }
    }

    // =================================================================
    // Helpers
    // =================================================================

    private int insertarCliente(Connection con, String sufijo) throws SQLException {
        String sql = "INSERT INTO clientes (nombres, apellidos, dni, email, telefono, direccion, password_hash, activo) " +
                     "VALUES ('Cliente', 'Cupon Temporal', ?, ?, '900000999', 'Av. Prueba 1, Lima', " +
                     "'$2a$10$Svoeojut3iUXPxxUHN2Dm.YojMY7P6mYd.QaCGHrcpppsFSopIc9S', 1)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, "5" + sufijo.substring(Math.max(0, sufijo.length() - 7)));
            ps.setString(2, "cupon." + sufijo + "@test.local");
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /** Un uso previo del cupon por este cliente, tal como lo deja un pedido real. */
    private void sembrarUsoPrevio(Connection con, String codigo, int clienteId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "INSERT INTO codigos_promo_usos (codigo, cliente_id, pedido_id) VALUES (?, ?, 'PED-TEST-USO')")) {
            ps.setString(1, codigo);
            ps.setInt(2, clienteId);
            ps.executeUpdate();
        }
    }

    private void limpiar(int... ids) {
        try (Connection con = ConexionBD.getConexion()) {
            try (PreparedStatement clientes = con.prepareStatement(
                    "DELETE FROM clientes WHERE id = ?")) {
                for (int id : ids) {
                    if (id <= 0) continue;
                    clientes.setInt(1, id);
                    clientes.executeUpdate();
                }
            }
        } catch (SQLException ignored) {
            // La limpieza no debe ocultar el resultado del test.
        }
    }
}
