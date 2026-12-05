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

Al iniciar por primera vez se cargan regiones y comunas, 4 categorías, 8 productos, una orden de ejemplo y estos usuarios:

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
model/        Entidades JPA: Region, Comuna, Categoria, Producto, Usuario, Orden, DetalleOrden
dto/          Objetos de entrada/salida con validaciones (Bean Validation)
security/     Generación y verificación de JWT, filtro de autenticación
config/       Seguridad por roles, CORS, Swagger y datos iniciales
validation/   Validador de RUN chileno y patrón de correos permitidos
exception/    Manejo centralizado de errores en JSON
```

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

Incluye pruebas del validador de RUN y pruebas de integración con MockMvc (catálogo público, login, permisos por rol, validaciones, regla de stock, contacto, productos con órdenes, perfil, cambio de contraseña y cancelación de órdenes). Resultado: 37 pruebas, 0 fallas (incluye pruebas unitarias de JwtService y de las reglas de negocio de productos y órdenes).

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
