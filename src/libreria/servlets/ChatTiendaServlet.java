package libreria.servlets;

import java.io.IOException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import libreria.util.ConfigN8n;
import libreria.util.ProxyN8n;

/**
 * ChatTiendaServlet - Libreria Brenda
 *
 * Proxy publico del chat de tienda hacia el webhook de n8n
 * (POST /webhook/chat-tienda). El navegador nunca habla directo con n8n:
 * aqui se resuelve la URL de destino (N8N_TIENDA_WEBHOOK_URL, via
 * ConfigN8n) y el reenvio lo hace ProxyN8n, compartido con el canal admin.
 *
 * Recibe JSON { sessionId, message } y reenvia el cuerpo tal cual.
 */
@WebServlet("/ChatTiendaServlet")
public class ChatTiendaServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        req.setCharacterEncoding("UTF-8");
        String webhookUrl = ConfigN8n.valor("N8N_TIENDA_WEBHOOK_URL",
                "http://localhost:5678/webhook/chat-tienda");
        ProxyN8n.reenviar(req, resp, "ChatTiendaServlet", webhookUrl, null);
    }
}
