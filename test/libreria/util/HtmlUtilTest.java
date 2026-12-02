package libreria.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Contrato del escapado HTML (Fase 2, auditoria #1): todo texto controlado
 * por el usuario que se renderiza en JSP pasa por aqui; el test congela el
 * contrato exacto de que caracteres se neutralizan.
 */
class HtmlUtilTest {

    @Test
    void escapar_neutralizaLosCincoCaracteresPeligrosos() {
        assertEquals("&lt;script&gt;alert(&#39;x&#39;)&lt;/script&gt;",
                HtmlUtil.escapar("<script>alert('x')</script>"),
                "el payload clasico queda como texto inerte");
    }

    @Test
    void escapar_noDobleEscapaLoInofensivoYPreservaAcentos() {
        assertEquals("María &amp; Cía S.A.C.", HtmlUtil.escapar("María & Cía S.A.C."),
                "el ampersand se neutraliza, el resto del texto (acentos incluidos) se preserva");
        assertEquals("Pedro &lt;b&gt;Pérez&lt;/b&gt;", HtmlUtil.escapar("Pedro <b>Pérez</b>"),
                "las etiquetas fingidas quedan visibles como texto");
    }

    @Test
    void escapar_cadenaVaciaONullDevuelveVacio() {
        assertEquals("", HtmlUtil.escapar(null), "null nunca llega al JSP como 'null'");
        assertEquals("", HtmlUtil.escapar(""));
    }

    @Test
    void escapar_cortaLaSalidaDeAtributos() {
        assertEquals("&quot;onmouseover=&quot;", HtmlUtil.escapar("\"onmouseover=\""),
                "las comillas son lo que rompe atributos HTML: deben caer");
    }
}
