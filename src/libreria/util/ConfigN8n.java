package libreria.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * ConfigN8n - Libreria Brenda
 *
 * Resuelve la configuracion del copiloto n8n (URLs de los webhooks y la
 * X-API-Key del canal admin) con la misma jerarquia que usa ConexionBD:
 *
 *   1. Propiedad del sistema  (-DN8N_ADMIN_API_KEY=...)
 *   2. Variable de entorno    (N8N_ADMIN_API_KEY=...)
 *   3. Archivo de propiedades (n8n.properties)
 *   4. Valor por defecto
 *
 * El punto 3 es el que resuelve el problema real: la extension Tomcat de
 * VS Code arranca el contenedor invocando Java directamente, sin pasar por
 * catalina.bat y por tanto sin ejecutar bin/setenv.bat. Con solo variables
 * de entorno, ese arranque dejaba al chat admin sin clave (HTTP 500).
 * Leyendo el archivo, da igual el lanzador.
 *
 * El archivo real (WEB-INF/n8n.properties) NO se versiona; la plantilla
 * publica es WEB-INF/n8n.properties.example.
 */
public final class ConfigN8n {

    private static final Logger LOG = Logger.getLogger(ConfigN8n.class.getName());

    /** Nombre del archivo de configuracion local. */
    private static final String ARCHIVO = "n8n.properties";

    private static final Properties PROPIEDADES = cargar();

    private ConfigN8n() {
    }

    /**
     * Valor de configuracion o el indicado por defecto.
     *
     * @param clave      nombre del ajuste (N8N_ADMIN_API_KEY, ...)
     * @param porDefecto valor a devolver si el ajuste no existe en ninguna
     *                   fuente
     */
    public static String valor(String clave, String porDefecto) {
        String valor = System.getProperty(clave);
        if (valor == null || valor.isBlank()) valor = System.getenv(clave);
        if (valor == null || valor.isBlank()) valor = PROPIEDADES.getProperty(clave);
        return (valor == null || valor.isBlank()) ? porDefecto : valor.trim();
    }

    /** Ruta del archivo de configuracion en uso, solo para diagnostico. */
    public static String rutaEnUso() {
        return PROPIEDADES.getProperty("_rutaEnUso", "(ninguna)");
    }

    private static Properties cargar() {
        Properties props = new Properties();
        try (Reader lector = abrirArchivo()) {
            if (lector == null) return props;
            props.load(lector);
        } catch (IOException e) {
            LOG.log(Level.WARNING, "No se pudo leer la configuracion de n8n", e);
        }
        return props;
    }

    /**
     * Abre el archivo de configuracion. Prioridad de ubicacion:
     * ruta absoluta en N8N_CONFIG, classpath, o junto a las clases
     * desplegadas (WEB-INF/n8n.properties).
     */
    private static Reader abrirArchivo() throws IOException {
        String ruta = System.getProperty("N8N_CONFIG");
        if (ruta == null || ruta.isBlank()) ruta = System.getenv("N8N_CONFIG");
        if (ruta != null && !ruta.isBlank()) {
            Path archivo = Paths.get(ruta);
            if (!Files.isReadable(archivo)) {
                LOG.log(Level.WARNING, "N8N_CONFIG no es legible: " + ruta);
                return null;
            }
            return Files.newBufferedReader(archivo, StandardCharsets.UTF_8);
        }

        InputStream enClasspath = ConfigN8n.class.getClassLoader()
                .getResourceAsStream(ARCHIVO);
        if (enClasspath != null) {
            return new InputStreamReader(enClasspath, StandardCharsets.UTF_8);
        }

        try {
            URL ubicacion = ConfigN8n.class.getProtectionDomain().getCodeSource().getLocation();
            if (ubicacion != null && "file".equals(ubicacion.getProtocol())) {
                Path clases = Paths.get(ubicacion.toURI());
                Path webInf = clases.getParent();
                if (webInf != null) {
                    Path archivo = webInf.resolve(ARCHIVO);
                    if (Files.isReadable(archivo)) {
                        return Files.newBufferedReader(archivo, StandardCharsets.UTF_8);
                    }
                }
            }
        } catch (Exception sinArchivo) {
            // Context empaquetado en WAR o classpath sin carpeta: solo
            // variables de entorno y valores por defecto.
        }
        return null;
    }
}
