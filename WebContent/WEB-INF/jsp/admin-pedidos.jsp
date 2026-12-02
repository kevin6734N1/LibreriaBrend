<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="java.util.*, libreria.models.Comprobante, libreria.models.PedidoResumen, libreria.util.HtmlUtil" %>
<%
    // Fase 4: la paginacion y las queries viven en AdminDashboardServlet;
    // esta vista solo pinta atributos que el servlet siempre setea.
    int totalPedidos = (Integer) request.getAttribute("totalPedidos");
    int totalPaginas = (Integer) request.getAttribute("totalPaginas");
    int pagina       = (Integer) request.getAttribute("pagina");
    List<PedidoResumen> pedidos =
        (List<PedidoResumen>) request.getAttribute("pedidos");
    Map<String, Comprobante> comprobantes =
        (Map<String, Comprobante>) request.getAttribute("comprobantes");
%>
<!DOCTYPE html>
<html lang="es">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Pedidos | Panel Admin | Librería Brenda</title>
  <link rel="stylesheet" href="css/style.css">
  <link rel="stylesheet" href="css/admin.css">
</head>
<body>

<div class="admin-layout">

  <!-- ===== SIDEBAR ===== -->
  <%@ include file="/WEB-INF/jspf/admin-sidebar.jspf" %>

  <!-- ===== MAIN ===== -->
  <main class="admin-main">

    <div class="topbar">
      <h2>
        <img src="images/pedidos.png" alt="">
        Pedidos (<%= totalPedidos %>)
      </h2>
      <div class="topbar-right">
        <img src="images/usuario.png" style="width:28px;height:28px;" alt="">
        <span><%= libreria.util.Sesion.nombreAdmin(session) != null ? libreria.util.Sesion.nombreAdmin(session) : "Admin" %></span>
        <span class="badge-admin">ADMIN</span>
      </div>
    </div>

    <% String estadoError = request.getParameter("estadoError");
       if (estadoError != null && !estadoError.isEmpty()) { %>
      <div style="background:#FDE8E8;border:1px solid #DC3545;color:#8B1A1A;border-radius:8px;padding:12px 16px;margin:0 0 16px 0;font-size:0.88rem;font-weight:700;">
        <%= HtmlUtil.escapar(estadoError) %>
      </div>
    <% } %>

    <div class="admin-table-wrap admin-table-wide tabla-cards">
      <table>
        <thead>
          <tr>
            <th>N° Pedido</th>
            <th>Cliente</th>
            <th>Fecha</th>
            <th>Dirección</th>
            <th>Pago</th>
            <th>Total</th>
            <th>Estado</th>
            <th>Comprobante</th>
            <th>Cambiar estado</th>
          </tr>
        </thead>
        <tbody>
          <% if (pedidos.isEmpty()) { %>
            <tr><td colspan="9" class="celda-vacia" style="text-align:center;color:#888;padding:30px;">Todavía no hay pedidos registrados.</td></tr>
          <% } %>
          <% for (PedidoResumen p : pedidos) {
               String estadoActual = p.getEstado(); // PENDIENTE, CONFIRMADO, etc (mayusculas, como en la DB)
               String claseCss = estadoActual.toLowerCase();
               Comprobante comp = comprobantes.get(p.getId());
          %>
          <tr>
            <td data-label="N° pedido"><strong><%= p.getId() %></strong></td>
            <td data-label="Cliente"><%= HtmlUtil.escapar(p.getCliente()) %></td>
            <td data-label="Fecha"><%= p.getFecha() %></td>
            <td data-label="Dirección"><%= HtmlUtil.escapar(p.getDireccion()) %></td>
            <td data-label="Pago"><%= p.getPago() != null ? HtmlUtil.escapar(p.getPago()) : "-" %></td>
            <td class="celda-nowrap" data-label="Total">S/ <%= String.format("%.2f", p.getTotal()) %></td>
            <td data-label="Estado"><span class="badge-estado estado-<%= claseCss %>"><%= estadoActual %></span></td>
            <td data-label="Comprobante">
              <% if (comp != null) { %>
                <span class="celda-nowrap" style="font-size:0.78rem;color:var(--azul);font-weight:700;" title="Emitido por <%= comp.getAdministradorNombre() != null ? HtmlUtil.escapar(comp.getAdministradorNombre()) : "&mdash;" %>">
                  <%= comp.getNumeroCompleto() %>
                </span>
              <% } else { %>
                <span class="celda-nowrap" style="font-size:0.78rem;color:#aaa;">— sin emitir —</span>
              <% } %>
            </td>
            <td class="celda-acciones" data-label="Cambiar estado">
              <form class="form-estado" method="post" action="PedidoServlet">
                <input type="hidden" name="accion" value="cambiarEstado">
                <input type="hidden" name="idPedido" value="<%= p.getId() %>">
                <select name="estado">
                  <option value="PENDIENTE"  <%= estadoActual.equals("PENDIENTE")  ? "selected" : "" %>>Pendiente</option>
                  <option value="CONFIRMADO" <%= estadoActual.equals("CONFIRMADO") ? "selected" : "" %>>Confirmado</option>
                  <option value="ENVIADO"    <%= estadoActual.equals("ENVIADO")    ? "selected" : "" %>>Enviado</option>
                  <option value="ENTREGADO"  <%= estadoActual.equals("ENTREGADO")  ? "selected" : "" %>>Entregado</option>
                  <option value="CANCELADO"  <%= estadoActual.equals("CANCELADO")  ? "selected" : "" %>>Cancelado</option>
                </select>
                <button type="submit">Guardar</button>
              </form>
            </td>
          </tr>
          <% } %>
        </tbody>
      </table>
    </div>

  </main>
</div>

</body>
</html>
