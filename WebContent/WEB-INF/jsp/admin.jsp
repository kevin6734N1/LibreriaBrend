<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="java.util.*, libreria.models.PedidoResumen, libreria.util.HtmlUtil" %>
<%
    // Fase 4: los datos los trae AdminDashboardServlet como atributos;
    // esta vista ya no hace queries. Los atributos nunca son null porque el
    // servlet los setea siempre antes de hacer forward.
    int pedidosHoy       = (Integer) request.getAttribute("pedidosHoy");
    double ventasHoy     = (Double)  request.getAttribute("ventasHoy");
    int pedidosPendientes = (Integer) request.getAttribute("pedidosPendientes");
    int totalClientes    = (Integer) request.getAttribute("totalClientes");
    List<PedidoResumen> recientes = (List<PedidoResumen>) request.getAttribute("recientes");
%>
<!DOCTYPE html>
<html lang="es">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Panel Admin | Libreria Brenda</title>
  <link rel="stylesheet" href="css/style.css">
  <link rel="stylesheet" href="css/admin.css">
</head>
<body>

<div class="admin-layout">

  <!-- SIDEBAR -->
  <%@ include file="/WEB-INF/jspf/admin-sidebar.jspf" %>

  <!-- MAIN -->
  <main class="admin-main">

    <!-- TOP BAR -->
    <div class="topbar">
      <h2>
        <img src="images/dashboard.png" alt="">
        Dashboard
      </h2>
      <div class="topbar-right">
        <img src="images/usuario.png" style="width:28px;height:28px;" alt="">
        <span><%= libreria.util.Sesion.nombreAdmin(session) != null ? libreria.util.Sesion.nombreAdmin(session) : "Admin" %></span>
        <span class="badge-admin">ADMIN</span>
      </div>
    </div>

    <!-- STATS desde la BD -->
    <div class="stats-grid">
      <div class="stat-card">
        <img src="images/pedidos.png" class="stat-icon-img" alt="Pedidos">
        <div class="stat-num"><%= pedidosHoy %></div>
        <div class="stat-label">Pedidos hoy</div>
      </div>
      <div class="stat-card">
        <img src="images/pendiente.png" class="stat-icon-img" alt="Pendientes">
        <div class="stat-num" style="color:#856404;"><%= pedidosPendientes %></div>
        <div class="stat-label">Pedidos pendientes</div>
      </div>
      <div class="stat-card">
        <img src="images/ventas.png" class="stat-icon-img" alt="Ventas">
        <div class="stat-num" style="color:#00A650;">S/<%= String.format("%,.2f", ventasHoy) %></div>
        <div class="stat-label">Ventas del dia</div>
      </div>
      <div class="stat-card">
        <img src="images/clientes.png" class="stat-icon-img" alt="Clientes">
        <div class="stat-num"><%= totalClientes %></div>
        <div class="stat-label">Clientes registrados</div>
      </div>
    </div>

    <!-- PEDIDOS RECIENTES desde la BD -->
    <h3 class="seccion-titulo">Pedidos recientes</h3>
    <div class="admin-table-wrap">
      <table>
        <thead>
          <tr>
            <th>N Pedido</th>
            <th>Cliente</th>
            <th>Fecha</th>
            <th>Total</th>
            <th>Estado</th>
            <th>Acciones</th>
          </tr>
        </thead>
        <tbody>
          <% if (recientes.isEmpty()) { %>
            <tr>
              <td colspan="6" style="text-align:center;padding:30px;color:#999;">
                No hay pedidos registrados aun.
              </td>
            </tr>
          <% } else {
              for (PedidoResumen p : recientes) {
                String estado    = p.getEstado() != null ? p.getEstado() : "";
                String estadoCss = estado.toLowerCase();
                String cliente   = p.getCliente() != null ? p.getCliente() : "-";
                String fecha     = p.getFecha() != null
                    ? new java.text.SimpleDateFormat("yyyy-MM-dd").format(p.getFecha()) : "-";
                String idPed     = p.getId();
                double total     = p.getTotal();

                // Capitalizar estado para mostrar (PENDIENTE -> Pendiente)
                String estadoDisplay = estado.length() > 0
                    ? estado.charAt(0) + estado.substring(1).toLowerCase()
                    : estado;
          %>
            <tr>
              <td><strong><%= HtmlUtil.escapar(idPed) %></strong></td>
              <td><%= HtmlUtil.escapar(cliente) %></td>
              <td><%= fecha %></td>
              <td>S/ <%= String.format("%.2f", total) %></td>
              <td>
                <span class="badge-estado estado-<%= HtmlUtil.escapar(estadoCss) %>">
                  <%= HtmlUtil.escapar(estadoDisplay) %>
                </span>
              </td>
              <td>
                <a href="<%= request.getContextPath() %>/admin-pedidos.jsp" class="btn-accion btn-ver">Ver pedidos</a>
              </td>
            </tr>
          <% } } %>
        </tbody>
      </table>
    </div>

  </main>
</div>

</body>
</html>
