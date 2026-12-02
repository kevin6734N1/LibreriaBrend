package libreria.dao;

import libreria.models.Reportes;
import libreria.util.ConexionBD;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * ReporteDAO - Libreria Brenda
 * Queries agregadas para los graficos y rankings de reportes.jsp
 * (y los stats del dashboard del admin).
 *
 * Fase 4: se separo de PedidoDAO (transacciones <-> consultas) y devuelve
 * DTOs tipados (Reportes.Stats/EtiquetaValor/TopProducto/TopCliente) en
 * vez de Map&lt;String,Object&gt;.
 *
 * Regla D5: los ingresos SOLO cuentan pedidos con comprobante emitido;
 * un PENDIENTE no es una venta y un CANCELADO ya no lo es.
 */
public class ReporteDAO {

    private static final Logger LOG = Logger.getLogger(ReporteDAO.class.getName());

    /**
     * Stats generales del periodo: pedidos, ingresos, clientes nuevos y
     * ticket promedio. Ingresos/ticket solo sobre pedidos con comprobante.
     */
    public Reportes.Stats obtenerStats(String fechaInicio) {
        Reportes.Stats stats = new Reportes.Stats();
        String sqlPedidos =
            "SELECT COUNT(*) AS total_pedidos, COALESCE(SUM(p.total),0) AS ingresos, " +
            "COALESCE(AVG(p.total),0) AS ticket " +
            "FROM pedidos p INNER JOIN comprobantes c ON c.pedido_id = p.id " +
            "WHERE p.fecha >= ?";
        String sqlClientes =
            "SELECT COUNT(*) AS nuevos FROM clientes WHERE fecha_registro >= ?";

        try (Connection con = ConexionBD.getConexion()) {

            try (PreparedStatement ps = con.prepareStatement(sqlPedidos)) {
                ps.setString(1, fechaInicio);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        stats.setPedidos(rs.getInt("total_pedidos"));
                        stats.setIngresos(rs.getDouble("ingresos"));
                        stats.setTicket(rs.getDouble("ticket"));
                    }
                }
            }

            try (PreparedStatement ps = con.prepareStatement(sqlClientes)) {
                ps.setString(1, fechaInicio);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) stats.setClientesNuevos(rs.getInt("nuevos"));
                }
            }

        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "No se pudieron obtener los stats del periodo " + fechaInicio, e);
        }
        return stats;
    }

    /** Ventas por dia (solo con comprobante), para la linea "Ventas en el tiempo". */
    public List<Reportes.EtiquetaValor> ventasPorDia(String fechaInicio) {
        String sql = "SELECT DATE(p.fecha) AS dia, SUM(p.total) AS total " +
                     "FROM pedidos p INNER JOIN comprobantes c ON c.pedido_id = p.id " +
                     "WHERE p.fecha >= ? " +
                     "GROUP BY DATE(p.fecha) ORDER BY dia ASC";
        return listarEtiquetaValor(sql, fechaInicio);
    }

    /** Pedidos agrupados por estado, para la dona. */
    public List<Reportes.EtiquetaValor> pedidosPorEstado() {
        String sql = "SELECT estado, COUNT(*) AS cantidad FROM pedidos GROUP BY estado";
        return listarEtiquetaValor(sql, null);
    }

    /** Ingresos por categoria (vista_ventas_categoria). */
    public List<Reportes.EtiquetaValor> ventasPorCategoria() {
        String sql = "SELECT categoria, ingresos FROM vista_ventas_categoria ORDER BY ingresos DESC";
        return listarEtiquetaValor(sql, null);
    }

    /** Clientes nuevos por mes, para las barras. */
    public List<Reportes.EtiquetaValor> clientesNuevosPorMes() {
        String sql = "SELECT DATE_FORMAT(fecha_registro, '%Y-%m') AS mes, COUNT(*) AS cantidad " +
                     "FROM clientes GROUP BY mes ORDER BY mes ASC";
        return listarEtiquetaValor(sql, null);
    }

    /** Top productos mas vendidos (vista_top_productos). */
    public List<Reportes.TopProducto> topProductos(int limite) {
        String sql = "SELECT nombre, unidades_vendidas, ingresos_generados " +
                     "FROM vista_top_productos LIMIT ?";
        List<Reportes.TopProducto> lista = new ArrayList<>();
        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, limite);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new Reportes.TopProducto(
                            rs.getString("nombre"),
                            rs.getInt("unidades_vendidas"),
                            rs.getDouble("ingresos_generados")));
                }
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "No se pudo listar el top de productos", e);
        }
        return lista;
    }

    /** Top clientes por total gastado (vista_clientes_resumen). */
    public List<Reportes.TopCliente> topClientes(int limite) {
        String sql = "SELECT nombres, apellidos, total_pedidos, total_gastado " +
                     "FROM vista_clientes_resumen ORDER BY total_gastado DESC LIMIT ?";
        List<Reportes.TopCliente> lista = new ArrayList<>();
        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, limite);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new Reportes.TopCliente(
                            rs.getString("nombres") + " " + rs.getString("apellidos"),
                            rs.getInt("total_pedidos"),
                            rs.getDouble("total_gastado")));
                }
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "No se pudo listar el top de clientes", e);
        }
        return lista;
    }

    /** Helper de las queries de 2 columnas (label, valor), con o sin parametro. */
    private List<Reportes.EtiquetaValor> listarEtiquetaValor(String sql, String param) {
        List<Reportes.EtiquetaValor> lista = new ArrayList<>();
        try (Connection con = ConexionBD.getConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {

            if (param != null) ps.setString(1, param);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new Reportes.EtiquetaValor(rs.getString(1), rs.getDouble(2)));
                }
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Fallo una query de reporte", e);
        }
        return lista;
    }
}
