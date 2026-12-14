# 0010. Arquitectura del cliente Angular

- Estado: Aceptado
- Fecha: 2026-12-13

## Contexto

El cliente Angular cubre login, gestión de usuarios, CRUD (crear, leer, actualizar y borrar)
de productos, inventario y órdenes, búsqueda y reportes. Parte del esqueleto de Angular 22,
TypeScript 6 y Vitest, y ya hay decisiones que lo condicionan:

- La API vive bajo `/api` y el cliente la llama con rutas relativas; nginx (servidor web que
  sirve el frontend y reenvía `/api` al backend) o `ng serve` en desarrollo la reenvían, así
  que no hay CORS (mecanismo del navegador para permitir peticiones entre dominios distintos)
  ([0008](0008-contenedores-y-acceso-del-frontend-a-la-api.md)).
- El backend autentica con un JWT (*JSON Web Token*: credencial firmada por el backend que
  identifica al usuario) que dura una hora, sin *refresh token*, y distingue los roles
  `ADMIN` y `CUSTOMER`.
- Los errores llegan como `application/problem+json`
  ([0003](0003-comandos-y-consultas-sin-bus.md)) y un dato ausente es `null`
  ([0006](0006-ausencia-null-optional-y-cero.md)).
- Es una prueba técnica: se busca una estructura clara y defendible, sin la infraestructura
  de una aplicación grande.

## Decisión

### Estructura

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

### Componentes y estado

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

### Acceso a la API

- `provideHttpClient(withInterceptors([...]))` registra el cliente HTTP de Angular con
  interceptores funcionales (funciones que se ejecutan en cada petición y respuesta, antes de
  que lleguen al código que la hizo):
  - `authInterceptor`: añade la cabecera `Authorization: Bearer <token>` (la forma estándar
    de enviar el token de sesión al servidor) a las peticiones a la API;
  - `sessionExpiredInterceptor`: ante un 401 (código HTTP de «no autenticado», por ejemplo
    con el token vencido) en una petición que llevaba el token, cierra la sesión y lleva al
    login. Un 401 sin token, como el de un login con credenciales incorrectas, llega intacto
    a la página que hizo la petición, que muestra el error.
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

### Autenticación y roles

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
    configuración de nginx (ver «Cabecera CSP»).
- **Evolución, fuera del alcance de la prueba:** para más seguridad, el token pasaría a una
  cookie `HttpOnly`, con la protección contra CSRF que eso exige (ver «Alternativas
  consideradas»).
- **Guards funcionales** (`CanMatchFn`: funciones que el router de Angular ejecuta antes de
  activar una ruta para decidir si el usuario puede entrar). `authGuard` exige sesión y
  `roleGuard('ADMIN')` restringe usuarios, inventario, reportes y la gestión del catálogo
  (crear, editar, dar de baja y reactivar). Buscar y ver productos activos es público, como
  en el backend (`docs/requirements.md`, «Catálogo»). Ocultar menús y
  rutas es comodidad para el usuario, no seguridad: el backend vuelve a comprobar el rol en
  cada petición.

### Cabecera CSP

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

### Interfaz

- **Angular Material** (librería oficial de componentes visuales de Angular, basada en el
  sistema de diseño Material de Google) para formularios, tablas, paginación y diálogos. El
  CRUD, la búsqueda y los reportes son sobre todo tablas y formularios, y Material los da
  accesibles (usables con teclado y lectores de pantalla) y probados. Se importan solo los
  componentes usados, para no pasar de los presupuestos de tamaño (límites de peso del
  código compilado que hacen fallar el build) de `angular.json`.
- Los textos de la interfaz van en español y escritos en las plantillas, sin i18n
  (internacionalización: el mecanismo para traducir la aplicación a varios idiomas). La
  aplicación tiene un solo idioma.

### Pruebas

Vitest (ejecutor de pruebas unitarias para JavaScript y TypeScript), como ya está
configurado. Se prueban:

- los servicios de API, con `HttpTestingController` (simula el backend: comprueba qué
  petición se hizo y le devuelve una respuesta preparada, sin red);
- los interceptores, los guards y `AuthSession`;
- las páginas con lógica propia (formularios y validaciones).

Los componentes de presentación simples no llevan prueba.

## Alternativas consideradas

- **NgRx** (librería de estado global basada en acciones y *reducers*, al estilo Redux): el
  único estado compartido es la sesión; añadiría código y conceptos sin aportar nada.
- **`NgModule` y Zone.js:** el modelo anterior de Angular. Angular 22 usa componentes
  standalone y detección de cambios sin Zone.js por defecto; volver atrás solo añadiría
  configuración.
- **Token en una cookie `HttpOnly`** (cookie que el navegador envía sola en cada petición y
  que JavaScript no puede leer). Obligaría a cambiar
  el backend y a protegerlo contra CSRF (*cross-site request forgery*: otra web hace que el
  navegador del usuario envíe una petición al backend, y la cookie viaja con ella sin que el
  usuario lo sepa). No compensa para el alcance de la prueba.
- **ng-bootstrap** (componentes de Bootstrap, el framework de estilos CSS, adaptados a
  Angular). Se prefirió Angular Material porque es más fácil de integrar:
  - Material sale a la vez que Angular y con la misma versión (22.3); `ng add
    @angular/material` lo instala y configura el tema;
  - ng-bootstrap pide además Bootstrap, Popper (librería que posiciona menús y tooltips) y
    `@angular/localize` (el paquete de traducciones de Angular), aunque no se traduzca nada;
  - Material trae tabla con ordenación y paginación (`mat-table`, `MatSort`,
    `MatPaginator`); ng-bootstrap solo trae el paginador y la tabla se escribe a mano.
- **HTML y estilos propios, sin librería de componentes:** sin dependencias, pero cada tabla,
  formulario y diálogo se construiría a mano.

## Consecuencias

- Cada feature es independiente y se descarga aparte; añadir una no toca las demás.
- El estado se entiende leyendo un servicio por feature, sin librería de estado.
- El token en `sessionStorage` queda expuesto a un ataque XSS; la CSP y el saneado de Angular
  lo reducen, y la cookie `HttpOnly` queda como evolución documentada.
- Desactivar a un usuario no corta un JWT ya emitido: el login lo rechaza, pero el backend
  valida cada petición solo por la firma y la caducidad del token, así que el usuario
  conserva el acceso hasta que este caduque (como mucho una hora). Es el precio de un token
  sin estado (el servidor no guarda sesiones). Si hiciera falta cortar el acceso al momento:
  comprobar `enabled` en cada petición (una consulta más por petición), una lista de tokens
  revocados, o tokens de pocos minutos con *refresh token*.
- La CSP solo se aplica a través de nginx: los problemas que cause aparecen con la aplicación
  en contenedores, no con `ng serve`.
- Angular Material fija el aspecto visual y añade peso al build, controlado por los
  presupuestos de `angular.json`.
