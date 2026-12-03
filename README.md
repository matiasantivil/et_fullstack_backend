# PixelZone · Backend (API REST)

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
| GET | `/api/v1/auth/perfil` | Autenticado |
| GET | `/api/v1/productos`, `/{id}`, `/ofertas`, `/stock-critico` | Público |
| POST/PUT/DELETE | `/api/v1/productos` | ADMINISTRADOR |
| GET | `/api/v1/categorias` | Público |
| POST/DELETE | `/api/v1/categorias` | ADMINISTRADOR |
| GET | `/api/v1/regiones`, `/{id}/comunas` | Público |
| GET/POST/PUT/DELETE | `/api/v1/usuarios` | ADMINISTRADOR |
| POST | `/api/v1/ordenes` | Autenticado (checkout) |
| GET | `/api/v1/ordenes/mias` | Autenticado |
| GET | `/api/v1/ordenes`, `/{id}` | ADMINISTRADOR, VENDEDOR |
| PUT | `/api/v1/ordenes/{id}/estado` | ADMINISTRADOR |
| POST | `/api/v1/mensajes` | Público (formulario de contacto) |
| GET | `/api/v1/mensajes` | ADMINISTRADOR |

## Seguridad

- Contraseñas cifradas con BCrypt.
- `accessToken` (15 min) en el header `Authorization: Bearer <token>`.
- `refreshToken` (7 días) para renovar la sesión en `/auth/refresh` sin volver a ingresar la contraseña.
- API sin estado (stateless) y respuestas 401/403 en JSON.

## Pruebas

```bash
mvn test
```

Incluye pruebas del validador de RUN y pruebas de integración con MockMvc (catálogo público, login, permisos por rol, validaciones y regla de stock).

## Autor

Proyecto individual desarrollado por **Matías**.
