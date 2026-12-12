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

### Por decidir al implementar `ordering`

- Los valores por defecto de N, D y del rango de fechas.

## Integridad de los datos

- Las invariantes simples se refuerzan también en la base de datos con restricciones `CHECK`,
  además de en el dominio: `stock >= 0`, precio `> 0`, cantidad de cada línea `> 0`,
  porcentajes entre `0` y `100`. Es una red de seguridad ante otros escritores o errores
  futuros, no el lugar donde se valida.
- Las columnas obligatorias son `NOT NULL` sin valor por defecto (ADR 0006).
