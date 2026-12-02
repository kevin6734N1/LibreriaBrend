package libreria.servlets;

import java.io.IOException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import libreria.util.ProxyN8n;

/**
 * AdminChatServlet - Libreria Brenda
 *
 * Proxy del copiloto de inventario hacia el webhook de n8n
 * (POST /webhook/chat-admin). No expone el webhook ni la X-API-Key al
 * navegador: la clave (N8N_ADMIN_API_KEY) se lee de variables de entorno y
 * se agrega al reenvio en ProxyN8n, compartido con el canal publico.
 *
 * Doble proteccion:
 *  - AuthFilter (urlPatterns) exige sesion admin antes de llegar aqui.
 *  - Chequeo explicito de sesion por defensa en profundidad.
 *
 * Recibe JSON { sessionId, message } y reenvia el cuerpo tal cual.
 */
@WebServlet("/AdminChatServlet")
public class AdminChatServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        req.setCharacterEncoding("UTF-8");
        resp.setContentType("application/json;charset=UTF-8");

        HttpSession session = req.getSession(false);
        if (session == null || !"admin".equals(session.getAttribute("rol"))) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            resp.getWriter().print("{\"ok\":false,\"error\":\"Sesión de administrador requerida\"}");
            return;
        }

        String apiKey = System.getenv("N8N_ADMIN_API_KEY");
        if (apiKey == null || apiKey.isBlank()) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().print("{\"ok\":false,\"error\":\"Falta configurar N8N_ADMIN_API_KEY\"}");
            return;
        }

        String webhookUrl = ProxyN8n.envOrDefault("N8N_ADMIN_WEBHOOK_URL",
                "http://localhost:5678/webhook/chat-admin");
        ProxyN8n.reenviar(req, resp, "AdminChatServlet", webhookUrl, apiKey);
    }
}
