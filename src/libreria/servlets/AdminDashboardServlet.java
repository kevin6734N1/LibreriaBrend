package libreria.servlets;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Map;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import libreria.dao.ClienteDAO;
import libreria.dao.ComprobanteDAO;
import libreria.dao.PedidoDAO;
import libreria.dao.ReporteDAO;
import libreria.models.Comprobante;
import libreria.models.PedidoResumen;
import libreria.models.Reportes;

/**
 * AdminDashboardServlet - Libreria Brenda
 *
 * Fase 4: las queries que vivian en scriptlets de admin.jsp (5, una muerta)
 * y de admin-pedidos.jsp (paginacion + comprobantes) se movieron aqui; las
 * vistas quedaron en /WEB-INF/jsp/ y solo se llega a ellas por este servlet.
 * Los URL /admin.jsp y /admin-pedidos.jsp NO cambian: este servlet los
 * mapea exactos (gana al *.jsp del contenedor) y todos los links, el
 * AuthFilter y las suites de integracion siguen funcionando igual.
 */
@WebServlet(urlPatterns = {"/admin.jsp", "/admin-pedidos.jsp"})
public class AdminDashboardServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final int TAM_PAGINA = 20; // fijo en codigo: el request nunca puede cambiarlo

    private final PedidoDAO pedidoDAO = new PedidoDAO();
    private final ReporteDAO reporteDAO = new ReporteDAO();
    private final ClienteDAO clienteDAO = new ClienteDAO();
    private final ComprobanteDAO comprobanteDAO = new ComprobanteDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {

        if (req.getServletPath().endsWith("admin-pedidos.jsp")) {
            servirPedidos(req, res);
        } else {
            servirDashboard(req, res);
        }
    }

    /** Datos del dashboard: stats de hoy, pendientes, clientes y ultimos pedidos. */
    private void servirDashboard(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {

        // Stats: pedidos de hoy y ventas del dia.
        String hoy = new SimpleDateFormat("yyyy-MM-dd").format(new Date());
        Reportes.Stats statsHoy = reporteDAO.obtenerStats(hoy);

        int pedidosPendientes = 0;
        for (Reportes.EtiquetaValor ep : reporteDAO.pedidosPorEstado()) {
            if ("PENDIENTE".equals(ep.getLabel())) {
                pedidosPendientes = (int) ep.getValor();
                break;
            }
        }

        List<PedidoResumen> recientes = pedidoDAO.listarRecientes(5);

        req.setAttribute("pedidosHoy", statsHoy.getPedidos());
        req.setAttribute("ventasHoy", statsHoy.getIngresos());
        req.setAttribute("pedidosPendientes", pedidosPendientes);
        req.setAttribute("totalClientes", clienteDAO.contarTodos());
        req.setAttribute("recientes", recientes);

        req.getRequestDispatcher("/WEB-INF/jsp/admin.jsp").forward(req, res);
    }

    /** Datos de la pagina de pedidos: paginacion fija de 20 + comprobantes. */
    private void servirPedidos(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {

        int totalPedidos = pedidoDAO.contarTodos();
        int totalPaginas = Math.max(1, (totalPedidos + TAM_PAGINA - 1) / TAM_PAGINA);

        int pagina = 1;
        String pageParam = req.getParameter("page");
        if (pageParam != null) {
            try { pagina = Integer.parseInt(pageParam.trim()); } catch (NumberFormatException e) { pagina = 1; }
        }
        if (pagina < 1) pagina = 1;                        // ausente/invalido/0/negativo -> 1
        if (pagina > totalPaginas) pagina = totalPaginas;  // fuera de rango -> ultima

        List<PedidoResumen> pedidos = pedidoDAO.listarPagina(TAM_PAGINA, (pagina - 1) * TAM_PAGINA);

        List<String> pedidoIds = pedidos.stream().map(PedidoResumen::getId).toList();
        Map<String, Comprobante> comprobantes = comprobanteDAO.buscarPorPedidos(pedidoIds);

        req.setAttribute("totalPedidos", totalPedidos);
        req.setAttribute("totalPaginas", totalPaginas);
        req.setAttribute("pagina", pagina);
        req.setAttribute("pedidos", pedidos);
        req.setAttribute("comprobantes", comprobantes);

        req.getRequestDispatcher("/WEB-INF/jsp/admin-pedidos.jsp").forward(req, res);
    }
}
