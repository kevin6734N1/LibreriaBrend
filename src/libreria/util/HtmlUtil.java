package libreria.util;

/**
 * Escapado HTML para todo texto controlado por el usuario que se renderiza
 * en JSP (Fase 2, auditoria #1: XSS almacenado en cadena hasta la sesion
 * del admin). Nunca usar innerHTML o <%= %> con datos crudos: pasarlos
 * siempre por aca. El gemelo del navegador vive en js/util.js.
 */
public final class HtmlUtil {

    private HtmlUtil() {
    }

    /** "&lt;script&gt;" -> "&amp;lt;script&amp;gt;"; null -> "". */
    public static String escapar(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder(s.length() + 16);
        for (int i = 0; i < s.length(); i++) {
            switch (s.charAt(i)) {
                case '&':  sb.append("&amp;");  break;
                case '<':  sb.append("&lt;");   break;
                case '>':  sb.append("&gt;");   break;
                case '"':  sb.append("&quot;"); break;
                case '\'': sb.append("&#39;");  break;
                default:   sb.append(s.charAt(i));
            }
        }
        return sb.toString();
    }
}
