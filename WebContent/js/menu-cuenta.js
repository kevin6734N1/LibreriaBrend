// ================================================================
//  MENÚ DE CUENTA (dropdown "Hola, {nombre}") — compartido por
//  index, carrito y pedidos (Fase 3: antes eran 3 copias iguales).
//  Requiere el navbar de WEB-INF/jspf/navbar.jspf.
// ================================================================
function toggleCuentaMenu(e) {
  e.stopPropagation();
  var menu = document.getElementById('cuenta-dropdown-menu');
  var abierto = menu ? menu.classList.toggle('show') : false;
  e.currentTarget.setAttribute('aria-expanded', abierto ? 'true' : 'false');
}

document.addEventListener('click', function () {
  var menu = document.getElementById('cuenta-dropdown-menu');
  if (menu) menu.classList.remove('show');
  var btn = document.querySelector('.cuenta-dropdown-btn');
  if (btn) btn.setAttribute('aria-expanded', 'false');
});
