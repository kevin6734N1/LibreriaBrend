package libreria.servlets;

import java.io.IOException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import libreria.util.ConfigN8n;
import libreria.util.ProxyN8n;
import libreria.util.Sesion;

/**
 * AdminChatServlet - Libreria Brenda
 *
 * Proxy del copiloto de inventario hacia el webhook de n8n
 * (POST /webhook/chat-admin). No expone el webhook ni la X-API-Key al
 * navegador: la clave (N8N_ADMIN_API_KEY) se resuelve con ConfigN8n y se
 * agrega al reenvio en ProxyN8n, compartido con el canal publico.
 *
 * ConfigN8n lee la clave del archivo n8n.properties ademas de las variables
 * de entorno, de modo que el chat funciona tambien cuando Tomcat se
 * arranca con la extension de VS Code (que no ejecuta bin/setenv.bat).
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
        if (!Sesion.esAdmin(session)) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            resp.getWriter().print("{\"ok\":false,\"error\":\"Sesión de administrador requerida\"}");
            return;
        }

        String apiKey = ConfigN8n.valor("N8N_ADMIN_API_KEY", null);
        if (apiKey == null || apiKey.isBlank()) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().print("{\"ok\":false,\"error\":\"Falta configurar N8N_ADMIN_API_KEY\"}");
            return;
        }

        String webhookUrl = ConfigN8n.valor("N8N_ADMIN_WEBHOOK_URL",
                "http://localhost:5678/webhook/chat-admin");
        ProxyN8n.reenviar(req, resp, "AdminChatServlet", webhookUrl, apiKey);
    }
}
