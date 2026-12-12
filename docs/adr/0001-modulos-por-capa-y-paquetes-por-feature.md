# 0001. Módulos por capa y paquetes por feature

- Estado: Aceptado
- Fecha: 2026-12-12

## Contexto

El backend gestiona productos, inventario, órdenes, usuarios, reportes y una traza de
auditoría. Las reglas de negocio (descuentos, stock) deben ser independientes de Spring, JPA y
HTTP, para poder probarlas con pruebas unitarias y leerlas sin ruido del framework.

En un único módulo Maven, cualquier clase puede importar cualquier otra clase. Los límites
entre capas que solo existen en la documentación se rompen con facilidad. Se necesita que
romperlos produzca un **error de compilación**, no solo un comentario en code review.

## Decisión

El backend es un monolito modular con capas hexagonales (puertos y adaptadores). Cada capa es
un módulo Maven; dentro de cada módulo, el código se organiza por feature.

### Módulos

| Módulo        | Contenido                                                                                       | Depende de                                   |
|---------------|-------------------------------------------------------------------------------------------------|----------------------------------------------|
| `domain`      | Agregados, objetos de valor, políticas, servicios de dominio, puertos de repositorio y de lectura ([0005](0005-puertos-de-lectura-para-reportes-y-busqueda.md)), paginación, errores de dominio | ningún módulo propio; JSpecify (`provided`, solo compilación) |
| `application` | Comandos, consultas, handlers, resultados, puertos técnicos, errores de aplicación             | `domain`, `spring-tx`                        |
| `persistence` | Entidades JPA, mapeadores, adaptadores de repositorio y de lectura, migraciones Flyway         | `domain`                                     |
| `security`    | Adaptadores de los puertos técnicos: hash de contraseñas, emisión y verificación de JWT ([0002](0002-protocolos-ejecutables-y-composition.md)) | `application`, `spring-security-crypto`, `spring-security-oauth2-jose` |
| `composition` | Librería de enlace sin protocolo ([0002](0002-protocolos-ejecutables-y-composition.md))         | `domain`, `application`, `persistence`, `security` |
| `http`        | API REST ejecutable: controladores, DTO de request, traducción de errores, seguridad           | `application`, `domain`; `composition` solo en ejecución |

El grafo no tiene ciclos:

```
                ┌───────── http ┄┄┄┄┄┄┄┄┄┐ (runtime)
                ▼                        ▼
domain ◄── application ◄── security ◄── composition
   ▲                                     │
   └─────────── persistence ◄────────────┘
```

(Se omiten las flechas `http` → `domain` y `composition` → `domain`, `application`.)

- **`domain`** no depende de ningún otro módulo: es Java plano. La única excepción es JSpecify,
  solo en compilación: son anotaciones sin comportamiento en ejecución
  ([0006](0006-ausencia-null-optional-y-cero.md)).
- **`persistence`** solo depende de `domain`. Implementa los puertos que declara `domain`
  (repositorios y puertos de lectura) y mapea entidades JPA ↔ modelo de dominio
  ([0004](0004-separacion-modelo-dominio-y-persistencia.md)). Nunca conoce comandos, handlers,
  resultados ni errores de aplicación.
- **`security`** implementa los puertos técnicos de `application` (`PasswordHasher`,
  `TokenIssuer`) y crea el decodificador JWT. Es el equivalente de `persistence` para la
  seguridad: un adaptador por tecnología.
- **Sin módulo `kernel` compartido.** El código que comparten las features de una capa vive en
  el paquete `shared` de esa capa (`com.ecommerce.domain.shared`,
  `com.ecommerce.application.shared`).
- El `backend/pom.xml` padre es un agregador (`packaging pom`) que hereda de
  `spring-boot-starter-parent`. Solo los módulos de protocolo ejecutables (hoy, `http`) se
  reempaquetan como jar ejecutable.
- Un protocolo futuro (SOAP, gRPC, un consumidor de mensajes) es otro módulo ejecutable con la
  misma forma que `http`.

### Paquetes

Cada módulo tiene su propio paquete raíz, así que ningún paquete queda repartido entre
módulos: `com.ecommerce.<capa>.<feature>`, por ejemplo `com.ecommerce.domain.catalog` y
`com.ecommerce.http.catalog`.

Features: `identity`, `catalog`, `inventory`, `ordering`, `reporting`, `audit`.

Las clases son **package-private por defecto**: solo es `public` lo que otra feature u otro
módulo necesita usar. En Java, una clase sin modificador solo es visible dentro de su paquete,
y eso lo hace cumplir el compilador.

### Reglas entre features

- Una feature usa otra solo a través de sus puertos o handlers, nunca a través de sus clases de
  persistencia o HTTP.
- No hay ciclos entre features. Por ejemplo, `ordering` puede leer precios de `catalog`, pero
  `catalog` nunca depende de `ordering`.

### `http` y el dominio

- `http` puede referenciar enums e identificadores del dominio (objetos de valor como
  `ProductId` u `OrderStatus`) para mapear requests y serializar resultados, sin duplicarlos.
- Los comandos, consultas y resultados pueden contener esos enums e identificadores,
  nunca agregados.
- `http` no usa agregados, servicios de dominio ni puertos de repositorio. Los controladores
  solo llaman handlers ([0003](0003-comandos-y-consultas-sin-bus.md)).

### Cómo se hace cumplir

Las reglas entre **nuestros módulos** las hace cumplir el **compilador**. Un módulo solo puede
importar las clases de su classpath de compilación: sus dependencias con alcance `compile` y,
de forma transitiva, las dependencias `compile` de estas. Lo que solo fallaría en ejecución no
cuenta como control. No se usan plugins de análisis de dependencias.

#### Qué módulos propios ve cada módulo al compilar

| Módulo        | Puede importar                          | Error de compilación si importa                     |
|---------------|-----------------------------------------|-----------------------------------------------------|
| `domain`      | ninguno                                 | todos los demás                                     |
| `application` | `domain`                                | `persistence`, `security`, `composition`, `http`    |
| `persistence` | `domain`                                | `application`, `security`, `composition`, `http`    |
| `security`    | `application`, `domain`                 | `persistence`, `composition`, `http`                |
| `composition` | `domain`, `application`, `persistence`, `security` | `http`                                   |
| `http`        | `application`, `domain`                 | `persistence`, `security`, `composition`            |

En la mayoría de los casos el error no se puede "arreglar" añadiendo la dependencia que falta:
si un módulo interno declarara uno externo (por ejemplo, `domain` → `application`), se formaría
un ciclo, y Maven rechaza el build antes de compilar. Las dependencias prohibidas que no forman
ciclo (entre `http`, `persistence` y `security`) las cubren las reglas de alcance 3 y 4.

#### Reglas de alcance (`scope`)

1. **`compile` (por defecto) solo para lo que el código del módulo importa.** Se declara
   explícitamente todo lo que se usa, aunque ya llegue de forma transitiva (por ejemplo, `http`
   declara `domain`), para que el `pom.xml` documente la intención.
2. **`runtime` para lo que solo se necesita al ejecutar.** `http` declara `composition` con
   `runtime`; lo que `composition` trae (`persistence`, JPA) también llega como `runtime`, así
   que `http` no compila contra ello. Lo mismo para el driver de PostgreSQL y
   `flyway-database-postgresql` en `persistence`.
3. **`http` nunca declara `persistence`, `security` ni `composition` con alcance `compile`.**
4. **Los adaptadores no se conocen entre sí ni conocen capas que no implementan:**
   `persistence` nunca declara `application` ni `security`, y `security` nunca declara
   `persistence`.
5. **`test` para todo lo que solo usan las pruebas.**
6. **Sin `optional`, y `provided` solo para JSpecify:** no hacen falta y vuelven el grafo
   difícil de leer.

Las reglas 3 y 4 se revisan en cada cambio de un `pom.xml`.

#### Lo que queda como convención

El compilador no detecta estos casos; se revisan en code review:

- `http` usando agregados, servicios de dominio o puertos de repositorio (`domain` es visible).
- Las reglas entre features dentro de un mismo módulo, más allá de lo que cubre
  package-private.
- **Librerías de terceros en los módulos internos:** `domain` solo usa JSpecify y
  `application` solo `spring-tx`; ninguno declara starters de Spring Boot, JPA, Spring Data ni
  Spring Web. Es buena práctica, no un control: toda dependencia `compile` de un módulo
  interno llega de forma transitiva a los módulos que dependen de él.
- Estereotipos (`@Service`, `@Component`, `@Repository`) fuera de `composition` y `http`
  ([0007](0007-inyeccion-de-dependencias-por-puertos.md)).

## Alternativas consideradas

- **Un solo módulo con paquetes por capa:** todas las reglas dependen solo de la disciplina.
- **Un módulo por feature con paquetes por capa dentro:** aísla las features, pero las capas
  pasan a ser una convención, y la pureza de las capas es el objetivo principal.
- **Un módulo por feature y capa** (`catalog-domain`, `catalog-http`, …): unos 22 módulos;
  demasiado coste de build para este alcance.
- **Un módulo `kernel` compartido para los tipos de error, con `domain` excluido de `http`:**
  estricto en compilación, pero el dominio pasa a depender de otro módulo, y cada enum o
  identificador que cruza el borde HTTP tiene que duplicarse en `application`.
- **`persistence` dependiendo de `application`** para implementar los puertos de lectura:
  rompe la linealidad del grafo; los puertos de lectura se declaran en `domain`
  ([0005](0005-puertos-de-lectura-para-reportes-y-busqueda.md)).
- **Pruebas ArchUnit:** útiles en equipos grandes; aquí son redundantes con el grafo de
  módulos.
- **`maven-dependency-plugin:analyze` con `failOnWarning`:** obliga a declarar todo lo que se
  usa, pero exige excepciones para los starters de Spring Boot y las dependencias `runtime`, y
  añade configuración que no aporta a las reglas entre nuestros módulos.
- **Módulos de Java (JPMS, `module-info.java`):** darían visibilidad por jar (como `internal` en
  .NET), pero chocan con la reflexión de Spring y Hibernate y obligan a abrir paquetes.

## Consecuencias

- Importar un módulo propio que no está en la columna "Puede importar" falla al compilar.
- `domain` es una librería Java plana, y los enums e identificadores compartidos se escriben
  una vez.
- `domain` contiene contratos de consulta (puertos de lectura) sin reglas de negocio; es una
  concesión aceptada a cambio de un grafo lineal.
- Maven no impide que un controlador importe un agregado o un puerto de repositorio, ni que un
  módulo interno añada una librería de terceros; el code review debe detectarlo, apoyado en
  `dependency:tree`.
- Una feature se reparte entre varios módulos, y añadir una toca cada módulo de capa.
