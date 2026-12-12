# 0006. Ausencia: null, Optional y cero

- Estado: Aceptado
- Fecha: 2026-12-12

## Contexto

Representar datos ausentes con una cadena vacía, un `0` o un valor por defecto de columna
oculta la diferencia entre «no informado» e «informado con ese valor». Un producto sin datos de
stock y un producto cuyo stock se agotó se verían iguales, y una asignación olvidada pasaría
desapercibida.

## Decisión

### Los datos ausentes son `null`

- Un valor opcional que no existe es `null` en todas las capas: dominio, DTO, columnas de base
  de datos y JSON.
- El texto en blanco (vacío o solo espacios) se normaliza a `null` cuando se crea o modifica un
  agregado. Nunca se almacenan cadenas vacías.
- Los números opcionales usan tipos envoltorio (`Integer`, `Long`, `BigDecimal`), nunca
  primitivos que valen `0` por defecto.
- Las migraciones no declaran `DEFAULT ''` ni `DEFAULT 0`. Las columnas opcionales admiten
  nulos; las obligatorias son `NOT NULL` sin valor por defecto, así que la aplicación siempre
  debe asignarlas.
- Las respuestas JSON incluyen los campos opcionales como `null` explícito; no se omiten. El
  contrato mantiene la misma forma en todas las respuestas.

### Cero solo cuando lo produce una regla de negocio

- `0` solo se almacena como resultado real de una regla: stock que llegó a `0` tras una venta,
  o un descuento de `0` porque no se cumplió ninguna condición.
- `0` nunca es valor inicial ni de relleno. Un producto nuevo no empieza con stock `0` por
  defecto: quien lo registra informa la cantidad.
- El dominio rechaza un `0` que ninguna regla permite, como un precio de `0`.

### `Optional` solo en búsquedas

- Un método de repositorio o de puerto de lectura que puede no encontrar nada devuelve
  `Optional<T>`, por ejemplo `Optional<Product> findById(ProductId id)`.
- `Optional` nunca se usa en campos, parámetros, comandos ni DTO. Esos usan `null` con
  `@Nullable`.
- Un método que devuelve una colección devuelve una vacía cuando nada coincide. «Sin
  resultados» es un valor real, no una ausencia.

### Anotaciones de nulabilidad y NullAway

La nulabilidad se comprueba **al compilar**, igual que las reglas entre módulos
([0001](0001-modulos-por-capa-y-paquetes-por-feature.md)).

- **JSpecify en todos los módulos, con alcance `provided`:** está en el classpath de
  compilación, pero no se empaqueta ni se propaga. Las anotaciones no tienen comportamiento en
  ejecución; es la única excepción a «`domain` no depende de nada».
- **`@NullMarked`** en el `package-info.java` de cada paquete: todo es no nulo por defecto.
- **`@Nullable`** en los campos, parámetros y retornos opcionales.
- **NullAway** (plugin de Error Prone, en modo JSpecify), configurado una vez en el `pom.xml`
  padre. Estos casos son **errores de compilación**:
  - desreferenciar un `@Nullable` sin comprobarlo;
  - pasar, asignar o devolver `null` donde no se admite.
- **Entidades JPA:** Hibernate las rellena por reflexión, así que se excluyen del análisis
  (`ExcludedClassAnnotations=jakarta.persistence.Entity`).
- Un error de NullAway se corrige con la comprobación o con la anotación correcta, nunca con
  `@SuppressWarnings`.

### Validación en ejecución

Las anotaciones no protegen contra datos externos (JSON, base de datos). Los obligatorios se
siguen validando donde nace el valor:

- en `create(...)` de agregados y objetos de valor, que lanzan el error de valor inválido;
- en los constructores compactos de los `record` de comandos y consultas
  (`Objects.requireNonNull`);
- con `@NotNull` de Bean Validation en los DTO de request de `http`;
- en la base de datos, con `NOT NULL` en las columnas obligatorias.

## Alternativas consideradas

- **Valores vacíos o cero por defecto:** menos comprobaciones de nulos, pero los datos ausentes
  se vuelven indistinguibles de los valores reales.
- **`Optional` en todas partes:** código más pesado, y no está diseñado para campos ni
  parámetros.
- **`null` también en búsquedas:** coherente, pero no obliga a quien llama a tratar el caso de
  ausencia.
- **Sin anotaciones, solo convención y Javadoc:** `domain` no tendría ninguna dependencia, pero
  nada avisa de un `null` sin comprobar.
- **Solo JSpecify, sin NullAway:** el IDE avisa, pero el build nunca falla.

## Consecuencias

- La ausencia es explícita y visible en los tipos, en el esquema y en la API.
- Un `null` sin comprobar no compila. Es la parte del backend del análisis estático deseable
  del enunciado.
- El `pom.xml` padre configura Error Prone y NullAway, y el JDK necesita `--add-exports` en
  `.mvn/jvm.config`.
- Las entidades JPA quedan fuera del análisis; sus mapeadores sí se analizan.
- Los clientes deben aceptar campos `null` en todas las respuestas.
