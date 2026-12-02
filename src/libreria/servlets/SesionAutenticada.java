package libreria.servlets;

import jakarta.servlet.http.HttpServletRequest;
import libreria.util.Sesion;
import jakarta.servlet.http.HttpSession;

/**
 * Unico punto donde se crea una sesion autenticada.
 *
 * Rota el JSESSIONID para evitar session fixation: una cookie fijada antes
 * del login o del registro deja de servir despues de autenticarse.
 *
 * Tambien limpia los atributos de autenticacion previos. Asi un cambio de rol
 * en el mismo navegador no arrastra el nombre o el correo del usuario anterior.
 */
final class SesionAutenticada {

    private static final String[] ATRIBUTOS_DE_AUTENTICACION = {
            Sesion.USUARIO,
            Sesion.ROL,
            Sesion.CLIENTE_EMAIL,
            Sesion.CLIENTE_NOMBRE,
            Sesion.ADMIN_NOMBRE
    };

    private SesionAutenticada() {
        // clase utilitaria, no se instancia
    }

    static HttpSession iniciar(HttpServletRequest request, String rol, String email) {
        HttpSession session = request.getSession();
        request.changeSessionId();

        for (String atributo : ATRIBUTOS_DE_AUTENTICACION) {
            session.removeAttribute(atributo);
        }

        session.setAttribute(Sesion.USUARIO, email);
        session.setAttribute(Sesion.ROL, rol);
        return session;
    }
}
