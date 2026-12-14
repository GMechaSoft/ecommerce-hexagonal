# Plan de implementación: backend de la prueba PRT-232 (e-commerce)

Última actualización: 2026-12-12.

## Contexto

Thomas Greg & Sons envió tres pruebas para el cargo de arquitecto de software. PRT-232 pide un
e-commerce con backend Spring Boot, frontend en TypeScript y PostgreSQL. Los enunciados en PDF
están fuera del repositorio, en `../documentacion/`, porque son confidenciales.

Estado:

- **Hecho:**
  - la arquitectura está acordada y documentada en los ADR 0001–0009 (`docs/adr/`). Los ADR
    mandan: si este plan y un ADR difieren, vale el ADR;
  - paso 1a: los seis módulos Maven compilan y `contextLoads` pasa, sin código de negocio;
  - paso 1b: Error Prone + NullAway; un `null` sin comprobar en un paquete `@NullMarked` no
    compila;
  - paso 2, contenedores (ADR 0008): Dockerfiles del backend y del frontend, y `compose.yaml`
    con nginx como proxy de `/api`;
  - paso 2, CI: GitHub Actions y Dependabot;
  - decisiones de negocio: descuentos sumados, auditoría con tabla propia (ADR 0009) y
    `CHECK` en la base de datos (`docs/requirements.md`);
  - paso 2 completo, con el `README.md`.
- **Pendiente:**
  - paso 3: las features, empezando por `identity`;
  - `frontend/` es el esqueleto de Angular 22, más el proxy de `/api` para `ng serve`.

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
  filas afectadas → stock insuficiente (422).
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
3. `inventory`: stock en tabla propia con UPDATE condicional atómico; líneas de la orden
   ordenadas por `product_id`; prueba de concurrencia con Testcontainers (N pedidos contra
   stock 1 → 1 éxito, N−1 errores 422, stock final 0).
4. `ordering`: órdenes y política de descuentos.
5. `reporting`: productos activos, top 5 más vendidos y top 5 de clientes frecuentes (ADR 0005).
6. `audit` (ADR 0009): puerto `AuditLog` en `domain`, tabla `audit_entry` de solo
   inserciones y consulta paginada para `ADMIN`. Cada handler de comando registra su acción en
   la misma transacción desde la feature en que se crea; esta feature añade la consulta. El
   puerto y la tabla se crean con `identity`, la primera feature que audita (registro y
   login).

Cada feature lleva pruebas unitarias de dominio y de handlers con puertos falsos, y pruebas de
los mapeadores.

### 4. Frontend Angular

Login, gestión de usuarios, CRUD (crear, leer, actualizar y borrar) de productos, inventario
y órdenes, búsqueda y reportes. La URL base de la API (la dirección a la que el cliente envía
las peticiones REST) sale de la configuración por entorno: `/api`, que el proxy (servidor
intermedio que reenvía las peticiones al backend) dirige al backend (ADR 0008).

#### Estructura

Carpetas por feature, igual que los paquetes del backend:

```
src/app/
  core/          # singletons: auth (session, guards, interceptors), API config, layout
  shared/        # reusable UI pieces and types without a feature of their own
  features/
    auth/        # login, register
    users/       # user management (ADMIN)
    catalog/     # product CRUD and search
    inventory/
    orders/
    reports/
  app.routes.ts  # one lazy-loaded route per feature
```

- `core` contiene los servicios que existen una sola vez en toda la aplicación (singletons).
  No depende de `features`, y una feature no importa nada de otra: lo que dos features
  compartan pasa a `shared`.
- Cada feature expone un `xxx.routes.ts` que `app.routes.ts` carga con `loadChildren`
  (*lazy loading*: el código de la feature se descarga solo cuando el usuario entra en una de
  sus rutas, así la carga inicial es más pequeña).
- Dentro de una feature: páginas (componentes asociados a una ruta), componentes de
  presentación (solo muestran datos y emiten eventos), un servicio de API y los modelos.

#### Componentes y estado

- **Componentes standalone** (cada componente declara él mismo lo que usa, sin agruparse en
  un `NgModule`, el contenedor que Angular exigía antes). Llevan
  `ChangeDetectionStrategy.OnPush` (Angular solo vuelve a pintar el componente cuando cambian
  sus entradas o los signals que lee, no en cada evento de la página).
- **Sin Zone.js** (librería que intercepta todos los eventos asíncronos del navegador para
  avisar a Angular de que debe revisar la pantalla). Angular 22 trabaja sin ella por defecto:
  la actualización la disparan los signals.
- **Estado con signals** (valores reactivos de Angular: quien lee un signal se actualiza solo
  cuando el valor cambia). Cada feature guarda su estado en un servicio con `signal` (valor
  modificable) y `computed` (valor derivado de otros signals).
- **Sin NgRx** (librería de gestión de estado global basada en acciones y *reducers*, al
  estilo Redux). Aquí el único estado compartido es la sesión, así que añadiría código y
  conceptos sin aportar nada.
- Las páginas obtienen los datos del servicio y los pasan a los componentes de presentación
  con `input()` (propiedad que recibe un valor del componente padre); estos avisan de las
  acciones del usuario con `output()` (evento que escucha el padre) y no llaman a la API.
- **Formularios reactivos tipados** (el formulario se define en TypeScript, con el tipo de
  cada campo comprobado al compilar, en lugar de declararse en el HTML). Repiten las
  validaciones de los DTO (objetos que transportan los datos de una petición) de request del
  backend, como campos obligatorios o longitudes máximas, para avisar antes de enviar. Quien
  manda sigue siendo el backend.

#### Acceso a la API

- `provideHttpClient(withInterceptors([...]))` registra el cliente HTTP de Angular con
  interceptores funcionales (funciones que se ejecutan en cada petición y respuesta, antes de
  que lleguen al código que la hizo):
  - `authInterceptor`: añade la cabecera `Authorization: Bearer <token>` (la forma estándar
    de enviar el token de sesión al servidor) a las peticiones a la API;
  - `errorInterceptor`: ante un 401 (código HTTP de «no autenticado», por ejemplo con el
    token vencido) cierra la sesión y lleva al login.
- La URL base es un `InjectionToken` (clave con la que el inyector de dependencias de
  Angular entrega un valor que no es una clase, aquí un texto) llamado `API_BASE_URL`, que se
  rellena desde `environment.ts` (archivo de configuración que se sustituye según el entorno
  al compilar). Vale `/api` en todos los entornos actuales: lo reenvía el proxy de `ng serve`
  en desarrollo y nginx (servidor web que sirve el frontend y reenvía `/api` al backend) en
  los contenedores. Para servir frontend y backend desde dominios distintos basta con cambiar
  el entorno (ADR 0008).
- Un servicio de API por feature, que devuelve `Observable` (flujo de valores de RxJS, la
  librería de programación reactiva que usa el cliente HTTP de Angular) con los tipos del
  backend.
- **Modelos:** interfaces de TypeScript que reflejan los resultados de los handlers
  (`UserResult`, `LoginResult`…). Los identificadores son `string` con un UUID (identificador
  único de 128 bits que genera el dominio) y las fechas, cadenas ISO-8601 (formato estándar
  de fecha y hora, como `2026-12-13T10:00:00Z`).
- Siguiendo el ADR 0006, un dato ausente es `field: T | null` (el campo siempre existe y vale
  `null` si no hay dato), no un campo opcional `field?: T` (que podría no venir). El modo
  `strict` de TypeScript (conjunto de comprobaciones que, entre otras cosas, impide usar
  `null` donde no se declaró) lo hace cumplir; está activo por defecto desde TypeScript 6.
- **Errores:** el backend responde `application/problem+json` (formato estándar de error
  HTTP, RFC 9457, con título, estado, detalle y campos propios; ADR 0003). Un tipo
  `ProblemDetail` en `core` y una función que lo extrae del `HttpErrorResponse` (el error que
  entrega el cliente HTTP de Angular). Los formularios muestran los errores de cada campo
  junto a él y el resto se muestran como un aviso.

#### Autenticación y roles

- El login devuelve `accessToken` (el JWT, *JSON Web Token*: credencial firmada por el
  backend que contiene el id y el rol del usuario y que el backend verifica sin consultar la
  base de datos), `expiresAt` (cuándo vence) y el usuario. Un `AuthSession` en `core` los
  guarda en signals (`currentUser`, `isAuthenticated`, `role`).
- **El token se guarda en `sessionStorage`** (almacenamiento del navegador ligado a la
  pestaña): resiste una recarga de la página y se borra al cerrar la pestaña. No hay
  *refresh token* (segundo token, de vida larga, que sirve para pedir un JWT nuevo sin volver
  a escribir la contraseña): el JWT dura una hora y, al vencer `expiresAt`, la sesión se
  cierra y se vuelve al login.
- **Riesgo asumido:** cualquier script que corra en la página puede leer `sessionStorage`,
  así que un ataque XSS (*cross-site scripting*: inyectar JavaScript malicioso en la página,
  por ejemplo a través de un texto que escribió otro usuario) podría robar el token. Se
  mitiga de dos formas:
  - el saneado de plantillas de Angular, que escapa todo valor que se pinta; por eso no se
    usa `bypassSecurityTrust*` (desactiva ese saneado) ni `innerHTML` con datos del usuario;
  - una cabecera CSP (*Content-Security-Policy*: cabecera HTTP que le dice al navegador de
    qué orígenes puede cargar y ejecutar scripts, y bloquea el resto), que se añade a la
    configuración de nginx (ver «Cabecera CSP» más abajo).
- **Evolución, fuera del alcance de la prueba:** para más seguridad, el token pasaría a una
  cookie `HttpOnly`, con la protección contra CSRF que eso exige (ver la alternativa
  descartada).
- **Alternativa descartada:** guardar el token en una cookie `HttpOnly` (cookie que el
  navegador envía sola en cada petición y que JavaScript no puede leer). Obligaría a cambiar
  el backend y a protegerlo contra CSRF (*cross-site request forgery*: otra web hace que el
  navegador del usuario envíe una petición al backend, y la cookie viaja con ella sin que el
  usuario lo sepa). No compensa para el alcance de la prueba.
- **Guards funcionales** (`CanMatchFn`: funciones que el router de Angular ejecuta antes de
  activar una ruta para decidir si el usuario puede entrar). `authGuard` exige sesión y
  `roleGuard('ADMIN')` restringe usuarios, catálogo, inventario y reportes. Ocultar menús y
  rutas es comodidad para el usuario, no seguridad: el backend vuelve a comprobar el rol en
  cada petición.

#### Cabecera CSP

Una sola línea `add_header Content-Security-Policy ...` en el bloque `server` de
`frontend/nginx/default.conf.template`, que se aplica a todas las respuestas:

```
default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline';
img-src 'self' data:; font-src 'self'; connect-src 'self'; object-src 'none';
base-uri 'self'; form-action 'self'; frame-ancestors 'none'
```

- `script-src 'self'` es la parte que protege el token: el navegador solo ejecuta scripts
  servidos por la propia aplicación y bloquea los inyectados en la página.
- `style-src` permite `'unsafe-inline'` (estilos escritos dentro del HTML) porque Angular
  inserta los estilos de cada componente como etiquetas `<style>` al ejecutarse. Un estilo
  inyectado no puede leer `sessionStorage`, así que el riesgo que se acepta es pequeño.
- `connect-src 'self'` limita las peticiones de JavaScript al mismo origen, que es donde vive
  `/api` (ADR 0008).
- Las fuentes y los iconos se sirven desde la propia aplicación, no desde un CDN (red de
  servidores externa, como Google Fonts), porque `font-src 'self'` los bloquearía.
- En `angular.json` se desactiva `inlineCritical` (optimización del build que incrusta el CSS
  inicial en el HTML y carga el resto con un `onload="..."`, un manejador de eventos escrito
  en el HTML). `script-src 'self'` bloquea ese manejador y la página se quedaría sin estilos.
- `ng serve` no pasa por nginx, así que la cabecera se comprueba con la aplicación en
  contenedores: la consola del navegador muestra cada recurso que la CSP bloquea.

#### Interfaz

- **Angular Material** (librería oficial de componentes visuales de Angular, basada en el
  sistema de diseño Material de Google) para formularios, tablas, paginación y diálogos. El
  CRUD, la búsqueda y los reportes son sobre todo tablas y formularios, y Material los da
  accesibles (usables con teclado y lectores de pantalla) y probados. Se importan solo los
  componentes usados, para no pasar de los presupuestos de tamaño (límites de peso del
  código compilado que hacen fallar el build) de `angular.json`.
- Se prefirió a ng-bootstrap (componentes de Bootstrap, el framework de estilos CSS,
  adaptados a Angular) porque es más fácil de integrar:
  - Material sale a la vez que Angular y con la misma versión (22.3); `ng add
    @angular/material` lo instala y configura el tema;
  - ng-bootstrap pide además Bootstrap, Popper (librería que posiciona menús y tooltips) y
    `@angular/localize` (el paquete de traducciones de Angular), aunque no se traduzca nada;
  - Material trae tabla con ordenación y paginación (`mat-table`, `MatSort`,
    `MatPaginator`); ng-bootstrap solo trae el paginador y la tabla se escribe a mano.
- Los textos de la interfaz van en español y escritos en las plantillas, sin i18n
  (internacionalización: el mecanismo para traducir la aplicación a varios idiomas). La
  aplicación tiene un solo idioma.

#### Pruebas

Vitest (ejecutor de pruebas unitarias para JavaScript y TypeScript), como ya está
configurado. Se prueban:

- los servicios de API, con `HttpTestingController` (simula el backend: comprueba qué
  petición se hizo y le devuelve una respuesta preparada, sin red);
- los interceptores, los guards y `AuthSession`;
- las páginas con lógica propia (formularios y validaciones).

Los componentes de presentación simples no llevan prueba.

#### Orden

1. `core`: entorno y `API_BASE_URL`, `AuthSession`, interceptores, guards, layout con
   navegación según el rol, el tipo `ProblemDetail`, y la cabecera CSP en nginx con
   `inlineCritical` desactivado en `angular.json`.
2. `features/auth`: login y registro, contra la API de `identity` que ya existe.
3. `features/users`: listar, ver, crear con rol y activar o desactivar.
4. El resto de features, cada una cuando su API exista en el backend.

### 5. Entrega

Enlace al repositorio con la base de datos (migraciones de Flyway y datos de ejemplo), más un
video del sistema funcionando.

## Decisiones pendientes

- **Reglas de descuento:** se suman, 10 % + 50 % + 5 % (`docs/requirements.md`). Faltan los
  valores por defecto de N, D y el rango de fechas, al implementar `ordering`.
- ~~**Auditoría**~~: tabla propia a través de un puerto (ADR 0009).
- ~~**Restricciones en la base de datos**~~: `CHECK` para las invariantes simples, además
  del dominio; cada migración las declara con su tabla (`docs/requirements.md`).
- **Plazo y formato de entrega:** preguntárselo al contacto de la empresa.
- **Repositorio:** si puede ser público o debe ser privado con acceso para la empresa.
