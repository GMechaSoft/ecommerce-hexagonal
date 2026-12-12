# 0007. Inyección de dependencias a través de puertos

- Estado: Aceptado
- Fecha: 2026-12-11

## Contexto

En una arquitectura hexagonal, un consumidor depende de un puerto (una interfaz), nunca de la
clase que lo implementa. Un handler que necesita un repositorio pide `ProductRepository`, no el
adaptador JPA. Lo mismo vale para los servicios: un handler o un servicio de dominio pide el
puerto del servicio, no su implementación.

Por tanto, Spring debe inyectar implementaciones detrás de sus interfaces, sin que los
consumidores las conozcan.

## Decisión

### Puertos e implementaciones

| Puerto | Declarado en | Implementado en |
|---|---|---|
| Repositorios (`ProductRepository`) | `domain` | `persistence` (`JpaProductRepository`) |
| Servicios de dominio (`PricingService`) | `domain` | `domain` (`DefaultPricingService`), cuando la lógica es pura |
| Puertos de lectura (`SalesReportReader`) | `domain` | `persistence` |
| Puertos técnicos (`PasswordHasher`, `TokenIssuer`) | `application` | `security` (`BcryptPasswordHasher`, `JwtTokenIssuer`) |

### Los consumidores solo conocen el puerto

- Toda dependencia se recibe por el constructor, tipada por el puerto.
- Un consumidor no puede importar una implementación que vive en otro módulo, porque ese
  módulo no está en su classpath de compilación
  ([0001](0001-modulos-por-capa-y-paquetes-por-feature.md)).

```java
public class CreateProductHandler {
    private final ProductRepository products;

    public CreateProductHandler(ProductRepository products) {
        this.products = products;
    }
}
```

### El enlace ocurre solo en `composition`

- Cada método `@Bean` construye la implementación y declara el **puerto** como tipo de
  retorno.
- Spring inyecta por tipo, así que un consumidor que pide `ProductRepository` recibe el único
  bean de ese tipo.

```java
@AutoConfiguration
public class CatalogConfiguration {

    @Bean
    ProductRepository productRepository(ProductJpaRepository jpa) {
        return new JpaProductRepository(jpa, new ProductPersistenceMapper());
    }

    @Bean
    CreateProductHandler createProductHandler(ProductRepository products) {
        return new CreateProductHandler(products);
    }
}
```

### Reglas

- `domain`, `application` y `persistence` no usan estereotipos (`@Service`, `@Component`,
  `@Repository`), y ningún escaneo de componentes los cubre.
- Solo dos tipos de clases se descubren por escaneo:
  - Las interfaces de repositorio de Spring Data (`@EnableJpaRepositories`), porque Spring
    genera su implementación. Quedan internas a los adaptadores de `persistence`.
  - Los controladores de los módulos de protocolo.
- **Los handlers no tienen interfaz de puerto de entrada**
  ([0003](0003-comandos-y-consultas-sin-bus.md)). Tienen una sola implementación, y
  los controladores ya no pueden alcanzar las capas inferiores. Los handlers también se crean
  como `@Bean` en `composition`.
- **Cuando un puerto tiene varias implementaciones** (por ejemplo JPA y en memoria),
  `composition` elige una con `@ConditionalOnProperty` o `@Profile`; `@Qualifier` es el último
  recurso.
- **Las pruebas** construyen handlers y servicios de dominio con implementaciones falsas de los
  puertos y constructores normales, sin contexto de Spring.

## Alternativas consideradas

- **Estereotipos y escaneo de componentes en todas partes:** menos código, pero las capas
  internas dependen de anotaciones de Spring y los enlaces quedan dispersos.
- **Inyectar implementaciones directamente:** acopla los consumidores a los adaptadores y rompe
  el hexágono.
- **Interfaces de puerto de entrada para los handlers:** simétricas con los puertos de salida,
  pero duplican los archivos sin una segunda implementación a la vista.

## Consecuencias

- Cada enlace es explícito y vive en un solo módulo.
- Sustituir un adaptador cambia un método `@Bean` y nada más.
- Cada adaptador, servicio o handler nuevo necesita un método `@Bean`.
