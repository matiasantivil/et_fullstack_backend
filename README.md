# PixelZone · Backend (API REST)

[![Pruebas backend](https://github.com/matiasantivil/et_fullstack_backend/actions/workflows/pruebas.yml/badge.svg)](https://github.com/matiasantivil/et_fullstack_backend/actions/workflows/pruebas.yml)

API REST de la tienda online de videojuegos **PixelZone**, asignatura **DSY1104 Desarrollo Fullstack II** (Duoc UC).
Construida con **Spring Boot 3**, **Spring Data JPA**, **Spring Security + JWT** y documentada con **Swagger (springdoc-openapi)**.

## Requisitos

- Java 17 o superior
- Maven 3.9+ (o usar el de tu IDE)
- MySQL 8 (XAMPP, MySQL Workbench o Docker). La base `pixelzone` se crea sola.

## Ejecutar

```bash
# Con MySQL (perfil por defecto). Usuario root sin clave, o define DB_USUARIO / DB_CLAVE
mvn spring-boot:run

# Sin MySQL, con base en memoria H2
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```

- API: `http://localhost:8080/api/v1`
- Swagger UI: `http://localhost:8080/swagger-ui.html` (botón **Authorize** → pega el `accessToken`)
- Consola H2 (solo perfil h2): `http://localhost:8080/h2-console` con JDBC URL `jdbc:h2:mem:pixelzone`

Al iniciar por primera vez se cargan regiones y comunas, 4 categorías, 8 productos, una orden de ejemplo, 2 artículos del blog, los cupones `DUOC10` (10 %) y `PIXEL20` (20 % desde $40.000) y estos usuarios:

| Rol | Correo | Contraseña |
|---|---|---|
| ADMINISTRADOR | admin@duoc.cl | admin123 |
| VENDEDOR | vendedor@duoc.cl | vende123 |
| CLIENTE | cliente@gmail.com | cliente1 |

## Variables de entorno

| Variable | Uso | Valor por defecto |
|---|---|---|
| `PERFIL` | Perfil de base de datos (`mysql` o `h2`) | `mysql` |
| `DB_URL`, `DB_USUARIO`, `DB_CLAVE` | Conexión MySQL | `localhost:3306/pixelzone`, `root`, vacío |
| `JWT_SECRETO` | Clave Base64 (≥ 32 bytes) para firmar los JWT | clave de desarrollo |
| `CORS_ORIGENES` | Orígenes permitidos del frontend | `http://localhost:5173` |

## Arquitectura

```
controller/   Controladores REST (versionados en /api/v1)
service/      Lógica de negocio (stock, precios, reglas de compra, usuarios)
repository/   Repositorios Spring Data JPA
model/        Entidades JPA: Region, Comuna, Categoria, Producto, Usuario, Orden, DetalleOrden, Mensaje,
              Articulo, Resena, Favorito, Cupon, ItemCarrito, Pago, Despacho, MovimientoStock
dto/          Objetos de entrada/salida con validaciones (Bean Validation)
security/     Generación y verificación de JWT, filtro de autenticación
config/       Seguridad por roles, CORS, Swagger y datos iniciales
validation/   Validador de RUN chileno y patrón de correos permitidos
exception/    Manejo centralizado de errores en JSON
```

## Microservicios

La API está organizada en **16 microservicios** dentro del mismo proyecto Spring Boot. Cada uno tiene su propio controlador, servicio, repositorio y entidades, su ruta base versionada y su grupo en Swagger (selector **Select a definition** arriba a la derecha de `swagger-ui.html`; el grupo `00-todos` muestra la API completa).

| N° | Microservicio | Ruta base | Responsabilidad |
|---|---|---|---|
| 1 | Autenticación | `/api/v1/auth` | Login, registro, refresh token, perfil y contraseña |
| 2 | Usuarios | `/api/v1/usuarios` | CRUD de usuarios (ADMINISTRADOR) |
| 3 | Productos | `/api/v1/productos` | Catálogo, ofertas y stock crítico |
| 4 | Categorías | `/api/v1/categorias` | Categorías del catálogo |
| 5 | Regiones | `/api/v1/regiones` | Regiones y comunas de Chile |
| 6 | Órdenes | `/api/v1/ordenes` | Checkout, mis compras, estados y cancelación |
| 7 | Contacto | `/api/v1/mensajes` | Formulario de contacto |
| 8 | Blog | `/api/v1/blog` | Artículos y noticias (lectura pública, publica el ADMINISTRADOR) |
| 9 | Reseñas | `/api/v1/resenas` | Calificación 1 a 5 y comentario; solo quien compró, una vez por producto |
| 10 | Favoritos | `/api/v1/favoritos` | Lista de deseos del usuario autenticado |
| 11 | Cupones | `/api/v1/cupones` | Cupones de descuento: validación pública y administración; `POST /ordenes` acepta `codigoCupon` y aplica el descuento |
| 12 | Carrito | `/api/v1/carrito` | Carrito guardado en el servidor con las reglas de stock del checkout |
| 13 | Pagos | `/api/v1/pagos` | Pasarela de pago simulada, historial y reembolsos |
| 14 | Despachos | `/api/v1/despachos` | Cotización de envío y seguimiento de la orden |
| 15 | Reportes | `/api/v1/reportes` | Resumen de ventas, más vendidos y ventas por categoría |
| 16 | Inventario | `/api/v1/inventario` | Entradas, salidas y ajustes de stock con historial (kardex) |

## Endpoints principales

| Método | Ruta | Acceso |
|---|---|---|
| POST | `/api/v1/auth/login` | Público |
| POST | `/api/v1/auth/registro` | Público (crea CLIENTE) |
| POST | `/api/v1/auth/refresh` | Público (requiere refresh token) |
| GET/PUT | `/api/v1/auth/perfil` | Autenticado (ver y editar sus datos) |
| PUT | `/api/v1/auth/password` | Autenticado (exige la contraseña actual) |
| GET | `/api/v1/productos`, `/{id}`, `/ofertas`, `/stock-critico` | Público |
| POST/PUT/DELETE | `/api/v1/productos` | ADMINISTRADOR |
| GET | `/api/v1/categorias` | Público |
| POST/DELETE | `/api/v1/categorias` | ADMINISTRADOR |
| GET | `/api/v1/regiones`, `/{id}/comunas` | Público |
| GET/POST/PUT/DELETE | `/api/v1/usuarios` | ADMINISTRADOR |
| POST | `/api/v1/ordenes` | ADMINISTRADOR, CLIENTE (checkout con método de entrega) |
| GET | `/api/v1/ordenes/mias` | Autenticado |
| PUT | `/api/v1/ordenes/{id}/cancelar` | Dueño de la orden, solo si está PAGADA |
| GET | `/api/v1/ordenes`, `/{id}` | ADMINISTRADOR, VENDEDOR |
| PUT | `/api/v1/ordenes/{id}/estado` | ADMINISTRADOR |
| POST | `/api/v1/mensajes` | Público (formulario de contacto) |
| GET | `/api/v1/mensajes` | ADMINISTRADOR |
| GET | `/api/v1/blog`, `/{slug}` | Público |
| POST/PUT/DELETE | `/api/v1/blog` | ADMINISTRADOR |
| GET | `/api/v1/resenas/producto/{id}` | Público (reseñas y promedio) |
| POST | `/api/v1/resenas/producto/{id}` | ADMINISTRADOR, CLIENTE (que compró el producto) |
| DELETE | `/api/v1/resenas/{id}` | Autor de la reseña o ADMINISTRADOR |
| GET/POST/DELETE | `/api/v1/favoritos`, `/{productoId}` | Autenticado |
| GET | `/api/v1/cupones/validar?codigo=&subtotal=` | Público |
| GET/POST/PUT/DELETE | `/api/v1/cupones` | ADMINISTRADOR |
| GET/DELETE | `/api/v1/carrito` | Autenticado |
| PUT/DELETE | `/api/v1/carrito/items/{productoId}` | Autenticado |
| POST | `/api/v1/pagos` | ADMINISTRADOR, CLIENTE (dueño de la orden) |
| GET | `/api/v1/pagos/orden/{id}` | Dueño de la orden, ADMINISTRADOR, VENDEDOR |
| GET | `/api/v1/pagos` | ADMINISTRADOR, VENDEDOR |
| PUT | `/api/v1/pagos/{id}/reembolso` | ADMINISTRADOR (solo órdenes anuladas) |
| GET | `/api/v1/despachos/cotizar?subtotal=&metodo=` | Público |
| GET | `/api/v1/despachos/orden/{id}` | Dueño de la orden, ADMINISTRADOR, VENDEDOR |
| PUT | `/api/v1/despachos/orden/{id}` | ADMINISTRADOR (empresa y código de seguimiento) |
| GET | `/api/v1/reportes/resumen`, `/top-productos`, `/ventas-por-categoria` | ADMINISTRADOR, VENDEDOR |
| GET | `/api/v1/inventario/movimientos` | ADMINISTRADOR, VENDEDOR |
| POST | `/api/v1/inventario/movimientos` | ADMINISTRADOR |

## Reglas de la tienda

- **Entrega:** despacho a domicilio $3.990 (gratis desde $50.000 en productos) o retiro en tienda gratis. El costo lo calcula el servidor.
- **Estados de una orden:** PAGADA → ENVIADA → ENTREGADA. El cliente puede **cancelar** mientras está PAGADA y el administrador puede **rechazar**; en ambos casos el stock vuelve al inventario una sola vez y la orden no se puede reactivar.
- **Stock sin sobreventa:** al comprar, cada producto se lee con bloqueo de escritura (`SELECT … FOR UPDATE`) en orden de id, así dos compras simultáneas no venden la misma unidad.
- **Perfil:** cada usuario edita sus datos y cambia su contraseña; RUN, correo y rol solo los cambia el administrador.

## Seguridad

- Contraseñas cifradas con BCrypt.
- `accessToken` (15 min) en el header `Authorization: Bearer <token>`.
- `refreshToken` (7 días) para renovar la sesión en `/auth/refresh` sin volver a ingresar la contraseña.
- API sin estado (stateless) y respuestas 401/403 en JSON.
- Doble barrera de permisos: reglas por URL en `SecurityConfig` y `@PreAuthorize` en los métodos de los controladores (`@EnableMethodSecurity`).

## Pruebas

```bash
mvn test
```

Incluye pruebas del validador de RUN y pruebas de integración con MockMvc (catálogo público, login, permisos por rol, validaciones, regla de stock, contacto, productos con órdenes, perfil, cambio de contraseña y cancelación de órdenes). Resultado: 49 pruebas, 0 fallas (incluye pruebas unitarias de JwtService y de las reglas de negocio de productos y órdenes, entre ellas el descuento por cupón al crear una orden, y una prueba de integración por cada microservicio nuevo: blog, reseñas, favoritos, cupones, carrito, pagos, despachos, reportes, inventario y grupos de Swagger).

## Flujo de trabajo en Git

- `main` tiene siempre la versión estable; cada cambio se hace en una rama propia (`feature/*`, `fix/*`, `test/*`, `docs/*`, `ci/*`) y se integra con merge mediante un pull request, solo cuando las pruebas de GitHub Actions pasan.
- Los mensajes de commit siguen el formato `tipo(alcance): descripción`.
- Las mejoras se registran como [issues](https://github.com/matiasantivil/et_fullstack_backend/issues?q=is%3Aissue) y se cierran desde el [pull request](https://github.com/matiasantivil/et_fullstack_backend/pulls?q=is%3Apr) que las resuelve.
- [GitHub Actions](https://github.com/matiasantivil/et_fullstack_backend/actions) corre `mvn test` (perfil H2) y el empaquetado en cada push a `main` y en cada pull request.
- Proyecto individual: todos los commits son del autor. El archivo `.mailmap` agrupa las tres identidades de Git que se usaron (`git shortlog -sne`).

## Documentación

Documentos de entrega de la EFT, en el orden de los entregables:

| N° | Documento |
| --- | --- |
| 1 | [ERS](docs/01-ERS-PixelZone.docx) |
| 2 | [Manual de usuario](docs/02-Manual-de-usuario-PixelZone.docx) |
| 3 | [Documento de cobertura del testing](docs/03-Cobertura-del-testing-PixelZone.docx) |
| 4 | [Documentación de APIs](docs/04-Documentacion-de-APIs-PixelZone.docx) |
| 5 | [Documento APIs e Integración](docs/05-APIs-e-Integracion-PixelZone.docx) |
| 6 | [Verificación de cumplimiento](docs/06-Verificacion-de-cumplimiento-PixelZone.docx) |

La tabla de ítems de la pauta (1.1 a 3.3) con su evidencia y las capturas está en el [índice del frontend](https://github.com/matiasantivil/et_fullstack_frontend/blob/main/docs/README.md). Swagger queda disponible en http://localhost:8080/swagger-ui.html con el backend en ejecución.

## Autor

Proyecto individual desarrollado por **Matías**.
