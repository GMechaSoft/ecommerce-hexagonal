# 0002. Módulos de protocolo como ejecutables, composition como librería de enlace

- Estado: Aceptado
- Fecha: 2026-12-12

## Contexto

Con módulos por capa ([0001](0001-modulos-por-capa-y-paquetes-por-feature.md)), algún módulo debe
conocer todas las capas para enlazar puertos con adaptadores. Hay dos razones para que ese
módulo no sea el ejecutable:

- **Aislamiento en compilación.** El ejecutable (`http`) necesita en ejecución las
  implementaciones de `persistence` y `security`, pero no debe poder compilar contra ellas. Si
  el ejecutable hiciera el enlace, tendría que declararlas, y cualquier controlador podría usar
  un repositorio JPA.
- **Varios protocolos.** El enlace debe escribirse una sola vez, sea cual sea el protocolo que
  expone la aplicación: hoy una API REST; en un proyecto real quizá también SOAP, gRPC o un
  consumidor de mensajes, cada uno desplegado y escalado por separado.

## Decisión

- **`composition` es una librería, no un ejecutable.**
  - Es el único módulo que conoce todas las capas, y no conoce ningún protocolo.
  - Registra sus clases `@AutoConfiguration` en
    `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`.
- **Cada módulo de protocolo es un ejecutable** (hoy, `http`).
  - Declara `composition` con `<scope>runtime</scope>` y nunca la menciona en su código.
  - Al arrancar, Spring Boot descubre las auto-configuraciones en el classpath de ejecución y
    las carga.

### Qué contiene `composition`

- **Una `@AutoConfiguration` por feature** (`CatalogConfiguration`, `OrderingConfiguration`, …).
  Cada una declara, como `@Bean`, los adaptadores, servicios de dominio y handlers de esa
  feature ([0007](0007-inyeccion-de-dependencias-por-puertos.md)).
- **`PersistenceConfiguration`:**
  - `@EnableJpaRepositories` y `@EntityScan` sobre `com.ecommerce.persistence`.
  - Se ordena con `@AutoConfiguration(before = …)` antes de las auto-configuraciones de
    Hibernate/JPA y de los repositorios de Spring Data. Sin ese orden, Boot busca entidades y
    repositorios solo en el paquete de `@SpringBootApplication` (`com.ecommerce.http`) y no
    encuentra los de `persistence`. Los nombres exactos de las clases de Boot 4 se verifican al
    implementar.
- **`SecurityConfiguration`:** expone `PasswordHasher`, `TokenIssuer`, `JwtEncoder` y
  `JwtDecoder`, todos creados por el módulo `security` a partir de la misma clave.
- **Configuración independiente del protocolo:**
  - el bean `Clock`;
  - la configuración de descuentos, enlazada con `@ConfigurationProperties`. Los valores se
    pasan al dominio por constructor, así que el dominio no conoce Spring.

### Qué contiene `security`

- Adaptadores de los puertos técnicos de `application`: `BcryptPasswordHasher`
  (`PasswordHasher`) y `JwtTokenIssuer` (`TokenIssuer`).
- Las propiedades de la clave JWT: HMAC con un secreto que llega por una variable de entorno,
  sin valor por defecto en `application.properties`.
- Depende de `application`, `spring-security-crypto` y `spring-security-oauth2-jose`; nunca de
  `persistence` ni de un módulo de protocolo.

### Qué contiene cada módulo de protocolo

- La clase `@SpringBootApplication` y `application.properties`.
- Controladores (o endpoints) y sus DTO de request. Las respuestas son los resultados de los
  handlers, serializados por el protocolo ([0003](0003-comandos-y-consultas-sin-bus.md)).
- Traducción de errores para ese protocolo (`problem+json` en HTTP).
- Seguridad del protocolo. En HTTP, la cadena de filtros de Spring Security activa el resource
  server JWT. El `JwtDecoder` lo aporta `composition` y Spring lo inyecta por tipo, así que
  `http` no configura claves ni conoce `security`.

Ningún módulo importa un módulo de protocolo, y los módulos de protocolo no se importan entre
sí.

### Visibilidad

Lo que `composition` instancia (adaptadores, servicios de dominio, handlers) es `public`, con
constructor `public`. Todo lo demás sigue siendo package-private por defecto
([0001](0001-modulos-por-capa-y-paquetes-por-feature.md)).

## Alternativas consideradas

- **`composition` como ejecutable:** acopla todos los protocolos en un despliegue, y
  `composition` dependería de todos ellos.
- **Cada módulo de protocolo enlaza sus propios beans:** duplica el enlace por cada protocolo,
  y el protocolo tendría que compilar contra `persistence`.
- **Escaneo de componentes de todos los módulos:** menos código, pero `domain` y `application`
  necesitarían estereotipos de Spring, y los enlaces no serían visibles en un solo lugar.
- **`@SpringBootApplication` en `com.ecommerce`:** Boot encontraría entidades y repositorios sin
  configuración, pero de forma implícita, y el escaneo de componentes alcanzaría todos los
  módulos.
- **Adaptadores técnicos en `http`:** `composition` no puede verlos, y la clave JWT quedaría
  repartida entre el emisor y el decodificador.

## Consecuencias

- El enlace se escribe una vez y lo comparten todos los protocolos.
- Los protocolos pueden desplegarse y escalarse por separado.
- Un módulo de protocolo no puede ver `composition`, `persistence` ni `security` en
  compilación; sí ve `application` y `domain`.
- La auto-configuración añade una indirección: un enlace se encuentra en `composition`, no en
  el ejecutable.
- El orden de `PersistenceConfiguration` es un punto frágil al actualizar Spring Boot; la prueba
  `contextLoads` lo detecta.
