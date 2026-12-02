// ================================================================
//  Utilidades compartidas de la capa web - Libreria Brenda
// ================================================================
//  escaparHtml: el gemelo del navegador de libreria.util.HtmlUtil (Java).
//  Fase 2, auditoria #1: todo texto controlado por el usuario (nombres,
//  direcciones, nombres de producto) que cae en innerHTML pasa por aqui.
//  Nunca concatenar datos crudos en HTML.
function escaparHtml(valor) {
  return String(valor == null ? '' : valor).replace(/[&<>"']/g, function (c) {
    return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c];
  });
}
