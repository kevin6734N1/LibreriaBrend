package libreria.models;

/**
 * DTOs de los reportes del panel admin (Fase 4: sustituyen los
 * Map&lt;String,Object&gt; de las queries agregadas). Cada clase nombra
 * exactamente las columnas que grafica reportes.jsp.
 */
public final class Reportes {

    private Reportes() {
    }

    /** Stats del periodo: pedidos con comprobante, ingresos, ticket y clientes nuevos. */
    public static class Stats {
        private int    pedidos;
        private double ingresos;
        private double ticket;
        private int    clientesNuevos;

        public int    getPedidos()        { return pedidos; }
        public double getIngresos()       { return ingresos; }
        public double getTicket()         { return ticket; }
        public int    getClientesNuevos() { return clientesNuevos; }

        public void setPedidos(int p)           { this.pedidos = p; }
        public void setIngresos(double i)       { this.ingresos = i; }
        public void setTicket(double t)         { this.ticket = t; }
        public void setClientesNuevos(int c)    { this.clientesNuevos = c; }
    }

    /** Fila de dos columnas (label, valor) de los graficos de barras/linea/dona. */
    public static class EtiquetaValor {
        private final String  label;
        private final double  valor;

        public EtiquetaValor(String label, double valor) {
            this.label = label;
            this.valor = valor;
        }

        public String getLabel() { return label; }
        public double getValor() { return valor; }
    }

    /** Producto del ranking top: nombre, unidades vendidas e ingresos generados. */
    public static class TopProducto {
        private final String nombre;
        private final int    unidades;
        private final double ingresos;

        public TopProducto(String nombre, int unidades, double ingresos) {
            this.nombre = nombre;
            this.unidades = unidades;
            this.ingresos = ingresos;
        }

        public String getNombre()   { return nombre; }
        public int    getUnidades() { return unidades; }
        public double getIngresos() { return ingresos; }
    }

    /** Cliente del ranking top: nombre, pedidos y total gastado. */
    public static class TopCliente {
        private final String nombre;
        private final int    pedidos;
        private final double gastado;

        public TopCliente(String nombre, int pedidos, double gastado) {
            this.nombre = nombre;
            this.pedidos = pedidos;
            this.gastado = gastado;
        }

        public String getNombre()  { return nombre; }
        public int    getPedidos() { return pedidos; }
        public double getGastado() { return gastado; }
    }
}
