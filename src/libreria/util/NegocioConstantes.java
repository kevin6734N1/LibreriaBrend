package libreria.util;

/**
 * Constantes de negocio (Sprint 0, docs/producto/sprint0/decisiones-negocio.md):
 * el unico lugar donde viven los numeros que antes estaban repetidos como
 * magicos por Java y JSP. El lado JavaScript (carrito.js, pedidos.jsp,
 * index.jsp, clientes.jsp) no puede compartir esta clase y conserva sus
 * literales; si cambias un valor, actualiza AMBOS lados y el Sprint 0.
 */
public final class NegocioConstantes {

    /** D3: envio gratis si (subtotal - descuento) >= 30 soles. */
    public static final double ENVIO_GRATIS_DESDE = 30.0;

    /** D3: costo de envio cuando no se alcanza el umbral. */
    public static final double COSTO_ENVIO = 10.0;

    /** RF-07: maximo de productos distintos en un carrito. */
    public static final int MAX_ITEMS_CARRITO = 10;

    private NegocioConstantes() {
    }
}
