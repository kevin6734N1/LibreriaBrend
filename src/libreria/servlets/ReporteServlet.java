package libreria.servlets;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import libreria.dao.ReporteDAO;
import libreria.models.Reportes;
import libreria.util.JsonUtil;

import java.io.IOException;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;

/**
 * ReporteServlet - Libreria Brenda
 * Expone en JSON los datos que reportes.jsp necesita para pintar los
 * graficos con Chart.js: stats, ventas por dia, pedidos por estado,
 * ventas por categoria, top productos, top clientes y clientes nuevos.
 *
 * Se serializa el JSON a mano (sin Gson/Jackson) para no depender de
 * librerias externas adicionales en el proyecto.
 *
 * Endpoint: GET /ReporteServlet?periodo=semana|mes|trimestre|anio
 */
@WebServlet("/ReporteServlet")
public class ReporteServlet extends HttpServlet {

    private final ReporteDAO reporteDAO = new ReporteDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json;charset=UTF-8");
        request.setCharacterEncoding("UTF-8");

        String periodo = request.getParameter("periodo");
        if (periodo == null) periodo = "mes";

        String fechaInicio = calcularFechaInicio(periodo);

        Reportes.Stats stats             = reporteDAO.obtenerStats(fechaInicio);
        List<Reportes.EtiquetaValor> ventas  = reporteDAO.ventasPorDia(fechaInicio);
        List<Reportes.EtiquetaValor> estados = reporteDAO.pedidosPorEstado();
        List<Reportes.EtiquetaValor> cats    = reporteDAO.ventasPorCategoria();
        List<Reportes.TopProducto>  topProd  = reporteDAO.topProductos(5);
        List<Reportes.TopCliente>   topCli  = reporteDAO.topClientes(5);
        List<Reportes.EtiquetaValor> clisMes = reporteDAO.clientesNuevosPorMes();

        StringBuilder json = new StringBuilder();
        json.append("{");
        json.append("\"stats\":").append(statsAJson(stats)).append(",");
        json.append("\"ventasPorDia\":").append(etiquetasAJson(ventas)).append(",");
        json.append("\"pedidosPorEstado\":").append(etiquetasAJson(estados)).append(",");
        json.append("\"ventasPorCategoria\":").append(etiquetasAJson(cats)).append(",");
        json.append("\"topProductos\":").append(topProductosAJson(topProd)).append(",");
        json.append("\"topClientes\":").append(topClientesAJson(topCli)).append(",");
        json.append("\"clientesNuevosPorMes\":").append(etiquetasAJson(clisMes));
        json.append("}");

        try (PrintWriter out = response.getWriter()) {
            out.print(json.toString());
        }
    }

    /** Calcula la fecha de inicio segun el periodo seleccionado (formato yyyy-MM-dd). */
    private String calcularFechaInicio(String periodo) {
        Calendar cal = Calendar.getInstance();
        switch (periodo) {
            case "semana":     cal.add(Calendar.DAY_OF_MONTH, -7); break;
            case "trimestre":  cal.add(Calendar.MONTH, -3);        break;
            case "anio":       cal.add(Calendar.YEAR, -1);         break;
            case "mes":
            default:           cal.add(Calendar.MONTH, -1);        break;
        }
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd");
        return fmt.format(cal.getTime());
    }

    // =================================================================
    //  HELPERS DE SERIALIZACION JSON (manual, sin librerias externas)
    // =================================================================

    private String statsAJson(Reportes.Stats s) {
        return "{\"pedidos\":" + s.getPedidos()
                + ",\"ingresos\":" + s.getIngresos()
                + ",\"ticket\":" + s.getTicket()
                + ",\"clientesNuevos\":" + s.getClientesNuevos() + "}";
    }

    private String etiquetasAJson(List<Reportes.EtiquetaValor> lista) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < lista.size(); i++) {
            if (i > 0) sb.append(",");
            Reportes.EtiquetaValor e = lista.get(i);
            sb.append("{\"label\":\"").append(JsonUtil.escapar(e.getLabel())).append("\",")
              .append("\"valor\":").append(e.getValor()).append("}");
        }
        sb.append("]");
        return sb.toString();
    }

    private String topProductosAJson(List<Reportes.TopProducto> lista) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < lista.size(); i++) {
            if (i > 0) sb.append(",");
            Reportes.TopProducto p = lista.get(i);
            sb.append("{\"nombre\":\"").append(JsonUtil.escapar(p.getNombre())).append("\",")
              .append("\"unidades\":").append(p.getUnidades()).append(",")
              .append("\"ingresos\":").append(p.getIngresos()).append("}");
        }
        sb.append("]");
        return sb.toString();
    }

    private String topClientesAJson(List<Reportes.TopCliente> lista) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < lista.size(); i++) {
            if (i > 0) sb.append(",");
            Reportes.TopCliente c = lista.get(i);
            sb.append("{\"nombre\":\"").append(JsonUtil.escapar(c.getNombre())).append("\",")
              .append("\"pedidos\":").append(c.getPedidos()).append(",")
              .append("\"gastado\":").append(c.getGastado()).append("}");
        }
        sb.append("]");
        return sb.toString();
    }

}
