# Plan de implementación: backend de la prueba PRT-232 (e-commerce)

Última actualización: 2026-12-14.

## Contexto

Thomas Greg & Sons envió tres pruebas para el cargo de arquitecto de software. PRT-232 pide un
e-commerce con backend Spring Boot, frontend en TypeScript y PostgreSQL. Los enunciados en PDF
están fuera del repositorio, en `../documentacion/`, porque son confidenciales.

Estado:

- **Hecho:**
  - la arquitectura está acordada y documentada en los ADR 0001–0010 (`docs/adr/`; el 0010
    es el del frontend). Los ADR mandan: si este plan y un ADR difieren, vale el ADR;
  - paso 1a: los seis módulos Maven compilan y `contextLoads` pasa, sin código de negocio;
  - paso 1b: Error Prone + NullAway; un `null` sin comprobar en un paquete `@NullMarked` no
    compila;
  - paso 2, contenedores (ADR 0008): Dockerfiles del backend y del frontend, y `compose.yaml`
    con nginx como proxy de `/api`;
  - paso 2, CI: GitHub Actions y Dependabot;
  - decisiones de negocio: descuentos sumados, auditoría con tabla propia (ADR 0009) y
    `CHECK` en la base de datos (`docs/requirements.md`);
  - paso 2 completo, con el `README.md`;
  - paso 3, features del backend: `identity` (3.1), `catalog` (3.2), `inventory` (3.3),
    `ordering` (3.4), `reporting` (3.5) y la consulta de `audit` (3.6), con las migraciones
    `V1` a `V4`. El paso 3 está completo;
  - paso 4, decisiones del frontend: estructura, estado, sesión e interfaz (ADR 0010);
  - paso 4, frontend: `core` (sesión, interceptores, guards, layout y CSP), `features/auth`
    (login y registro), `features/users` (gestión de usuarios para `ADMIN`),
    `features/catalog` (búsqueda pública y CRUD de productos para `ADMIN`),
    `features/inventory` (stock y ajustes para `ADMIN`), `features/orders` (compra manual y
    aleatoria, listado y detalle), con la migración `V5` que copia el SKU y el nombre del
    producto en cada línea, `features/reports` (los tres reportes para `ADMIN`) y
    `features/audit` (consulta de la auditoría para `ADMIN`), y ESLint en el CI. El paso 4
    está completo.
- **Pendiente:**
  - revisión detallada de `ordering`, `reporting` y `audit` con el dueño;
  - paso 5, entrega: el video.

## Arquitectura acordada

### 1. Módulos por capa y features por paquete

Monolito modular hexagonal, con un módulo Maven por capa.

- **Paquetes:** `com.ecommerce.<capa>.<feature>`, con un paquete raíz propio por módulo.
- **Features:** `identity`, `catalog`, `inventory`, `ordering`, `reporting` y `audit`.

| Módulo | Contenido | Depende de |
|---|---|---|
| `domain` | Agregados, políticas, servicios de dominio, puertos de repositorio y de lectura, paginación, errores de dominio y utilidades de validación | solo JSpecify (`provided`) |
| `application` | Comandos, consultas, handlers, resultados, puertos técnicos, errores de aplicación | `domain`, `spring-tx` |
| `persistence` | Entidades JPA, mapeadores, adaptadores de repositorio y de lectura, Flyway | solo `domain` |
| `security` | Adaptadores técnicos: `PasswordHasher` (BCrypt), `TokenIssuer` y decodificador JWT | `application`, `spring-security-crypto`, `spring-security-oauth2-jose` |
| `composition` | Librería de enlace, sin protocolo: crea todos los beans | todos los anteriores |
| `http` | **Ejecutable:** `@SpringBootApplication`, controladores, DTO de request, `problem+json`, Spring Security | compilación: `application` y `domain`; ejecución: `composition` |

- **Sin módulo `kernel`** (ADR 0001): `domain` no depende de nada salvo JSpecify (solo
  anotaciones, en compilación). El código compartido de cada capa va en `com.ecommerce.<capa>.shared`.
- **`http` y el dominio** (ADR 0001, guía de revisión, no regla de compilación): `http` puede
  usar enums e identificadores del dominio; nunca agregados, servicios de dominio ni puertos de
  repositorio.
- Un protocolo futuro (SOAP, gRPC, un *worker*) sería otro módulo ejecutable con la misma
  forma, y reutilizaría `composition` sin duplicar el enlace.
- **Reglas entre features**, por convención y revisión:
  - una feature usa otra solo a través de sus puertos o handlers;
  - no hay ciclos entre features.
- **Sin ArchUnit:** la prueba no lo exige.

### 2. Cómo se limitan las dependencias transitivas

- **`composition` con `<scope>runtime</scope>` en `http`:** se empaqueta y se ejecuta, pero no
  está en el classpath de compilación.
- **Auto-configuración:** `composition` registra sus clases `@AutoConfiguration` en
  `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`. `http`
  nunca la menciona en su código.
- **Reglas de alcance (ADR 0001):** `compile` solo para lo que el código importa; `runtime` para
  lo que solo se usa al ejecutar; `http` nunca declara `persistence` ni `composition` como
  `compile`; `test` para las pruebas. Sin plugins de análisis de dependencias: el control es el
  error de compilación entre nuestros módulos.
- **Librerías de terceros (buena práctica):** `domain` solo JSpecify, `application` solo
  `spring-tx`; ningún starter en los módulos internos.
- **Package-private por defecto:** solo es `public` lo que otra feature u otro módulo usa.

### 3. Inyección de dependencias: puertos e implementaciones

- **Puertos (interfaces):**
  - los repositorios, los servicios de dominio y los puertos de lectura, en `domain`;
  - los técnicos (`PasswordHasher`, `TokenIssuer`), en `application`.
- **Implementaciones:**
  - de los servicios de dominio puros, en `domain`;
  - de los repositorios, en `persistence`;
  - de los adaptadores técnicos, en `security` (ADR 0002). `composition` expone también el
    `JwtDecoder`, así que `http` activa el resource server sin conocer `security` y la clave
    JWT vive en un único sitio.
- **Consumidores:** reciben sus dependencias por constructor, tipadas por el puerto.
  Importar una implementación no compila, porque no está en su classpath.
- **Enlace, solo en `composition`:** un `@AutoConfiguration` por feature, con `@Bean` que
  crean la implementación y declaran el **puerto** como tipo de retorno. Spring inyecta por
  tipo.
- **Sin estereotipos** (`@Service`, `@Component`, `@Repository`) en `domain`, `application` ni
  `persistence`. Solo se escanean las interfaces de Spring Data (`@EnableJpaRepositories`,
  `@EntityScan`) y los controladores de `http`.
- **Varias implementaciones de un puerto:** se elige en `composition` con
  `@ConditionalOnProperty` o `@Profile`.
- **Pruebas:** los handlers y servicios se prueban con implementaciones falsas de los puertos,
  sin contexto de Spring.

### 4. Capa de aplicación: comandos y consultas sin bus

- Comandos y consultas como `record`.
- Un handler por caso de uso, con un método `handle(...)`:
  - **sin interfaz**, y no `final` para que Spring pueda envolverlo;
  - creado con `@Bean` en `composition` y devuelve un resultado (`ProductResult`);
  - sin bus ni mediador. No es CQRS completo.
- Los controladores inyectan los handlers y solo mapean el request a un comando. El resultado
  es el cuerpo de la respuesta tal cual (ADR 0003): sin tipos `XxxResponse`, sin anotaciones
  de Jackson en `domain` ni `application`; `http` registra los serializadores de los objetos
  de valor (`ProductId` como texto). Los requests sí tienen DTO propios en `http`.
- **Quién hace la petición:** el controlador saca el id del usuario del JWT y lo pasa en el
  comando o la consulta (`UserId requestedBy`). `application` nunca lee el contexto de
  seguridad. Los roles los comprueba la cadena de filtros; la propiedad de un recurso, el
  handler (403).
- **Transacciones:** `@Transactional` en los comandos, `readOnly = true` en las consultas.
- **Validación:** la forma, con `@Valid` en `http`; los obligatorios, en los constructores
  compactos de los comandos; las invariantes, en el dominio.
- **Errores:**
  - los errores de dominio (400, 422) viven en `domain`; los de no encontrado, conflicto y
    autenticación (404, 409, 401, 403), en `application`;
  - un `@RestControllerAdvice` en `http` los traduce a `problem+json`. También traduce
    `OptimisticLockingFailureException` a 409: salta al hacer commit, en el proxy
    transaccional, después de que el handler haya devuelto, así que el handler no puede
    capturarla;
  - los 401 y 403 de la cadena de filtros no pasan por el advice: un
    `AuthenticationEntryPoint` y un `AccessDeniedHandler` escriben el mismo `problem+json`;
  - un error inesperado responde 500 con un mensaje genérico, y el detalle va solo al log.

### 5. Modelo de dominio separado del modelo de datos

- **Agregados:** constructor privado.
  - `create(...)` normaliza y valida.
  - `reconstitute(...)` rehidrata sin validar; solo lo usan los mapeadores.
- **Identificadores:** los genera el dominio en `create` (`ProductId.newId()`), UUID v4. En
  un proyecto real, v7 (ADR 0004).
- **Mapeadores:** escritos a mano, sin estado, uno por agregado en `persistence`
  (`toDomain` / `toEntity`), cada uno con su prueba de ida y vuelta.
- **Al actualizar:** se carga la entidad gestionada y se le copian los cambios. Así se
  conserva `@Version`, que detecta ediciones concurrentes (409).
- **Stock** (ADR 0004): tabla propia `inventory_item`, modificada solo con UPDATE condicional
  atómico (`stock = stock - :qty WHERE stock >= :qty`) a través de `StockRepository`. Sin
  filas afectadas → stock insuficiente (422). Los aumentos tienen la misma forma, con un
  límite de 1.000.000.000 unidades.
- Las entidades JPA nunca salen de `persistence`.

### 6. Reportes y búsqueda con puertos de lectura

- Puertos de lectura en `domain` (`SalesReportReader`, `ProductSearchReader`), porque
  `persistence` solo depende de `domain` (ADR 0005).
- Devuelven modelos de lectura (`record` sin comportamiento); los handlers los convierten en
  resultados.
- Paginación propia en `domain.shared`, sin Spring Data.
- `persistence` los implementa con consultas de proyección, que filtran, paginan y ordenan en
  la base de datos.

### 7. Datos ausentes, `Optional` y cero

- La ausencia es `null` en todas las capas.
- El texto en blanco se normaliza a `null`.
- Los números opcionales usan tipos envoltorio (`Integer`, `BigDecimal`…), no primitivos.
- Sin `DEFAULT ''` ni `DEFAULT 0` en las migraciones.
- El JSON incluye `null` explícito.
- El `0` solo aparece si lo produce una regla de negocio, por ejemplo stock agotado. Nunca es
  valor inicial ni de relleno.
- `Optional<T>` solo como retorno de búsquedas que pueden no encontrar nada. Las colecciones
  vacías son resultados reales.
- JSpecify (ADR 0006): `@NullMarked` por paquete y `@Nullable` en los opcionales. NullAway
  convierte en error de compilación un `null` sin comprobar.
- Las validaciones en ejecución se mantienen: `create(...)`, constructores compactos de los
  comandos y `@NotNull` en los DTO de request.

## Próximos pasos

### 1. Construir `backend/` en módulos (ADR 0001, 0002 y 0007)

Se hace en dos pasos con commits separados: si algo falla, se sabe si fue la estructura o el
análisis de nulabilidad.

#### 1a. Estructura

- **`backend/pom.xml` se crea como agregador y pom padre de los módulos:**
  - `packaging pom`, padre `spring-boot-starter-parent` 4.2.0 y Java 21;
  - `<modules>`: `domain`, `application`, `persistence`, `security`, `composition`, `http`;
  - `dependencyManagement` para los módulos de los que
    otros dependen (todos salvo `http`); JSpecify no se declara porque su versión (1.0.1) ya
    la fija el BOM de Spring Boot;
  - sin `<dependencies>` ni plugins de build: cada módulo declara lo suyo.
- **Módulos:** cada uno tiene su `pom.xml`, su paquete raíz `com.ecommerce.<capa>`, JSpecify
  como `provided` y un `package-info.java` con `@NullMarked`. Se aplican las reglas de
  alcance de §2.

  | Módulo | Nuestros módulos | Terceros |
  |---|---|---|
  | `domain` | — | JSpecify (`provided`) |
  | `application` | `domain` | `spring-tx` |
  | `persistence` | `domain` | `spring-boot-starter-data-jpa`, `spring-boot-starter-flyway`; `flyway-database-postgresql` y `postgresql` (`runtime`) |
  | `security` | `application` | `spring-security-crypto`, `spring-security-oauth2-jose` |
  | `composition` | `domain`, `application`, `persistence`, `security` | `spring-boot-autoconfigure` |
  | `http` | `application`, `domain`; `composition` (`runtime`) | starters `webmvc`, `security`, `security-oauth2-resource-server`, `validation`, `actuator`; en pruebas, sus `*-test`, `spring-boot-testcontainers`, `testcontainers-junit-jupiter` y `testcontainers-postgresql` |

  - El driver de PostgreSQL y Flyway van en `persistence`, que es quien conoce la base de
    datos. Como son `runtime`, llegan a `http` al ejecutar pero no al compilar.
- **`http`:**
  - `com.ecommerce.http.EcommerceApplication` con `@SpringBootApplication`, escrita
    desde cero;
  - `application.properties` (`spring.application.name=ecommerce`);
  - en pruebas: `EcommerceApplicationTests` (`contextLoads`), `TestEcommerceApplication` y
    `TestcontainersConfiguration`, que usa `postgres:18-alpine`;
  - es el único módulo con `spring-boot-maven-plugin`.
- **`composition`:**
  - `PersistenceConfiguration`, con `@EnableJpaRepositories` y `@EntityScan` sobre
    `com.ecommerce.persistence`, ordenada con `@AutoConfiguration(before = …)` antes de la
    auto-configuración de JPA de Boot (ADR 0002). Los nombres de las clases de
    auto-configuración de Boot 4 se comprueban en el jar al implementar;
  - el archivo `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`;
  - sin `@AutoConfiguration` vacíos por feature: se crean al construir cada feature.
- **`persistence`:** sin `src/main/resources/db/migration/` todavía; Flyway arranca sin
  migraciones (solo avisa), y la carpeta llega con la primera migración de una feature.
- **`domain`, `application` y `security`:** solo `package-info.java`.
- Se borra el `src/` del módulo único. `mvnw`, `.mvn/wrapper`, `.gitattributes` y
  `.gitignore` se quedan. Todavía sin código de negocio.

**Verificación:**

- `cd backend && ./mvnw -B verify`: compilan todos los módulos y `contextLoads` pasa con
  PostgreSQL en Testcontainers. Eso confirma que `composition` se carga desde el classpath de
  ejecución.
- `./mvnw -pl http -am dependency:tree -Dscope=compile`: en el árbol de `http` no aparecen
  `persistence`, `security` ni `composition`.
- Pruebas negativas, temporales y revertidas. En todas la compilación debe fallar; como los
  módulos están vacíos, cada prueba crea una clase `public` temporal en el módulo de destino:
  - en `http`, importar una clase de `com.ecommerce.persistence`, `com.ecommerce.security` o
    `com.ecommerce.composition`;
  - en `application`, importar una clase de `com.ecommerce.persistence`;
  - en `persistence`, importar una clase de `com.ecommerce.application`;
  - en `domain`, importar una clase de `com.ecommerce.application`.
- Commit: `refactor(backend): split into layered maven modules`.

#### 1b. Error Prone + NullAway (ADR 0006)

- En `pluginManagement` del agregador, `maven-compiler-plugin` con Error Prone 2.53.0 +
  NullAway 0.14.4 (versiones en las propiedades `error-prone.version` y `nullaway.version`):
  - `annotationProcessorPaths` con `error_prone_core` y `nullaway`;
  - `-XDcompilePolicy=simple` y `--should-stop=ifError=FLOW`;
  - `-XDaddTypeAnnotationsToSymbol=true`: solo con JDK 21 (21.0.8 o posterior, build OpenJDK);
    sin él, el modo JSpecify de NullAway no lee las anotaciones de tipo del bytecode. Se
    quita al pasar a un JDK 22 o posterior;
  - `-Xplugin:ErrorProne` con `-Xep:NullAway:ERROR` (NullAway es `WARNING` por defecto y no
    rompería el build), `-XepOpt:NullAway:OnlyNullMarked=true`,
    `-XepOpt:NullAway:JSpecifyMode=true` y
    `-XepOpt:NullAway:ExcludedClassAnnotations=jakarta.persistence.Entity`.
- `.mvn/jvm.config` con los ocho `--add-exports` y los dos `--add-opens` de `jdk.compiler`
  que Error Prone exige, porque javac se ejecuta dentro de la JVM de Maven.

**Verificación:** `./mvnw -B verify` sigue en verde. La prueba negativa es temporal y se
revierte: desreferenciar un parámetro `@Nullable` sin comprobarlo debe fallar al compilar.

### 2. Entorno y calidad

- ~~`compose.yaml` con PostgreSQL 18, credenciales en `.env` (no versionado) y
  `.env.example`.~~ Hecho, junto con los Dockerfiles del backend y del frontend (ADR 0008).
- ~~CI en GitHub Actions~~ Hecho: `.github/workflows/ci.yml` corre en los PR a `main` y en
  los push a `main`, con tres jobs en paralelo:
  - `backend`: `./mvnw -B -ntp verify` (Error Prone + NullAway y pruebas con Testcontainers);
  - `frontend`: `npm ci`, `prettier --check src`, pruebas y compilación;
  - `images`: construye las dos imágenes Docker sin publicarlas.

  En los PR, un job `changes` compara la rama con `main` y cada job corre solo si su parte
  cambió (`backend/`, `frontend/`; `.github/workflows/` activa todos). El filtro va en los
  `if:` de los jobs para que los checks obligatorios se den por superados al saltarse.

  Las actions van fijadas por SHA, con permisos de solo lectura. `.github/dependabot.yml`
  propone cada semana actualizaciones agrupadas de actions, Maven, npm, Docker y compose.
- ~~`README.md`~~ Hecho: stack, arquitectura, cómo arrancar, cómo desarrollar y probar, CI y
  enlaces a la documentación.
- ~~`docs/requirements.md`~~ Hecho: alcance, supuestos de las reglas de descuento e
  integridad de los datos.

### 3. Features, en este orden

1. ~~`identity`~~ Hecho: registro, login con JWT (HS256, una hora), gestión de usuarios
   (listar, ver, crear con rol, activar o desactivar) y roles `ADMIN` / `CUSTOMER`, sin cambio
   de rol (`docs/requirements.md`). Primer `ADMIN` por propiedades al arrancar.
   `app.cors.allowed-origins` vacía por defecto (ADR 0008). `/actuator/health` es público y
   compose lo usa como *healthcheck* del backend. Migración `V1__identity.sql` con
   `app_user` y `audit_entry`; el puerto `AuditLog` ya se usa (ADR 0009).
2. ~~`catalog`~~ Hecho: CRUD de productos con baja lógica y búsqueda por texto, categoría,
   rango de precio y estado, con orden y paginación, mediante el puerto de lectura
   `ProductSearchReader` (ADR 0005). Lectura pública de los productos activos; cambios solo
   `ADMIN` (`docs/requirements.md`). Migración `V2__catalog.sql`. `Money` vive en
   `domain.shared` para que lo use `ordering`.
3. ~~`inventory`~~ Hecho: stock en la tabla `inventory_item` con UPDATE condicional atómico,
   stock inicial obligatorio al crear un producto, ajustes manuales y consulta paginada solo
   para `ADMIN` (`docs/requirements.md`). `Quantity` (≥ 1) y `StockLevel` (0 a mil millones),
   según el ADR 0004. Migración `V3__inventory.sql`. Prueba de concurrencia con
   Testcontainers: N compras simultáneas contra stock 1 → 1 éxito, N−1 rechazos, stock final 0.
4. ~~`ordering`~~ Hecho: órdenes manuales y aleatorias (el sistema elige productos y
   cantidades), solo para `CUSTOMER`; consulta de las propias, o de todas para `ADMIN`. Las
   líneas copian el precio del catálogo (y, desde `V5`, el SKU y el nombre) y se descuentan en una transacción, ordenadas por
   `product_id` (ADR 0004). `DiscountPolicy` en el dominio, configurada con
   `app.ordering.discounts.*` (`docs/requirements.md`). Órdenes inmutables, sin cancelación.
   Migración `V4__ordering.sql` (`customer_order`, `order_line`, `order_discount`). Prueba de
   concurrencia de la API: N órdenes simultáneas por la última unidad → 1 éxito.
5. ~~`reporting`~~ Hecho: productos activos con su stock (paginado), top 5 más vendidos y top 5
   de clientes frecuentes, solo `ADMIN`, con el puerto de lectura `SalesReportReader` y
   consultas JPQL que agrupan y ordenan en la base de datos (ADR 0005). Sin migración: usa los
   índices de `V4`. Criterios de orden y desempate en `docs/requirements.md`.
6. ~~`audit`~~ Hecho (ADR 0009): puerto `AuditLog` en `domain`, tabla `audit_entry` de solo
   inserciones y consulta paginada para `ADMIN`, filtrable por actor, acción y rango de fechas,
   mediante el puerto de lectura `AuditTrailReader`. Cada handler de comando registra su acción en
   la misma transacción desde la feature en que se crea; esta feature añade la consulta. El
   puerto y la tabla se crean con `identity`, la primera feature que audita (registro y
   login).

Cada feature lleva pruebas unitarias de dominio y de handlers con puertos falsos, y pruebas de
los mapeadores.

### 4. Frontend Angular

Login, gestión de usuarios, CRUD (crear, leer, actualizar y borrar) de productos, inventario
y órdenes, búsqueda y reportes. La arquitectura está en el
[ADR 0010](adr/0010-arquitectura-del-cliente-angular.md): carpetas `core`, `shared` y
`features` con *lazy loading* (cada feature se descarga al entrar en ella), componentes
standalone con signals (valores reactivos de Angular), JWT en `sessionStorage` con una cabecera
CSP (le dice al navegador qué scripts puede ejecutar) en nginx, y Angular Material (librería
oficial de componentes visuales).

#### Orden

1. ~~`core`~~ Hecho: entorno y `API_BASE_URL`, `AuthSession`, interceptores, guards, layout con
   navegación según el rol, el tipo `ProblemDetail`, y la cabecera CSP en nginx con
   `inlineCritical` desactivado en `angular.json`.
2. ~~`features/auth`~~ Hecho: login y registro, contra la API de `identity`.
3. ~~`features/users`~~ Hecho: listar con paginación, ver, crear con rol y activar o
   desactivar.
4. ~~`features/catalog`~~ Hecho: búsqueda pública con filtros en la URL, detalle, y alta,
   edición y activación o desactivación para `ADMIN`.
5. ~~`features/inventory`~~ Hecho: stock paginado de todos los productos y ajustes (sumar o
   restar) en un diálogo.
6. ~~`features/orders`~~ Hecho: compra manual (búsqueda de productos y cantidades) y
   aleatoria para `CUSTOMER`, listado y detalle con descuentos. La API se amplió: cada línea
   copia el SKU y el nombre del producto (`V5__order_line_product.sql`) y la orden trae los
   datos del cliente.
7. ~~`features/reports`~~ Hecho: los tres reportes como pestañas con ruta propia, para
   `ADMIN`.
8. ~~`features/audit`~~ Hecho: la auditoría paginada para `ADMIN`, con filtros de acción,
   días y actor en la URL.
9. ~~ESLint~~ Hecho: `angular-eslint` con las reglas recomendadas que usan los tipos de
   TypeScript, más `OnPush`, signals, el control de flujo nuevo y `===`; corre en el CI.

### 5. Entrega

Enlace al repositorio con la base de datos (migraciones de Flyway y datos de ejemplo), más un
video del sistema funcionando.

- ~~Datos de ejemplo~~ Hecho: `db/sample/R__sample_data.sql`, opcional mediante
  `FLYWAY_LOCATIONS` (activado en `.env.example`); clientes, productos, órdenes con los tres
  descuentos y su auditoría (README, «Datos de ejemplo»).
- Video del sistema funcionando.

## Decisiones pendientes

- ~~**Reglas de descuento**~~: se suman, 10 % + 50 % + 5 %, con los valores por defecto de N,
  D y el rango de fechas en `docs/requirements.md`.
- ~~**Auditoría**~~: tabla propia a través de un puerto (ADR 0009).
- ~~**Restricciones en la base de datos**~~: `CHECK` para las invariantes simples, además
  del dominio; cada migración las declara con su tabla (`docs/requirements.md`).
- **Plazo y formato de entrega:** preguntárselo al contacto de la empresa.
- **Repositorio:** si puede ser público o debe ser privado con acceso para la empresa.
