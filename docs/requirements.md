# Requisitos: alcance y supuestos

Este documento resume el alcance de la prueba PRT-232 y los supuestos tomados donde el
enunciado deja margen de interpretación. El enunciado original no se incluye en el repositorio.

## Alcance

- **Identidad:** registro, inicio de sesión con JWT y gestión de usuarios. Roles `ADMIN` y
  `CUSTOMER`.
- **Catálogo:** alta, edición, consulta y baja de productos, y búsqueda por varios criterios.
- **Inventario:** stock por producto. Una venta nunca deja el stock por debajo de cero, ni
  siquiera con compras simultáneas.
- **Órdenes:** creación de órdenes con varias líneas y aplicación de las reglas de descuento.
- **Reportes:** productos activos, los 5 productos más vendidos y los 5 clientes más
  frecuentes.
- **Auditoría:** registro de quién hizo cada acción y cuándo ([ADR 0009](adr/0009-auditoria-con-tabla-propia.md)).
  Solo un `ADMIN` lo consulta, paginado y de lo más reciente a lo más antiguo, filtrando por
  usuario, acción y rango de fechas (`from` incluido, `to` excluido). Consultarlo no se audita,
  porque no cambia nada.

## Identidad y usuarios

El enunciado pide login, creación de usuarios y gestión de usuarios, sin detallar roles ni
operaciones. Supuestos:

- **Roles:** `ADMIN` gestiona el catálogo, el inventario, los usuarios y los reportes;
  `CUSTOMER` compra. Los roles son una decisión propia: el enunciado no los menciona, pero el
  CRUD de productos y los clientes frecuentes necesitan distinguirlos.
- **Creación de usuarios:** el registro público crea siempre un `CUSTOMER`; un `ADMIN` puede
  crear usuarios con cualquier rol.
- **Gestión de usuarios (solo `ADMIN`):** listar con paginación, ver el detalle y activar o
  desactivar. Un usuario desactivado no puede iniciar sesión.
- **Sin cambio de rol:** el enunciado no lo pide. El rol se fija al crear el usuario; si hace
  falta otro, se crea otra cuenta. Así las órdenes de un cliente nunca pasan a pertenecer a
  un administrador.
- **Sin borrado físico:** la auditoría guarda el usuario como actor; se desactiva en lugar de
  borrarse.
- **Primer `ADMIN`:** se crea al arrancar si no existe ninguno, con el correo y la contraseña
  de la configuración (`.env`), nunca versionados.
- **Sesión:** JWT firmado con HS256 y un secreto de configuración, válido una hora y sin
  *refresh token*.

## Catálogo

El enunciado pide un CRUD y búsqueda de productos por distintos criterios, sin detallar los
datos. Supuestos:

- **Datos de un producto:** SKU (código del negocio, único e inmutable, en mayúsculas),
  nombre, descripción opcional, categoría (texto libre) y precio en una sola moneda, con dos
  decimales y mayor que `0`. El stock no es parte del producto: lo gestiona `inventory`
  ([ADR 0004](adr/0004-separacion-modelo-dominio-y-persistencia.md)).
- **Baja:** desactiva el producto, no lo borra. Deja de verse y de venderse, pero las
  órdenes y los reportes lo siguen referenciando, y se puede reactivar.
- **Lectura pública:** cualquiera, sin iniciar sesión, busca y ve los productos activos. Un
  `ADMIN` ve también los inactivos; para los demás, un producto inactivo no existe (404).
  Crear, editar, dar de baja y reactivar: solo `ADMIN`.
- **Criterios de búsqueda,** combinables: texto contenido en el SKU, el nombre o la
  descripción; categoría exacta; rango de precio, con ambos extremos incluidos; y estado
  (solo `ADMIN`). Sin distinguir mayúsculas. Orden por nombre, precio ascendente o
  descendente, o más recientes primero; con paginación.
- **Sin categorías como entidad:** la categoría es texto normalizado (sin espacios repetidos).
  Una tabla de categorías añadiría un segundo CRUD que el enunciado no pide.

## Inventario

El enunciado pide gestionar el inventario sin detallar las operaciones. Supuestos:

- **Stock inicial obligatorio:** al crear un producto se indica `initialStock`, de `0` en
  adelante. Un stock de `0` lo declara el administrador; nunca es un valor por defecto
  ([ADR 0006](adr/0006-ausencia-null-optional-y-cero.md)).
- **Productos anteriores al inventario:** la migración les asigna stock `0`, porque nunca se
  les cargó existencia. Se reponen con un ajuste.
- **Ajustes manuales (solo `ADMIN`):** sumar o restar entre 1 y 1.000.000 unidades por
  ajuste. Nunca se fija un valor absoluto, porque pisaría las ventas hechas entre la lectura y
  la escritura ([ADR 0004](adr/0004-separacion-modelo-dominio-y-persistencia.md)).
- **Límites:** el stock de un producto va de `0` a 1.000.000.000. Restar más de lo que hay, o
  sumar por encima del máximo, se rechaza (422) sin cambiar nada.
- **Consulta (solo `ADMIN`):** el stock de un producto, o la lista paginada de todos,
  inactivos incluidos, ordenada por nombre y con SKU y estado.
- **Auditoría:** cada ajuste registra el tipo, la cantidad y el stock resultante; el alta de
  un producto registra también su stock inicial.

## Órdenes

El enunciado pide crear órdenes con varias líneas y aplicar las reglas de descuento.
Supuestos:

- **Solo compra el `CUSTOMER`:** así los clientes frecuentes del reporte son clientes. Un
  `CUSTOMER` ve solo sus órdenes; para otra orden recibe 404, no 403, para no revelar que
  existe. Un `ADMIN` ve todas.
- **Orden manual:** de 1 a 50 líneas, cada una con un producto distinto y de 1 a 1.000
  unidades. Un producto inexistente o inactivo, o sin stock suficiente, rechaza la orden
  entera (422) sin descontar nada.
- **Orden aleatoria:** el sistema elige de 1 a 3 productos activos con stock y de 1 a 3
  unidades de cada uno, nunca más de las que hay. Sin productos disponibles, 422.
- **Precio:** cada línea copia el precio, el SKU y el nombre del producto en el momento de la
  compra; editar o desactivar el producto después no cambia la orden.
- **Sin cancelación ni edición:** el enunciado no las pide. Una orden es inmutable una vez
  creada.
- **Auditoría:** cada orden registra `ORDER_PLACED` con el origen, el número de líneas, el
  porcentaje de descuento y el total.

## Reportes

El enunciado pide tres reportes sin detallar sus columnas ni el periodo. Supuestos:

- **Solo `ADMIN`**, sin filtro de fechas: cubren todo el histórico.
- **Productos activos:** lista paginada, ordenada por nombre, con SKU, categoría, precio y
  stock actual.
- **Top 5 de productos más vendidos:** por unidades vendidas. Empate: mayor importe vendido;
  después, el SKU. Incluye los productos ya inactivos, porque sus ventas existieron. El importe
  es cantidad × precio unitario de las líneas, antes del descuento, que se aplica a la orden
  entera y no a cada línea.
- **Top 5 de clientes frecuentes:** por número de órdenes. Empate: mayor total gastado (con
  descuentos); después, el correo.
- Cada fila del top lleva su posición (`rank`, desde 1). Si hay menos de cinco con ventas, el
  top es más corto; sin ventas, vacío.

## Reglas de descuento

### Reglas

| Regla | Descuento |
|---|---|
| Orden creada dentro del rango de fechas configurado | 10 % |
| Pedido aleatorio | 50 % |
| Cliente frecuente | 5 % adicional |

### Supuestos

- **Combinación: los descuentos se suman.** Si una orden cumple varias reglas, sus
  porcentajes se suman y el total se aplica una sola vez sobre el subtotal. Con todas las
  reglas a la vez, el descuento máximo es del 65 % (10 + 50 + 5). El enunciado describe el
  del cliente frecuente como adicional, lo que apoya la suma. Se descartó encadenarlos (cada
  descuento sobre el resultado del anterior, 57,25 % en el caso máximo) porque la suma es la
  lectura más directa y la más fácil de verificar a mano.
- **Rango de tiempo:** los tres descuentos exigen que la orden quede registrada dentro del
  rango de fechas configurado. Fuera del rango, el descuento es `0`, aunque sea un pedido
  aleatorio o de un cliente frecuente.
- **Cliente frecuente:** el que tiene al menos N órdenes en los últimos D días. N y D son
  configurables.
- **Pedido aleatorio:** aquel en el que el sistema elige los productos y las cantidades.
- **Sin reglas cumplidas:** el descuento es `0`, que es un resultado de la regla, no un valor
  por defecto ([ADR 0006](adr/0006-ausencia-null-optional-y-cero.md)).
- Los porcentajes, el rango de fechas, N y D son configuración
  (`@ConfigurationProperties`), no constantes en el código.

### Valores por defecto

Se cambian con variables de entorno `APP_ORDERING_DISCOUNTS_*`; un valor inválido impide
arrancar la aplicación.

| Propiedad (`app.ordering.discounts.*`) | Valor por defecto | Significado |
|---|---|---|
| `promotion-start`, `promotion-end` | `2026-01-01`, `2027-12-31` | Rango de fechas, ambos días incluidos |
| `zone` | `America/Bogota` | Zona horaria en que se lee el día de la orden |
| `promotion-period-percentage` | `10` | Descuento por estar dentro del rango |
| `random-order-percentage` | `50` | Descuento del pedido aleatorio |
| `frequent-customer-percentage` | `5` | Descuento del cliente frecuente |
| `frequent-customer-min-orders` | `3` | N |
| `frequent-customer-days` | `30` | D |

- Los porcentajes son enteros de `0` a `100` y su suma no puede pasar de `100`. Una regla
  configurada en `0` no aparece en la orden.
- **Cliente frecuente:** cuenta las órdenes previas del cliente en los últimos D días, sin la
  que se está creando. Dos órdenes simultáneas del mismo cliente pueden no verse entre sí; se
  acepta en lugar de bloquear al cliente.
- **Redondeo:** el importe descontado es subtotal × porcentaje / 100, redondeado a dos
  decimales con la mitad hacia arriba; el total es el subtotal menos ese importe.
- Cada orden guarda las reglas que cumplió con su porcentaje, así que cambiar la
  configuración no altera las órdenes anteriores.

## Integridad de los datos

- Las invariantes simples se refuerzan también en la base de datos con restricciones `CHECK`,
  además de en el dominio: `stock` entre `0` y 1.000.000.000, precio `> 0`, cantidad de cada línea `> 0`,
  porcentajes entre `0` y `100`, total = subtotal − descuento. Es una red de seguridad ante otros escritores o errores
  futuros, no el lugar donde se valida.
- Las columnas obligatorias son `NOT NULL` sin valor por defecto (ADR 0006).
