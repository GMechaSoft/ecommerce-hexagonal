# 0005. Puertos de lectura para reportes y búsqueda

- Estado: Aceptado
- Fecha: 2026-12-11

## Contexto

El enunciado pide tres reportes (productos activos, top 5 de productos más vendidos, top 5 de
clientes frecuentes) y búsqueda de productos por varios criterios. Cargar todas las órdenes
como agregados ([0004](0004-separacion-modelo-dominio-y-persistencia.md)) solo para sumar
totales desperdiciaría memoria y consultas, sin aplicar ninguna regla de negocio.

## Decisión

Las consultas que solo leen y agregan datos se saltan los agregados.

- El **dominio** declara un **puerto de lectura** por necesidad, por ejemplo
  `SalesReportReader` (en `com.ecommerce.domain.reporting`) o `ProductSearchReader` (en
  `com.ecommerce.domain.catalog`), que devuelve **modelos de lectura**: `record` inmutables sin
  comportamiento, declarados junto al puerto.
- Están en `domain` y no en `application` porque `persistence` solo depende de `domain`
  ([0001](0001-modulos-por-capa-y-paquetes-por-feature.md)): el dominio declara qué datos
  necesita y la infraestructura decide cómo leerlos.
- Los tipos de paginación y ordenación (`PageRequest`, `Page<T>` propios, sin Spring Data)
  viven en `com.ecommerce.domain.shared`, porque los usan los puertos de lectura y los de
  repositorio.
- Los handlers de consulta de `application` llaman al puerto y convierten el modelo de lectura
  en un resultado.
- El adaptador de persistencia implementa el puerto con consultas de proyección (JPQL o SQL),
  que filtran, paginan y ordenan en la base de datos.
- La feature `reporting` es dueña de los reportes. Lee tablas de `ordering`, `catalog` e
  `identity`, pero nunca sus entidades ni sus repositorios.
- Las entidades JPA siguen sin salir nunca de `persistence`.

Las consultas que devuelven un agregado o aplican reglas (por ejemplo, leer una orden para
cancelarla) siguen usando el repositorio y el modelo de dominio.

## Alternativas consideradas

- **Cargar agregados y calcular en memoria:** simple, pero no escala con el histórico de
  órdenes.
- **Base de lectura separada o vistas materializadas:** CQRS real; ningún requisito lo
  justifica.
- **Puertos de lectura en `application`:** obligaría a que `persistence` dependa de
  `application` para implementarlos.
- **Un módulo de reportes propio** (puertos e implementación de las lecturas): mantiene el
  dominio libre de contratos de consulta, pero añade un módulo para un problema pequeño.
- **Implementar las lecturas en `composition`:** `composition` dejaría de ser solo enlace y
  tendría que depender de JPA o JDBC.

## Consecuencias

- Los reportes y la búsqueda son eficientes, y su SQL se prueba contra PostgreSQL con
  Testcontainers.
- `domain` contiene contratos de consulta sin reglas de negocio. Es una concesión aceptada a
  cambio de un grafo de módulos lineal.
- Los modelos de lectura pueden desalinearse del dominio si cambia una regla, por ejemplo qué
  cuenta como producto activo. La regla debe actualizarse entonces en ambos lugares.
