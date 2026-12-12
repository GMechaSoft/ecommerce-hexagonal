# 0003. Comandos y consultas sin bus

- Estado: Aceptado
- Fecha: 2026-12-12

## Contexto

La capa HTTP no debe orquestar repositorios, puertos ni servicios de dominio. Ese trabajo
pertenece a la capa de aplicación.

El enunciado no exige CQRS completo (modelos o almacenes de lectura y escritura separados, un
bus de comandos). Nada del alcance necesita escalar lecturas y escrituras por separado, y una
sola base PostgreSQL sirve a ambas. Una librería mediadora (se evaluó PipelinR) añadiría una
dependencia 0.x mantenida por una sola persona, sin resolver ningún problema de este alcance.

## Decisión

La capa de aplicación separa comandos de consultas (separación comando-consulta) y tiene un
handler por caso de uso. No hay bus ni mediador.

### Comandos, consultas y handlers

- **Comandos y consultas** son `record` inmutables: `CreateProductCommand`,
  `SearchProductsQuery`.
- **Handlers** son clases con el nombre del caso de uso y un único método público
  `handle(...)`: `CreateProductHandler`, `PlaceOrderHandler`, `SearchProductsHandler`.
  - Un handler de comando cambia estado y devuelve lo mínimo que necesita quien lo llama, por
    ejemplo el recurso creado como resultado.
  - Un handler de consulta nunca cambia estado.
- **Los handlers devuelven resultados** (`record`: `ProductResult`, `UserResult`,
  `Page<ProductResult>`), nunca agregados ni entidades JPA.
- **Los handlers no tienen interfaz.** Hay una sola implementación, y las pruebas construyen el
  handler con puertos falsos. Las clases no son `final`, para que Spring pueda envolverlas en
  un proxy.
- **Los handlers se crean** como `@Bean` en `composition`, con sus puertos inyectados por el
  constructor ([0007](0007-inyeccion-de-dependencias-por-puertos.md)).
- **Los controladores** inyectan directamente los handlers que necesitan, mapean el DTO de
  request a un comando o consulta, llaman a `handle` y devuelven el resultado tal cual, dentro
  de un `ResponseEntity` cuando hace falta fijar el estado o cabeceras (`201` con `Location`).
  No contienen lógica de negocio.

```text
Controller ── request DTO → Command/Query ──▶ Handler ──▶ domain + puertos
     ◀── ResponseEntity(resultado) ◀── resultado ◀──┘
```

### Los resultados son el contrato de salida

No hay tipos `XxxResponse` en `http`: el resultado del handler es el cuerpo JSON. `http` solo
lo "decora" con el código de estado y las cabeceras. Otro protocolo reutilizaría los mismos
resultados sin tipos ni mapeadores propios.

- **Sin anotaciones de serialización en `application` ni en `domain`** (`@JsonProperty`,
  `@JsonValue`): `application` no depende de la librería JSON. Cómo se serializa lo decide
  cada protocolo.
- **Objetos de valor del dominio:** `ProductId` o `Money` saldrían como `{"value": "…"}`. `http`
  registra serializadores y deserializadores en un módulo de Jackson propio
  (`com.ecommerce.http.shared`) para que salgan como texto o número.
- **Los resultados se diseñan como contrato público:** solo contienen lo que el cliente puede
  ver (un `UserResult` nunca lleva el hash de la contraseña). Cambiar un campo de un resultado
  cambia la API.
- **Las peticiones sí tienen DTO propios en `http`.** El cuerpo de una petición nunca se
  deserializa directamente en un comando:
  - el comando lleva `requestedBy`, que sale del JWT; si se aceptara del cliente, cualquiera
    podría hacerse pasar por otro usuario (*mass assignment*);
  - la validación de forma (`@Valid`, Bean Validation) es del protocolo.
- **Excepción:** si un endpoint necesita una forma distinta del resultado (por ejemplo, la
  respuesta del login con el token), `http` define un response propio solo para ese caso.

### Quién hace la petición

- El controlador obtiene el id del usuario autenticado del JWT y lo pasa en el comando o la
  consulta (`UserId requestedBy`).
- `application` nunca lee `SecurityContextHolder` y no depende de Spring Security. Quién pide
  algo es una entrada más del caso de uso, visible en su firma y fácil de fijar en una prueba.
- Los **roles** (por ejemplo, solo un administrador gestiona usuarios) los comprueba la cadena
  de filtros de `http`.
- La **propiedad de un recurso** (un cliente solo ve sus órdenes) la comprueba el handler, que
  lanza el error de autorización.

### Transacciones

- `@Transactional` en los handlers de comando y `@Transactional(readOnly = true)` en los de
  consulta. Es la única dependencia de Spring de la capa de aplicación (`spring-tx`).

### Validación

1. **Forma del request**, en el borde HTTP: `@Valid` y Bean Validation en los DTO de request.
2. **Obligatorios**, en los constructores compactos de comandos y consultas
   ([0006](0006-ausencia-null-optional-y-cero.md)).
3. **Invariantes de negocio**, en el dominio.

### Errores

- Los errores son **excepciones**, y sus tipos viven en la capa que los lanza
  ([0001](0001-modulos-por-capa-y-paquetes-por-feature.md)):
  - `domain` (`com.ecommerce.domain.shared`): valor inválido (400) y violación de regla de
    negocio (422);
  - `application` (`com.ecommerce.application.shared`): no encontrado (404), conflicto (409),
    autenticación (401) y autorización (403). Un recurso inexistente lo lanza el handler como
    error de no encontrado.
- Un `@RestControllerAdvice` global en `http` los traduce a `application/problem+json`.
- **Conflicto de concurrencia:** el advice también traduce `OptimisticLockingFailureException`
  (de Spring, `org.springframework.dao`) a 409. Corresponde a dos ediciones simultáneas de la
  misma entidad (`@Version`); comprar sin stock suficiente es un 422
  ([0004](0004-separacion-modelo-dominio-y-persistencia.md)). Es la única excepción de framework que se
  traduce allí. Salta al hacer commit, en el proxy transaccional, después de que `handle(...)`
  haya devuelto, así que ni el handler ni el adaptador pueden capturarla sin forzar `flush()`.
- **Errores de la cadena de filtros:** los 401 y 403 de Spring Security se producen antes de
  llegar al controlador, y el advice no los ve. `http` registra un `AuthenticationEntryPoint` y
  un `AccessDeniedHandler` que escriben el mismo `problem+json`.
- Los errores inesperados devuelven 500 con un mensaje genérico; el detalle va solo al log.

## Alternativas consideradas

- **CQRS completo con modelos separados:** ningún requisito lo justifica.
- **PipelinR u otro mediador:** un único `send(...)` y middlewares, a costa de una dependencia
  inmadura más.
- **Un bus propio:** código que mantener sin beneficio frente a la inyección directa.
- **Un servicio de aplicación por feature** (`ProductService`): crece con cada caso de uso e
  invita a los controladores a orquestar varias llamadas.
- **`Result<T>` en lugar de excepciones:** el fallo queda explícito en la firma, pero Java no
  tiene sintaxis que lo haga cómodo, `@Transactional` hace rollback por excepción, y Spring ya
  traduce excepciones a respuestas.
- **Leer el usuario de `SecurityContextHolder` en los handlers:** acopla `application` a Spring
  Security y oculta una entrada del caso de uso.
- **Un response propio por endpoint en `http`:** aísla la API de la capa de aplicación, pero
  casi siempre sería una copia 1:1 del resultado, con su mapeador y su prueba.
- **Capturar el conflicto de concurrencia en el handler o el adaptador:** obliga a forzar
  `flush()` en cada escritura para que la excepción salte dentro de `handle(...)`.

## Consecuencias

- Cada caso de uso es una clase pequeña, fácil de encontrar, probar y explicar.
- El compilador comprueba que un controlador llama a un handler existente con el comando
  correcto.
- El comportamiento transversal (transacciones, validación) se apoya en Spring y en el dominio
  en lugar de en middlewares.
- Todos los comandos llevan `requestedBy`, porque la auditoría registra quién cambió cada cosa;
  las consultas solo cuando comprueban la propiedad de un recurso.
- La traducción a `problem+json` vive en tres sitios de `http` (advice, entry point y access
  denied handler), que deben compartir el formato.
- Por caso de uso: un comando o consulta, un handler, un resultado y, si recibe cuerpo, un DTO
  de request. Sin tipos ni mapeadores de response.
- Un cambio en un resultado cambia la API; se revisa como un cambio de contrato.
