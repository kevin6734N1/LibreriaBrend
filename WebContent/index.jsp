<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<!DOCTYPE html>
<html lang="es">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Librería Brenda | Tienda Online</title>
  <link rel="stylesheet" href="css/style.css">
</head>
<body>

  <a href="#contenido-principal" class="skip-link">Saltar al contenido principal</a>

  <!-- ===== NAVBAR (compartido: WEB-INF/jspf/navbar.jspf) ===== -->
  <% request.setAttribute("navbar.busqueda", Boolean.TRUE); %>
  <%@ include file="/WEB-INF/jspf/navbar.jspf" %>

  <main id="contenido-principal">

  <!-- ===== CATEGORÍAS ===== -->
  <div class="categorias-bar">
    <a href="#" role="button" class="active" onclick="filtrar('todos')">
      <img src="images/todos.png" class="icon-img" alt=""> Todos
    </a>
    <a href="#" role="button" onclick="filtrar('libros')">
      <img src="images/libro-logo.png" class="icon-img" alt=""> Libros
    </a>
    <a href="#" role="button" onclick="filtrar('cuadernos')">
      <img src="images/productos.png" class="icon-img" alt=""> Cuadernos
    </a>
    <a href="#" role="button" onclick="filtrar('lapiceros')">
      <img src="images/tienda.png" class="icon-img" alt=""> Lapiceros
    </a>
    <a href="#" role="button" onclick="filtrar('mochilas')">
      <img src="images/mochila-silueta.png" class="icon-img" alt=""> Mochilas
    </a>
    <a href="#" role="button" onclick="filtrar('arte')">
      <img src="images/acuarelas.png" class="icon-img" alt=""> Arte
    </a>
    <a href="#" role="button" onclick="filtrar('oficina')">
      <img src="images/dashboard.png" class="icon-img" alt=""> Oficina
    </a>
  </div>

  <!-- ===== BANNER ===== -->
  <div class="banner">
    <div>
      <h1>¡Bienvenido a Librería Brenda!</h1>
      <p>Encuentra todo para tus estudios y oficina con los mejores precios</p>
      <a href="#productos" class="btn-banner">Ver catálogo</a>
    </div>
  </div>

  <!-- ===== OFERTAS ===== -->
  <h2 class="seccion-titulo">🔥 Ofertas del día</h2>
  <div class="productos-grid" id="productos" aria-live="polite" aria-busy="true">
    <p id="productos-cargando" style="padding:40px;text-align:center;color:#666;grid-column:1/-1">
      Cargando productos...
    </p>
  </div>

  </main>

  <!-- ===== FOOTER ===== -->
  <footer class="footer">
    <p><strong>Librería Brenda</strong> | Lima, Perú &nbsp;|&nbsp; © 2026 Todos los derechos reservados</p>
    <p style="margin-top:6px; font-size:0.8rem;">Proyecto académico - IHC G2 | ISC</p>
  </footer>

  <script src="js/util.js"></script>
  <script src="js/carrito.js"></script>
  <script src="js/menu-cuenta.js"></script>
  <script>
    // ================================================================
    //  PRODUCTOS — cargados desde MySQL vía ProductoServlet
    //  (antes eran 10 tarjetas fijas escritas a mano en el HTML)
    // ================================================================
    function crearTarjetaProducto(p) {
      var imagen = (p.imagen && p.imagen.trim() !== '') ? p.imagen : 'images/productos.png';
      var categoria = (p.categoria || '').toLowerCase();
      // Todo lo que el admin escribio en el producto es texto de usuario:
      // pasa por escaparHtml() antes de tocar innerHTML (Fase 2, auditoria #1).
      var imagenEsc = escaparHtml(imagen);
      var nombreEsc = escaparHtml(p.nombre);
      var etiquetaEsc = escaparHtml(p.etiqueta);

      var badge = (p.etiqueta && p.etiqueta.trim() !== '')
        ? '<span class="badge-oferta">' + etiquetaEsc + '</span>'
        : '';

      // Misma regla de envío gratis que usa el carrito (>= S/30)
      var envio = (p.precio >= 30)
        ? '<p class="envio">✅ Envío gratis</p>'
        : '<p class="envio">✅ Envío gratis desde S/30</p>';

      var card = document.createElement('div');
      card.className = 'producto-card';
      card.dataset.categoria = categoria;
      card.innerHTML =
        '<div class="img-wrap">' +
          '<img src="' + imagenEsc + '" alt="' + nombreEsc + '">' +
        '</div>' +
        '<div class="info">' +
          badge +
          '<p class="nombre">' + nombreEsc + '</p>' +
          '<p class="precio"><span>S/</span>' + p.precio.toFixed(2) + '</p>' +
          envio +
          '<button type="button" class="btn-leer-voz" aria-pressed="false" aria-label="Leer en voz alta: ' + nombreEsc + '">🔊 Escuchar</button>' +
          '<button class="btn-agregar" data-id="' + p.id + '" data-nombre="' + nombreEsc + '" data-precio="' + p.precio + '" aria-label="Agregar ' + nombreEsc + ' al carrito">' +
            '+ Agregar al carrito' +
          '</button>' +
        '</div>';

      // Texto que lee el boton 🔊 (pieza 3). Va como dataset y no en un
      // atributo onclick para no pelear con comillas ni apostrofes.
      // "12.50" se lee "12 con 50 soles": suena natural en la sintesis.
      var precioTxt = p.precio.toFixed(2).replace('.', ' con ');
      card.dataset.textoVoz = p.nombre + '. ' +
        (p.descripcion ? p.descripcion + '. ' : '') +
        'Categoría: ' + (p.categoria || 'sin categoría') + '. ' +
        'Precio: ' + precioTxt + ' soles.' +
        (p.precio >= 30 ? ' Envío gratis.' : '');

      return card;
    }

    function cargarProductos() {
      var grid = document.getElementById('productos');

      fetch('ProductoServlet')
        .then(function(r) { return r.json(); })
        .then(function(data) {
          var activos = data.filter(function(p) { return p.activo; });

          grid.innerHTML = '';

          if (activos.length === 0) {
            grid.innerHTML = '<p style="padding:40px;text-align:center;color:#666;grid-column:1/-1">No hay productos disponibles por el momento.</p>';
            return;
          }

          activos.forEach(function(p) {
            grid.appendChild(crearTarjetaProducto(p));
          });
          grid.setAttribute('aria-busy', 'false');
        })
        .catch(function(e) {
          console.error('Error cargando productos:', e);
          grid.innerHTML = '<p style="padding:40px;text-align:center;color:#c0392b;grid-column:1/-1">No se pudieron cargar los productos. Intenta recargar la página.</p>';
          grid.setAttribute('aria-busy', 'false');
        });
    }

    document.addEventListener('DOMContentLoaded', cargarProductos);

    // Fase 2: el nombre del producto viaja en data-* (escapado) y el click
    // se resuelve por delegacion; antes se inyectaba crudo en un onclick,
    // con lo que un nombre maligno escapaba el atributo (auditoria #1).
    document.addEventListener('DOMContentLoaded', function () {
      var grid = document.getElementById('productos');
      if (!grid) return;
      grid.addEventListener('click', function (e) {
        var btn = e.target.closest('.btn-agregar');
        if (btn) agregarCarrito(Number(btn.dataset.id), btn.dataset.nombre, Number(btn.dataset.precio));
      });
    });

    function filtrar(cat) {
      const cards = document.querySelectorAll('.producto-card');
      cards.forEach(c => {
        c.style.display = (cat === 'todos' || c.dataset.categoria === cat) ? '' : 'none';
      });
      document.querySelectorAll('.categorias-bar a').forEach(a => {
        a.classList.remove('active');
        a.removeAttribute('aria-current');
      });
      var link = event.target.closest('a');
      if (link) {
        link.classList.add('active');
        link.setAttribute('aria-current', 'true');
      }
    }

    function buscarProductos() {
      const q = document.getElementById('busqueda').value.toLowerCase();
      document.querySelectorAll('.producto-card').forEach(c => {
        const nombre = c.querySelector('.nombre').textContent.toLowerCase();
        c.style.display = nombre.includes(q) ? '' : 'none';
      });
    }

    document.getElementById('busqueda').addEventListener('keydown', e => {
      if (e.key === 'Enter') buscarProductos();
    });
  </script>
<script src="js/accesibilidad.js"></script>
<script src="<%= request.getContextPath() %>/js/brenda-chat.js" defer></script>
<brenda-chat
  mode="floating"
  session-key="brenda_tienda_sid"
  endpoint="<%= request.getContextPath() %>/ChatTiendaServlet"
  title="Asistente de Compras"
  placeholder="Busca útiles, precios o stock...">
</brenda-chat>
</body>
</html>
