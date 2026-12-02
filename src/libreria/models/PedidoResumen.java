package libreria.models;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Fila de un pedido tal como la consumen el panel admin (admin.jsp,
 * admin-pedidos.jsp) y el historial del cliente (PedidoServlet -> pedidos.jsp).
 *
 * Fase 4: sustituye los Map&lt;String,Object&gt; que obligaban a castear a ciegas
 * (p.get("estado") y similares) en 31 puntos. "cliente" e "items" solo viajan
 * cuando el listado los pide; el resto de campos siempre esta.
 */
public class PedidoResumen {

    /** Item de un pedido para las vistas: nombre, miniatura, cantidad y precio. */
    public static class Item {
        private String nombre;
        private String img;
        private int qty;
        private double precio;

        public String getNombre()  { return nombre; }
        public String getImg()    { return img; }
        public int    getQty()    { return qty; }
        public double getPrecio() { return precio; }

        public void setNombre(String nombre)  { this.nombre = nombre; }
        public void setImg(String img)        { this.img = img; }
        public void setQty(int qty)            { this.qty = qty; }
        public void setPrecio(double precio)   { this.precio = precio; }
    }

    private String  id;
    private String  cliente;      // solo en listados del panel admin
    private Date    fecha;
    private String  estado;
    private double  subtotal;
    private double  descuento;
    private double  envio;
    private double  total;
    private String  direccion;
    private String  pago;
    private List<Item> items = new ArrayList<>(); // solo en el historial del cliente

    public String getId()        { return id; }
    public String getCliente()   { return cliente; }
    public Date   getFecha()     { return fecha; }
    public String getEstado()    { return estado; }
    public double getSubtotal()  { return subtotal; }
    public double getDescuento() { return descuento; }
    public double getEnvio()     { return envio; }
    public double getTotal()     { return total; }
    public String getDireccion() { return direccion; }
    public String getPago()      { return pago; }
    public List<Item> getItems() { return items; }

    public void setId(String id)               { this.id = id; }
    public void setCliente(String cliente)     { this.cliente = cliente; }
    public void setFecha(Date fecha)           { this.fecha = fecha; }
    public void setEstado(String estado)       { this.estado = estado; }
    public void setSubtotal(double subtotal)   { this.subtotal = subtotal; }
    public void setDescuento(double d)          { this.descuento = d; }
    public void setEnvio(double envio)          { this.envio = envio; }
    public void setTotal(double total)          { this.total = total; }
    public void setDireccion(String direccion) { this.direccion = direccion; }
    public void setPago(String pago)           { this.pago = pago; }
    public void setItems(List<Item> items)      { this.items = items; }
}
