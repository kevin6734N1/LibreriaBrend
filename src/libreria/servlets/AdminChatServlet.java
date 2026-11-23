package libreria.servlets;

import java.io.IOException;
import java.io.PrintWriter;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * AdminChatServlet - Libreria Brenda
 *
 * Proxy del copiloto de inventario hacia el webhook de n8n
 * (POST /webhook/chat-admin). No expone el webhook ni la X-API-Key al
 * navegador: la clave (N8N_ADMIN_API_KEY) se lee de variables de entorno y
 * se agrega aqui al reenvio.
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
    private static final HttpClient HTTP = HttpClient.newBuilder()
            // n8n no responde bien al upgrade h2c de HTTP/2 de java.net.http:
            // se fuerza HTTP/1.1 para evitar timeouts falsos.
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        req.setCharacterEncoding("UTF-8");
        resp.setContentType("application/json;charset=UTF-8");

        HttpSession session = req.getSession(false);
        if (session == null || !"admin".equals(session.getAttribute("rol"))) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            writeJson(resp, "{\"ok\":false,\"error\":\"Sesión de administrador requerida\"}");
            return;
        }

        String apiKey = System.getenv("N8N_ADMIN_API_KEY");
        if (apiKey == null || apiKey.isBlank()) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            writeJson(resp, "{\"ok\":false,\"error\":\"Falta configurar N8N_ADMIN_API_KEY\"}");
            return;
        }

        String webhookUrl = envOrDefault("N8N_ADMIN_WEBHOOK_URL", "http://localhost:5678/webhook/chat-admin");
        String body = req.getReader().lines().reduce("", (a, b) -> a + b);

        try {
            HttpRequest forwardReq = HttpRequest.newBuilder()
                    .uri(URI.create(webhookUrl))
                    .timeout(Duration.ofSeconds(30))
                    .header("Content-Type", "application/json; charset=UTF-8")
                    .header("X-API-Key", apiKey.trim())
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();

            HttpResponse<String> n8nResp = HTTP.send(forwardReq, HttpResponse.BodyHandlers.ofString());
            resp.setStatus(n8nResp.statusCode());
            writeJson(resp, n8nResp.body());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log("AdminChatServlet: interrumpido al reenviar a n8n", e);
            resp.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            writeJson(resp, "{\"ok\":false,\"error\":\"Tiempo de espera agotado\"}");
        } catch (IOException e) {
            log("AdminChatServlet: error al reenviar a n8n (" + webhookUrl + ")", e);
            resp.setStatus(HttpServletResponse.SC_BAD_GATEWAY);
            writeJson(resp, "{\"ok\":false,\"error\":\"No se pudo contactar al copiloto admin\"}");
        }
    }

    private static String envOrDefault(String key, String fallback) {
        String val = System.getenv(key);
        return (val != null && !val.isBlank()) ? val.trim() : fallback;
    }

    private static void writeJson(HttpServletResponse resp, String json) throws IOException {
        try (PrintWriter out = resp.getWriter()) {
            out.print(json);
        }
    }
}