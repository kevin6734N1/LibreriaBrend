# Sprint 2 — Catálogo y productos

Objetivo: que la tienda se pueda ver y mantener. Catálogo público sin sesión, búsqueda y filtro,
y el CRUD de productos con subida de imagen validada por contenido real.

## Historias

| HU | Historia | Criterio de aceptación | RF |
|---|---|---|---|
| HU-05 | Como visitante, quiero explorar el catálogo, para conocer la oferta sin registrarme. | Solo productos activos; imagen, precio, categoría y stock visibles. | RF-05 |
| HU-06 | Como visitante, quiero buscar y filtrar por categoría, para encontrar rápido un libro. | Filtro por texto y por categoría, combinables; solo productos activos. | RF-06 |
| HU-07 | Como admin, quiero gestionar productos (CRUD + imagen), para mantener el catálogo al día. | Validación de nombre, precio > 0, stock ≥ 0 y categoría existente; imagen solo JPG/PNG/GIF/WEBP verificada por firma binaria. | RF-13 |

## Piezas del sistema

| Pieza | Archivo |
|---|---|
| Catálogo y acciones de producto | `src/libreria/servlets/ProductoServlet.java` |
| Subida de imágenes | `src/libreria/servlets/ImagenProductoServlet.java` |
| Validación de producto | `src/libreria/util/ValidadorProducto.java` |
| Persistencia | `src/libreria/dao/ProductoDAO.java`, `CategoriaInvalidaException.java` |
| Vistas | `WebContent/index.jsp` (catálogo), `WebContent/productos.jsp` (detalle y acciones), `WebContent/js/` |

`ProductoServlet` distingue el método: **GET es público** (catálogo y búsqueda) y las acciones
`crear`, `editar`, `toggleActivo` y `eliminar` son POST que exigen rol de administrador;
`AuthFilter` corta la petición con 401 JSON antes de llegar al servlet.

### La subida de imagen no confía en el cliente

`ImagenProductoServlet` comprueba tres cosas en orden: tamaño y tipo declarado permitidos
(`image/jpeg`, `image/png`, `image/gif`, `image/webp`), **bytes de cabecera reales**
(*magic numbers*) y que la extensión corresponda a la firma. Un `.txt` renombrado a `.png` se
rechaza. El archivo se guarda con un sufijo aleatorio en `WebContent/images/productos/` y el
servlet devuelve el JSON con la ruta y el tamaño.

## Cómo se verifica

| Prueba | Qué cubre |
|---|---|
| `test/libreria/util/ValidadorProductoTest.java` | Nombre obligatorio, precio > 0, stock no negativo, categoría obligatoria y acumulación de errores. |
| `test/integration/http-tests.sh` (114 comprobaciones) | Catálogo público, búsqueda, y CRUD de producto con sesión de administrador (incluido el rechazo de una imagen falsa por firma). |

```bash
BASE=http://localhost:8080/LibreriaBrend DB_NAME=libreria_brenda_test \
  bash test/integration/http-tests.sh
```

## Decisiones que se notan aquí

- **El catálogo no expone productos inactivos** aunque se consulte por ID: la condición viaja
  en el SQL, no en la vista.
- **La categoría se valida contra la base** y lanza `CategoriaInvalidaException`: sin
  categorías fantasma creadas desde un formulario.
- **La imagen es un archivo del contenedor**, no un BLOB: el WAR la sirve y el borrado de un
  producto no deja huérfanos lógicos en la base (sí puede quedar el archivo en disco, ver
  [../../arquitectura.md §11](../../arquitectura.md)).

## Límite conocido

La búsqueda filtra en SQL con `LIKE`; para el volumen académico es suficiente, pero no es un
buscador con índice de texto completo.
