# 0004. Separación del modelo de dominio y el de persistencia

- Estado: Aceptado
- Fecha: 2026-12-12
- Revisado: 2026-12-14 (tipos `Quantity` y `StockLevel`, límite superior del stock, y
  órdenes inmutables)

## Contexto

Anotar las clases de dominio con JPA ataría las reglas de negocio al diseño de las tablas. La
carga perezosa (*lazy loading*), los constructores sin argumentos y los setters mutables
también se filtrarían al dominio. Leer datos almacenados no debe fallar cuando una regla de
validación cambia más adelante.

## Decisión

El modelo de dominio y el de persistencia son tipos separados, convertidos por mapeadores
explícitos en ambos sentidos.

| Modelo       | Ejemplo           | Módulo        | Papel                                                |
|--------------|-------------------|---------------|------------------------------------------------------|
| Dominio      | `Product`         | `domain`      | Invariantes y comportamiento; Java plano             |
| Persistencia | `ProductEntity`   | `persistence` | Mapeo JPA, `@Version`; nunca sale del adaptador      |
| Aplicación   | `ProductResult`   | `application` | Lo que devuelve un handler y el cuerpo JSON de la respuesta ([0003](0003-comandos-y-consultas-sin-bus.md)) |

### Agregados

- Constructor privado.
- `static create(...)` normaliza y valida la entrada. Se usa para agregados nuevos.
- `static reconstitute(...)` asigna valores almacenados sin validar. Solo lo llaman los
  mapeadores de persistencia.
- Los métodos que modifican validan todo antes de cambiar cualquier estado.

### Identificadores

- **El dominio genera el identificador** en `create(...)`, con un objeto de valor por agregado
  que envuelve un `UUID`: `ProductId.newId()`, `OrderId.newId()`, `UserId.newId()`.
- El agregado tiene identificador desde que nace: no hay `null` ni valor centinela (como un
  UUID de ceros) mientras no se guarda, y el handler puede devolver el id sin esperar a la base
  de datos. La base de datos no genera identificadores (sin `IDENTITY` ni secuencias).
- **Versión 4** (`UUID.randomUUID()`, aleatoria), porque es una prueba técnica con poco
  volumen y Java 21 no trae otra versión.
- **En un proyecto real se usaría la versión 7** (RFC 9562): sus primeros 48 bits son la marca
  de tiempo en milisegundos, así que los identificadores crecen en orden. Las inserciones van
  al final del índice de la clave primaria, en lugar de repartirse por todo el árbol, lo que
  reduce la fragmentación y las escrituras de páginas con volúmenes altos. Se implementaría en
  `com.ecommerce.domain.shared` con unas 15 líneas, sin librería:
  1. 48 bits con `System.currentTimeMillis()`;
  2. 4 bits de versión (`0111`);
  3. 12 bits aleatorios;
  4. 2 bits de variante (`10`);
  5. 62 bits aleatorios de `SecureRandom`;
  6. `new UUID(mostSigBits, leastSigBits)`.

  Como el cambio queda dentro de `newId()`, pasar de v4 a v7 no toca ni los agregados ni las
  tablas.

### Mapeadores

- Un mapeador sin estado por agregado en `persistence`, por ejemplo
  `ProductPersistenceMapper`, con tres operaciones:
  - `toDomain(entity)`: lectura; llama a `reconstitute`;
  - `toEntity(aggregate)`: alta; crea una entidad nueva;
  - `copyTo(aggregate, entity)`: edición; copia el estado del agregado sobre la entidad
    gestionada que el adaptador acaba de cargar, en lugar de guardar una instancia nueva. Así
    se conservan `@Version` y las columnas de auditoría, y el dominio no lleva número de
    versión.
- **Colecciones hijas en `copyTo`:**
  - si el agregado no las modifica después de crearse (las líneas de una orden), `copyTo` no
    las toca;
  - si las modifica, `copyTo` las sincroniza por identificador: añade las nuevas, quita las que
    faltan (`orphanRemoval`) y actualiza las existentes. Nunca reemplaza la colección entera.

Aplicado a los agregados previstos:

| Agregado (feature)      | `copyTo` copia                       | Colecciones hijas           |
|-------------------------|--------------------------------------|-----------------------------|
| `User` (`identity`)     | datos, rol, estado                   | ninguna                     |
| `Product` (`catalog`)   | nombre, precio, estado…              | ninguna                     |
| `Order` (`ordering`)    | no aplica: solo inserciones          | líneas y descuentos, inmutables |
| Stock (`inventory`)     | no aplica: UPDATE atómico            | —                           |
| Auditoría (`audit`)     | no aplica: solo inserciones          | —                           |
- **Lectura:** el adaptador convierte cada entidad con `toDomain`, que llama a
  `reconstitute`.
- Los mapeadores se escriben a mano, sin librería de mapeo. Cada uno tiene una prueba unitaria
  de ida y vuelta.

### Stock: actualización atómica, fuera del agregado

El stock cambia con cada venta, y dos clientes pueden comprar la última unidad a la vez. No se
carga en un agregado, porque leerlo, restarlo en memoria y guardarlo pierde ventas o vende de
más cuando hay concurrencia.

- **El stock vive en su propia tabla**, `inventory_item` (`product_id`, `stock`), y es de la
  feature `inventory`. `catalog` nunca lo lee ni lo escribe. Si fuera una columna de
  `product`, editar el nombre de un producto reescribiría un stock leído antes de una venta.
- **Puerto en `com.ecommerce.domain.inventory`** (`StockRepository`):
  - `boolean decrease(ProductId id, Quantity qty)` ejecuta
    `UPDATE inventory_item SET stock = stock - :qty WHERE product_id = :id AND stock >= :qty`
    y devuelve `false` si no afectó ninguna fila;
  - `boolean increase(ProductId id, Quantity qty)`, para reposiciones y cancelaciones, ejecuta
    `UPDATE inventory_item SET stock = stock + :qty WHERE product_id = :id AND stock <= 1000000000 - :qty`
    y devuelve `false` si se superaría el límite;
  - `void register(ProductId id, StockLevel initial)`, al dar de alta un producto.
  - No existe "fijar stock absoluto": los ajustes son incrementos o decrementos.
- **Dos tipos de cantidad,** porque sus reglas difieren:
  - `Quantity` (`domain.shared`): unidades que se mueven (ajustes y, más adelante, líneas de
    orden). Siempre `>= 1`: mover cero unidades no tiene sentido;
  - `StockLevel` (`domain.inventory`): existencias de un producto, de `0` a
    `StockLevel.MAX_UNITS`. El `0` es un resultado válido (agotado) y también un stock
    inicial válido, que el administrador declara de forma explícita ([0006](0006-ausencia-null-optional-y-cero.md)).
- **Límite superior:** `StockLevel.MAX_UNITS` vale 1.000.000.000, lejos del máximo de una
  columna `INTEGER` (2.147.483.647), así que un aumento nunca desborda. Superarlo es una
  violación de regla de negocio (422), no un error de la base de datos (500). El `CHECK` de
  la tabla repite el rango.
- **Stock insuficiente:** si `decrease` devuelve `false`, el handler lanza la violación de
  regla de negocio (422). La condición `stock >= qty` vive en el SQL, porque es la única forma
  de comprobarla y descontar en una sola operación atómica.
- **Órdenes con varias líneas:** todas se descuentan en la misma transacción; si una falla, la
  excepción hace rollback de todas. Las líneas se procesan ordenadas por `product_id`, para que
  dos órdenes concurrentes no se bloqueen mutuamente (*deadlock*).
- **`@Version`** queda para las entidades editables (`ProductEntity`: nombre, precio, estado).
  Dos guardados que coinciden dentro de la misma ventana de transacción responden 409
  ([0003](0003-comandos-y-consultas-sin-bus.md)).

### Ediciones concurrentes entre peticiones: gana el último

La versión no viaja al cliente (ni en el resultado ni como `ETag`). Si dos administradores abren el
mismo producto y guardan uno después del otro, el segundo sobrescribe al primero sin aviso.
Se acepta: las ediciones las hacen pocos administradores, y el stock, que sí sufre
concurrencia, no pasa por este camino.

## Alternativas consideradas

- **Anotaciones JPA en las clases de dominio:** menos código, pero el dominio depende de JPA y
  del diseño de las tablas.
- **Bloqueo optimista (`@Version`) para el stock:** si dos compras chocan, la segunda recibe
  409 y debe reintentar aunque haya stock para ambas.
- **Bloqueo pesimista (`SELECT … FOR UPDATE`):** correcto, pero retiene bloqueos durante la
  transacción, con esperas y riesgo de deadlock en órdenes de varios productos.
- **Identificadores generados por la base de datos (`IDENTITY`, secuencias):** el agregado
  no tendría id hasta guardarse, y habría que admitir `null` o un valor centinela.
- **UUID v7 desde el principio:** mejor para el índice, pero exige código propio o una
  librería sin aportar nada medible con el volumen de esta prueba.
- **MapStruct:** maduro y generado en compilación. Con pocos agregados no justifica otra
  dependencia, y el código explícito es más fácil de revisar.

## Consecuencias

- Más código de mapeo, pero trivial de leer y probar.
- Un campo nuevo del agregado no llega ni a la base de datos ni a la API hasta que alguien lo
  añade a un mapeador a propósito.
- `reconstitute` confía en la base de datos, así que las restricciones de la base (`NOT NULL`,
  `CHECK`, claves foráneas) y las pruebas de los mapeadores protegen la integridad de los
  datos.
- Una edición puede sobrescribir otra hecha entre la lectura y el guardado de un
  administrador. Si deja de ser aceptable, la versión pasa al resultado y al comando de edición.
- Las reglas "stock suficiente" y "stock dentro del límite" viven en SQL y no en una clase de
  dominio; las cubren pruebas de integración contra PostgreSQL, una de ellas con pedidos
  concurrentes.
- El límite está escrito dos veces: en `StockLevel.MAX_UNITS`, que también usa el `UPDATE` de
  aumento, y en el `CHECK` de la migración. Cambiarlo exige una migración nueva.
