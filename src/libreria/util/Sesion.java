package libreria.util;

import jakarta.servlet.http.HttpSession;

/**
 * Nombres y accesores tipados de los atributos de sesion (Fase 4: 5 cadenas
 * magicas repartidas por servlets y JSPs viven aqui una sola vez).
 * Los nombres publicos son los que usa SesionAutenticada al crear la sesion.
 */
public final class Sesion {

    public static final String ROL           = "rol";
    public static final String USUARIO       = "usuario";
    public static final String CLIENTE_EMAIL = "clienteEmail";
    public static final String CLIENTE_NOMBRE = "clienteNombre";
    public static final String ADMIN_NOMBRE = "adminNombre";

    public static final String ROL_ADMIN   = "admin";
    public static final String ROL_CLIENTE = "cliente";

    private Sesion() {
    }

    public static String rol(HttpSession s) {
        return s == null ? null : (String) s.getAttribute(ROL);
    }

    public static boolean esAdmin(HttpSession s) {
        return ROL_ADMIN.equals(rol(s));
    }

    public static boolean esCliente(HttpSession s) {
        return ROL_CLIENTE.equals(rol(s));
    }

    /** Email del usuario logueado (cliente o admin), o null si no hay sesion. */
    public static String email(HttpSession s) {
        return s == null ? null : (String) s.getAttribute(USUARIO);
    }

    public static String nombreCliente(HttpSession s) {
        return s == null ? null : (String) s.getAttribute(CLIENTE_NOMBRE);
    }

    public static String nombreAdmin(HttpSession s) {
        return s == null ? null : (String) s.getAttribute(ADMIN_NOMBRE);
    }
}
