# E-commerce: prueba técnica PRT-232

Aplicación de e-commerce para gestionar productos, inventario y órdenes. Incluye login,
gestión de usuarios, búsqueda de productos, tres reportes, auditoría y reglas de descuento. El
alcance y los supuestos están en [`docs/requirements.md`](docs/requirements.md).

> **Estado:** completa. Backend y frontend cubren identidad, catálogo, inventario, órdenes con
> descuentos, los tres reportes y la auditoría. Las pruebas, el análisis estático, los
> contenedores y el CI están activos, y hay datos de ejemplo para la demostración. El detalle
> de cada paso está en el [plan](docs/plan-implementacion.md).

## Stack

| Parte | Tecnología |
|---|---|
| Backend | Java 21, Spring Boot 4.2, Spring Security (JWT), Spring Data JPA, Flyway |
| Base de datos | PostgreSQL 18 |
| Frontend | Angular 22 (componentes standalone, signals, sin Zone.js), Angular Material, TypeScript |
| Calidad | Error Prone + NullAway (nulabilidad con JSpecify), ESLint con `angular-eslint`, Prettier |
| Pruebas | JUnit 6, Testcontainers 2 (PostgreSQL real), Vitest |
| Infraestructura | Docker, Docker Compose, nginx, GitHub Actions, Dependabot |

## Arquitectura

Monolito modular hexagonal con un módulo Maven por capa:

```text
backend/
├── domain/        agregados, reglas de negocio y puertos (sin Spring)
├── application/   casos de uso: comandos, consultas y handlers
├── persistence/   adaptadores JPA y migraciones de Flyway
├── security/      adaptadores de hash de contraseñas y JWT
├── composition/   enlaza puertos e implementaciones (@Bean)
└── http/          ejecutable: API REST bajo /api
```

- El compilador hace cumplir las dependencias entre capas mediante los alcances de Maven:
  `http` no puede importar `persistence` ni `security`.
- Un `null` sin comprobar no compila (NullAway en modo JSpecify).
- En contenedores, nginx sirve el frontend y reenvía `/api` al backend, así que el navegador
  ve un único origen y no hace falta CORS.
- El stock se descuenta con un `UPDATE` condicional atómico: nunca queda negativo, ni siquiera
  con compras simultáneas.
- El frontend (`frontend/`) separa `core`, `shared` y una carpeta por feature, cada una cargada
  bajo demanda.

Las decisiones y sus motivos están en los [ADR](docs/adr/README.md).

## Requisitos

- Para ejecutar la aplicación: Docker con Docker Compose.
- Para desarrollar: JDK 21 (un build OpenJDK; el backend usa el Maven Wrapper incluido),
  Node.js 24 y Docker para las pruebas con Testcontainers.

## Ejecución con Docker

```bash
cp .env.example .env      # credenciales, secreto JWT y primer administrador; cambiarlos
docker compose up --build
```

La aplicación queda en <http://localhost:8090>. El puerto se cambia con `FRONTEND_PORT` en
`.env`. Solo se publica el frontend: el backend y la base de datos no son accesibles desde el
host. El frontend espera a que el backend responda en `/actuator/health`.

Variables de `.env` del backend:

| Variable | Uso |
|---|---|
| `JWT_SECRET` | Clave HS256 de los tokens, de al menos 32 bytes (`openssl rand -base64 48`). Sin ella el backend no arranca. |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | Primer `ADMIN`, creado al arrancar si no existe ninguno. Vacías, no se crea. |
| `FLYWAY_LOCATIONS` | Dónde busca Flyway los scripts de la base. Con `classpath:db/sample` (el valor de `.env.example`) carga los datos de ejemplo; solo con `classpath:db/migration`, la base empieza vacía. |

### Datos de ejemplo

Con `FLYWAY_LOCATIONS=classpath:db/migration,classpath:db/sample`, Flyway (la herramienta que
versiona el esquema de la base) aplica además
`backend/persistence/src/main/resources/db/sample/R__sample_data.sql`, un script repetible que
no forma parte del esquema:

- **15 productos** en 7 categorías, uno agotado (`MON-24-FHD`) y uno descontinuado
  (`TAB-10`, inactivo pero con ventas).
- **6 clientes** con la contraseña `Demo-2026!` (solo para la demostración):

  | Correo | Para qué sirve |
  |---|---|
  | `ana.perez@example.com` | Cliente frecuente: 6 órdenes, con los tres descuentos combinados (65 %). |
  | `luis.gomez@example.com` | 4 órdenes, una aleatoria, y un login fallido en la auditoría. |
  | `maria.rodriguez@example.com` | Compró la tableta que después se descontinuó. |
  | `carlos.martinez@example.com` | 2 órdenes, una aleatoria. |
  | `sofia.herrera@example.com` | 1 orden. |
  | `jorge.ramirez@example.com` | Desactivado: no puede iniciar sesión, pero su orden sigue en los reportes. |

- **17 órdenes** entre octubre y diciembre de 2026, con sus líneas, sus descuentos y su
  auditoría. Los importes no están escritos a mano: el script los calcula con las reglas de
  `docs/requirements.md`, y `SampleDataTest` comprueba que coinciden con los del dominio.

No hay administrador de ejemplo: el administrador es el de `ADMIN_EMAIL` y `ADMIN_PASSWORD`.
El script solo inserta lo que falta, así que aplicarlo dos veces no cambia nada. Se puede
desactivar después quitando `classpath:db/sample`; los datos ya cargados se quedan. Si la base
ya tiene un usuario o un producto con un correo o un SKU de ejemplo, el backend no arranca y lo
explica: hay que cargarlos en una base vacía.

## API

Bajo `/api`, con JSON. Los errores responden `application/problem+json` (RFC 9457).

| Método y ruta | Acceso | Qué hace |
|---|---|---|
| `POST /api/auth/register` | Público | Registra un `CUSTOMER`. |
| `POST /api/auth/login` | Público | Devuelve `accessToken` (JWT de una hora), `expiresAt` y el usuario. |
| `GET /api/users/me` | Autenticado | La cuenta del usuario del token. |
| `GET /api/users?page=0&size=20` | `ADMIN` | Lista paginada, ordenada por email. |
| `GET /api/users/{id}` | `ADMIN` | Detalle de un usuario. |
| `POST /api/users` | `ADMIN` | Crea un usuario con cualquier rol. |
| `PATCH /api/users/{id}` | `ADMIN` | Activa o desactiva (`{"enabled": false}`). |
| `GET /api/products` | Público | Búsqueda paginada: `q`, `category`, `minPrice`, `maxPrice`, `status` (solo `ADMIN`), `sort` (`NAME`, `PRICE_ASC`, `PRICE_DESC`, `NEWEST`), `page`, `size`. |
| `GET /api/products/{id}` | Público | Detalle de un producto activo (`ADMIN`: también inactivos). |
| `POST /api/products` | `ADMIN` | Crea un producto. |
| `PUT /api/products/{id}` | `ADMIN` | Reemplaza nombre, descripción, categoría y precio (el SKU no cambia). |
| `PATCH /api/products/{id}` | `ADMIN` | Activa o desactiva (`{"active": false}`). |
| `DELETE /api/products/{id}` | `ADMIN` | Baja lógica: desactiva el producto. |
| `GET /api/inventory?page=0&size=20` | `ADMIN` | Stock de todos los productos, inactivos incluidos, por nombre. |
| `GET /api/inventory/{productId}` | `ADMIN` | Stock de un producto. |
| `POST /api/inventory/{productId}/adjustments` | `ADMIN` | Suma o resta unidades (`{"type": "INCREASE", "quantity": 10}`); devuelve el stock resultante. |
| `POST /api/orders` | `CUSTOMER` | Orden manual: `{"lines": [{"productId": "…", "quantity": 2}]}`, de 1 a 50 líneas. |
| `POST /api/orders/random` | `CUSTOMER` | Orden aleatoria: el sistema elige de 1 a 3 productos con stock. |
| `GET /api/orders?page=0&size=20` | Autenticado | Las órdenes propias (`ADMIN`: todas), de la más reciente a la más antigua. |
| `GET /api/orders/{id}` | Autenticado | Detalle con líneas, descuentos aplicados y total. La de otro cliente responde 404. |
| `GET /api/reports/active-products?page=0&size=20` | `ADMIN` | Productos activos con su stock. |
| `GET /api/reports/top-selling-products` | `ADMIN` | Top 5 de productos por unidades vendidas. |
| `GET /api/reports/top-customers` | `ADMIN` | Top 5 de clientes por número de órdenes. |
| `GET /api/audit` | `ADMIN` | Auditoría paginada, de lo más reciente a lo más antiguo: `actorId`, `action`, `from` (incluido) y `to` (excluido) en ISO-8601, `page`, `size`. |

Las peticiones autenticadas llevan `Authorization: Bearer <accessToken>`.

Errores habituales: 400 (petición inválida), 401 (sin token o caducado), 403 (rol
insuficiente), 404 (no existe o no es visible para quien pregunta), 409 (correo o SKU
duplicado) y 422 (regla de negocio, por ejemplo stock insuficiente). Las reglas de descuento y
los supuestos de cada área están en [`docs/requirements.md`](docs/requirements.md).

Para inspeccionar la base de datos en desarrollo, el perfil `tools` añade pgAdmin:

```bash
docker compose --profile tools up -d
```

pgAdmin queda en <http://127.0.0.1:5051>, sin pantalla de login y con el servidor
«ecommerce (compose)» ya registrado y conectado con las credenciales de `.env`. Solo escucha
en `127.0.0.1`; el puerto se cambia con `PGADMIN_PORT`.

Para detenerla y borrar los datos:

```bash
docker compose --profile tools down -v
```

## Desarrollo

### Backend

Desde `backend/`:

```bash
./mvnw -B verify                           # compila (con Error Prone y NullAway) y ejecuta las pruebas
./mvnw spring-boot:test-run -pl http -am   # arranca en :8080 contra un PostgreSQL de Testcontainers
```

Las pruebas y el arranque local levantan PostgreSQL con Testcontainers, así que Docker debe
estar corriendo. El arranque local usa los valores de prueba de
`http/src/test/resources/config/application.properties`: secreto JWT y administrador
`admin@ecommerce.test` / `admin-test-password`, solo para la máquina local.

### Frontend

Desde `frontend/`:

```bash
npm ci
npm start                    # http://localhost:4200; reenvía /api a localhost:8080
npx ng test --watch=false
npx prettier --check src
npm run lint                 # ESLint con angular-eslint
npm run build
```

## Integración continua

[`.github/workflows/ci.yml`](.github/workflows/ci.yml) se ejecuta en cada PR a `main` y en
cada push a `main`, con tres jobs en paralelo:

- `backend`: `./mvnw -B -ntp verify`;
- `frontend`: instalación, formato (Prettier), ESLint, pruebas y build;
- `images`: construcción de las dos imágenes Docker, sin publicarlas.

En los PR solo corre lo que el cambio toca: un cambio en `backend/` no ejecuta el job del
frontend, y un PR solo de documentación no ejecuta ninguno. Los push a `main` lo ejecutan todo.

`main` está protegida: los cambios entran por PR con los tres checks en verde. Dependabot
propone cada semana las actualizaciones de dependencias, actions e imágenes base.

## Documentación

- [`docs/requirements.md`](docs/requirements.md): alcance, reglas de descuento y supuestos.
- [`docs/adr/`](docs/adr/README.md): decisiones de arquitectura.
- [`docs/plan-implementacion.md`](docs/plan-implementacion.md): plan y estado.
