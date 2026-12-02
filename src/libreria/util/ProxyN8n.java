package libreria.util;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.io.PrintWriter;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Proxy HTTP compartido hacia los webhooks de n8n (Fase 3: los dos
 * servlets de chat reenviaban ~80% de codigo identico).
 *
 * El navegador nunca habla directo con n8n: aqui se centraliza el reenvio
 * del cuerpo JSON, el timeout y el mapeo de errores (502/503) para que el
 * canal publico (chat de tienda) y el privado (copiloto admin) se
 * comporten igual.
 */
public final class ProxyN8n {

    private static final Logger LOG = Logger.getLogger(ProxyN8n.class.getName());

    private static final HttpClient HTTP = HttpClient.newBuilder()
            // n8n no responde bien al upgrade h2c de HTTP/2 de java.net.http:
            // se fuerza HTTP/1.1 para evitar timeouts falsos.
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    private ProxyN8n() {
    }

    /**
     * Reenvia el cuerpo JSON de la peticion al webhook y copia la respuesta
     * de n8n en resp (estado + cuerpo). Si algo falla, escribe el JSON de
     * error correspondiente: 400 si el mensaje llego vacio, 503 si n8n se
     * tardo, 502 si no se lo pudo contactar.
     *
     * @param contexto  nombre del servlet llamador, solo para el log
     * @param apiKey    clave para la cabecera X-API-Key, o null si el
     *                  webhook no la exige
     */
    public static void reenviar(HttpServletRequest req, HttpServletResponse resp,
                               String contexto, String webhookUrl, String apiKey)
            throws IOException {

        resp.setContentType("application/json;charset=UTF-8");

        String body = req.getReader().lines().reduce("", (a, b) -> a + b);
        if (body == null || body.isBlank()) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            escribirJson(resp, "{\"ok\":false,\"error\":\"Mensaje vacío\"}");
            return;
        }

        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(webhookUrl))
                    .timeout(Duration.ofSeconds(30))
                    .header("Content-Type", "application/json; charset=UTF-8")
                    .POST(HttpRequest.BodyPublishers.ofString(body));
            if (apiKey != null && !apiKey.isBlank()) {
                builder.header("X-API-Key", apiKey.trim());
            }

            HttpResponse<String> n8nResp = HTTP.send(builder.build(),
                    HttpResponse.BodyHandlers.ofString());
            resp.setStatus(n8nResp.statusCode());
            escribirJson(resp, n8nResp.body());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            LOG.log(Level.SEVERE, contexto + ": interrumpido al reenviar a n8n", e);
            resp.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            escribirJson(resp, "{\"ok\":false,\"error\":\"Tiempo de espera agotado\"}");
        } catch (IOException e) {
            LOG.log(Level.SEVERE, contexto + ": error al reenviar a n8n (" + webhookUrl + ")", e);
            resp.setStatus(HttpServletResponse.SC_BAD_GATEWAY);
            escribirJson(resp, "{\"ok\":false,\"error\":\"No se pudo contactar al asistente\"}");
        }
    }

    /** Variable de entorno o valor por defecto (sin espacios). */
    public static String envOrDefault(String key, String fallback) {
        String val = System.getenv(key);
        return (val != null && !val.isBlank()) ? val.trim() : fallback;
    }

    private static void escribirJson(HttpServletResponse resp, String json) throws IOException {
        try (PrintWriter out = resp.getWriter()) {
            out.print(json);
        }
    }
}
