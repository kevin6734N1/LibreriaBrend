package libreria.util;

/**
 * Escapado de CADENAS JSON (no de HTML: para eso es HtmlUtil).
 *
 * Unifica las 5 copias privadas que vivian en los servlets (Fase 3); dos de
 * ellas solo escapaban comillas y barra, con lo que un salto de linea dentro
 * de un dato producia JSON malformado. Esta version completa escapa los
 * cinco caracteres que rompen un literal de cadena JSON.
 */
public final class JsonUtil {

    private JsonUtil() {
    }

    /** Escapa \\, ", \\n, \\r y \\t; null -> "". */
    public static String escapar(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
