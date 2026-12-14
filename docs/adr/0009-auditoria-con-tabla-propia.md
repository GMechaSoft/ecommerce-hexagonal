# 0009. Auditoría con tabla propia a través de un puerto

- Estado: Aceptado
- Fecha: 2026-12-12

## Contexto

El alcance incluye auditoría: saber quién hizo qué y cuándo. Los ADR anteriores ya fijan
condiciones que afectan al mecanismo:

- `application` no lee el contexto de seguridad: el usuario viaja en el comando como
  `requestedBy` ([0003](0003-comandos-y-consultas-sin-bus.md)).
- El modelo de dominio y las entidades JPA son tipos separados
  ([0004](0004-separacion-modelo-dominio-y-persistencia.md)).
- El stock cambia con un UPDATE condicional atómico, sin cargar ninguna entidad (0004).

## Decisión

### Registro de acciones de negocio, no de filas

- La auditoría registra **acciones**: «el usuario X creó el producto Y», «el usuario X
  ajustó el stock del producto Y», «inicio de sesión fallido para el correo Z». No guarda el
  historial de cada fila.
- Cada registro es un `AuditEntry` del dominio (`com.ecommerce.domain.audit`):
  - `id` (UUID v4, generado por el dominio);
  - `occurredAt`, tomado del `Clock`;
  - `actor`: el `UserId` de `requestedBy`; `null` solo cuando no hay usuario identificado
    (por ejemplo, un login fallido);
  - `action`: un enum `AuditAction` (`USER_REGISTERED`, `LOGIN_SUCCEEDED`, `LOGIN_FAILED`,
    `PRODUCT_CREATED`, `PRODUCT_UPDATED`, `STOCK_ADJUSTED`, `ORDER_PLACED`, …), que crece con
    cada feature;
  - `target`: sobre qué recurso se actuó, un `AuditTarget` con tipo e id que van siempre
    juntos (columnas `target_type` y `target_id`); `null` si la acción no tiene recurso;
  - `details`: un mapa de texto con los datos relevantes de la acción (por ejemplo, la
    cantidad ajustada). El adaptador lo guarda como `jsonb`, o `null` si está vacío. Nunca
    contraseñas, tokens ni datos que no hagan falta.

### Puerto en `domain`, escritura explícita en los handlers

- El puerto `AuditLog` (`record(AuditEntry)`) se declara en `domain`, como el resto de
  puertos que implementa `persistence` ([0001](0001-modulos-por-capa-y-paquetes-por-feature.md)).
- Cada handler de comando que cambia algo llama a `auditLog.record(...)` con el
  `requestedBy` del comando, **dentro de su misma transacción**: si el cambio se revierte, el
  registro también, y no queda auditada una acción que no ocurrió.
- **Excepción, el login fallido:** el error revierte la transacción del handler, así que ese
  registro se guarda en una transacción propia. El puerto tiene un segundo método,
  `recordIndependently(AuditEntry)`, que el adaptador implementa con `REQUIRES_NEW`;
  `record` usa `MANDATORY` y falla si se llama fuera de una transacción.
- Las pruebas de los handlers verifican el registro con un `AuditLog` falso.

### Persistencia

- Tabla `audit_entry`, solo inserciones: el adaptador no expone actualizaciones ni borrados.
- Índices por `occurred_at` y por `actor_id`, para las consultas habituales.
- La consulta del registro (solo `ADMIN`, paginada y filtrable por actor, acción y fechas) es un
  puerto de lectura, como los de reportes ([0005](0005-puertos-de-lectura-para-reportes-y-busqueda.md)).

## Alternativas consideradas

- **Hibernate Envers:** genera el historial de cada entidad JPA con muy poco código, pero:
  - audita filas, no acciones: «se modificó la fila 42» en lugar de «se ajustó el stock»;
  - necesita el usuario desde un contexto global (un `RevisionListener` que lee el contexto
    de seguridad), en contra de `requestedBy`;
  - no ve el stock, que cambia por UPDATE sin pasar por una entidad, ni los inicios de
    sesión.
- **Eventos de dominio y un listener que escribe la auditoría:** desacopla los handlers, pero
  añade un mecanismo de publicación y hace menos visible qué se audita. Con un registro por
  caso de uso, la llamada explícita es más simple.
- **Triggers en la base de datos:** invisibles desde el código y sin conocimiento del usuario
  de la aplicación.

## Consecuencias

- Lo que se audita es explícito y se revisa en cada handler; un caso de uso nuevo debe
  decidir qué registra.
- El registro es atómico con el cambio, salvo el login fallido, que se registra aparte.
- `audit` es una feature más: dominio, puerto, adaptador, migración y un endpoint de consulta
  para `ADMIN`.
- No hay historial de valores anteriores de cada campo; si hiciera falta, iría en `details`
  para las acciones que lo necesiten.
