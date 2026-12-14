# E-commerce: prueba técnica PRT-232

Aplicación de e-commerce para gestionar productos, inventario y órdenes. Incluye login,
gestión de usuarios, búsqueda de productos, tres reportes, auditoría y reglas de descuento. El
alcance y los supuestos están en [`docs/requirements.md`](docs/requirements.md).

> **Estado:** la base técnica está lista: módulos del backend, análisis estático,
> contenedores y CI. Las features de negocio se construyen a continuación, en el orden del
> [plan](docs/plan-implementacion.md).

## Stack

| Parte | Tecnología |
|---|---|
| Backend | Java 21, Spring Boot 4.2, Spring Security (JWT), Spring Data JPA, Flyway |
| Base de datos | PostgreSQL 18 |
| Frontend | Angular 22, TypeScript, Vitest |
| Calidad | Error Prone + NullAway (nulabilidad con JSpecify), Prettier |
| Pruebas | JUnit 6, Testcontainers 2 |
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

Las peticiones autenticadas llevan `Authorization: Bearer <accessToken>`.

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
- `frontend`: instalación, formato, pruebas y build;
- `images`: construcción de las dos imágenes Docker, sin publicarlas.

En los PR solo corre lo que el cambio toca: un cambio en `backend/` no ejecuta el job del
frontend, y un PR solo de documentación no ejecuta ninguno. Los push a `main` lo ejecutan todo.

`main` está protegida: los cambios entran por PR con los tres checks en verde. Dependabot
propone cada semana las actualizaciones de dependencias, actions e imágenes base.

## Documentación

- [`docs/requirements.md`](docs/requirements.md): alcance, reglas de descuento y supuestos.
- [`docs/adr/`](docs/adr/README.md): decisiones de arquitectura.
- [`docs/plan-implementacion.md`](docs/plan-implementacion.md): plan y estado.
