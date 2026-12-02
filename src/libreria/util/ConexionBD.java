package libreria.util;

import java.util.logging.Level;
import java.util.logging.Logger;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.net.URL;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;

/**
 * ConexionBD - Libreria Brenda
 * Punto unico de acceso a conexiones JDBC.
 *
 * Dentro de Tomcat usa el POOL NATIVO del contenedor (JNDI): el recurso
 * jdbc/libreriaBrenda definido en META-INF/context.xml. Fuera del
 * contenedor (tests DAO de la CI, herramientas de consola) no hay JNDI y
 * cae a DriverManager directo con la misma resolucion de configuracion.
 *
 * La configuracion NO vive en el codigo. Se resuelve, por orden:
 *
 *   1. Propiedad del sistema de la JVM (-DDB_NAME=...).
 *   2. Variable de entorno (export DB_NAME=...).
 *   3. Archivo WEB-INF/db.properties (o el indicado en DB_CONFIG).
 *   4. Valor por defecto.
 *
 * Claves: DB_URL, DB_HOST, DB_PORT, DB_NAME, DB_USER, DB_PASSWORD.
 * db.properties NO se versiona: copia db.properties.example y ajusta tus
 * credenciales locales.
 *
 * USO en un servlet o DAO:
 *     Connection con = ConexionBD.getConexion();
 *     ... hacer queries ...
 *     ConexionBD.cerrar(con);
 *
 * shortcut: pool propio (~300 l. de proxy/cola/CAS) eliminado en Fase 3;
 * el pool nativo del contador lo gestionaba Tomcat con anos de fixes de
 * concurrencia que no vamos a reimplementar.
 */
public class ConexionBD {

    private static final Logger LOG = Logger.getLogger(ConexionBD.class.getName());

    /** Nombre del archivo de configuracion local dentro del classpath. */
    private static final String ARCHIVO_POR_DEFECTO = "db.properties";

    /** Configuracion leida del archivo local (vacia si no existe). */
    private static final Properties ARCHIVO = cargarArchivo();

    private static final String HOST     = config("DB_HOST", "localhost");
    private static final String PUERTO   = config("DB_PORT", "3306");
    private static final String BD       = config("DB_NAME", "libreria_brenda");
    private static final String USUARIO  = config("DB_USER", "root");
    private static final String PASSWORD = config("DB_PASSWORD", "");

    private static final String URL = config("DB_URL",
        "jdbc:mysql://" + HOST + ":" + PUERTO + "/" + BD +
        "?useSSL=false&serverTimezone=America/Lima&allowPublicKeyRetrieval=true");

    private static final String DRIVER = "com.mysql.cj.jdbc.Driver";

    /** Recurso JNDI del pool del contenedor (META-INF/context.xml). */
    private static final String RECURSO_JNDI = "java:comp/env/jdbc/libreriaBrenda";

    /**
     * Pool del contenedor, resuelto una sola vez. Fuera de Tomcat no existe
     * el contexto JNDI y queda en null: se usa DriverManager directo.
     */
    private static DataSource poolContenedor;

    // Bloque estatico: carga el driver una sola vez (solo para la via
    // DriverManager; el pool del contenedor trae el suyo en el Resource).
    static {
        try {
            Class.forName(DRIVER);
        } catch (ClassNotFoundException e) {
            LOG.log(Level.SEVERE, "No se encontro el driver JDBC de MySQL");
            LOG.log(Level.SEVERE, "Verifica que mysql-connector-j-x.x.x.jar este en WEB-INF/lib");
            LOG.log(Level.SEVERE, "Error de BD en ConexionBD", e);
        }
    }

    private ConexionBD() {
        // Clase utilitaria, no se instancia
    }

    /**
     * Obtiene una conexion lista para usar: del pool del contenedor si hay
     * JNDI (Tomcat), o fisica nueva via DriverManager si no (tests, consola).
     * La conexion se devuelve con cerrar(con): dentro del contenedor eso la
     * regresa al pool (el pool hace rollback automatico si quedo una
     * transaccion abierta).
     */
    public static Connection getConexion() throws SQLException {
        DataSource pool = poolDelContenedor();
        if (pool != null) {
            return pool.getConnection();
        }
        return DriverManager.getConnection(URL, USUARIO, PASSWORD);
    }

    /** Resuelve (una vez) el pool JNDI; null si no hay contenedor con JNDI. */
    private static synchronized DataSource poolDelContenedor() {
        if (poolContenedor != null) return poolContenedor;
        try {
            poolContenedor = (DataSource) new InitialContext().lookup(RECURSO_JNDI);
        } catch (NamingException sinContenedor) {
            // Fuera de Tomcat (tests DAO de la CI, herramientas): sin JNDI.
            poolContenedor = null;
        }
        return poolContenedor;
    }

    /**
     * Cierra la conexion (o la devuelve al pool del contenedor).
     * Nombre y firma intactos para no romper los DAO existentes.
     */
    public static void cerrar(Connection con) {
        if (con == null) return;
        try {
            con.close();
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Error de BD en ConexionBD", e);
        }
    }

    /**
     * Lee db.properties del classpath (WEB-INF/classes) o la ruta indicada en
     * DB_CONFIG. Si no existe, devuelve una configuracion vacia: la aplicacion
     * sigue funcionando con variables de entorno o con los valores por defecto.
     */
    private static Properties cargarArchivo() {
        Properties props = new Properties();
        String ruta = System.getProperty("DB_CONFIG");
        if (ruta == null || ruta.isBlank()) ruta = System.getenv("DB_CONFIG");

        try {
            InputStream entrada;
            if (ruta != null && !ruta.isBlank()) {
                Path archivo = Paths.get(ruta);
                if (!Files.isReadable(archivo)) {
                    LOG.log(Level.WARNING, "DB_CONFIG no es legible: " + ruta);
                    return props;
                }
                entrada = Files.newInputStream(archivo);
            } else {
                entrada = abrirArchivoPorDefecto();
            }

            if (entrada != null) {
                try (Reader lector = new InputStreamReader(entrada, StandardCharsets.UTF_8)) {
                    props.load(lector);
                }
            }
        } catch (IOException e) {
            LOG.log(Level.WARNING, "No se pudo leer la configuracion de base de datos", e);
        }
        return props;
    }

    /**
     * Busca db.properties primero en el classpath (WEB-INF/classes) y luego
     * junto a las clases desplegadas (WEB-INF/db.properties), que es donde
     * queda al copiarse WebContent en un contexto explotado.
     */
    private static InputStream abrirArchivoPorDefecto() throws IOException {
        InputStream enClasspath = ConexionBD.class.getClassLoader()
                .getResourceAsStream(ARCHIVO_POR_DEFECTO);
        if (enClasspath != null) return enClasspath;

        try {
            URL ubicacion = ConexionBD.class.getProtectionDomain().getCodeSource().getLocation();
            if (ubicacion != null && "file".equals(ubicacion.getProtocol())) {
                Path clases = Paths.get(ubicacion.toURI());            // .../WEB-INF/classes/
                Path webInf = clases.getParent();                       // .../WEB-INF/
                if (webInf != null) {
                    Path archivo = webInf.resolve(ARCHIVO_POR_DEFECTO);
                    if (Files.isReadable(archivo)) return Files.newInputStream(archivo);
                }
            }
        } catch (Exception sinArchivo) {
            // Contexto empaquetado en WAR o classpath sin carpeta: se usan
            // variables de entorno o los valores por defecto.
        }
        return null;
    }

    /** Propiedad del sistema > variable de entorno > db.properties > valor por defecto. */
    private static String config(String clave, String porDefecto) {
        String valor = System.getProperty(clave);
        if (valor == null || valor.isEmpty()) valor = System.getenv(clave);
        if (valor == null || valor.isEmpty()) valor = ARCHIVO.getProperty(clave);
        return (valor == null || valor.isEmpty()) ? porDefecto : valor;
    }
}
