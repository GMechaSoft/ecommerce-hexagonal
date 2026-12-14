# Registros de decisiones de arquitectura (ADR)

| ADR | Título | Estado |
|-----|--------|--------|
| [0001](0001-modulos-por-capa-y-paquetes-por-feature.md) | Módulos por capa y paquetes por feature | Aceptado |
| [0002](0002-protocolos-ejecutables-y-composition.md) | Módulos de protocolo como ejecutables, composition como librería de enlace | Aceptado |
| [0003](0003-comandos-y-consultas-sin-bus.md) | Comandos y consultas sin bus | Aceptado |
| [0004](0004-separacion-modelo-dominio-y-persistencia.md) | Separación del modelo de dominio y el de persistencia | Aceptado |
| [0005](0005-puertos-de-lectura-para-reportes-y-busqueda.md) | Puertos de lectura para reportes y búsqueda | Aceptado |
| [0006](0006-ausencia-null-optional-y-cero.md) | Ausencia: null, Optional y cero | Aceptado |
| [0007](0007-inyeccion-de-dependencias-por-puertos.md) | Inyección de dependencias a través de puertos | Aceptado |
| [0008](0008-contenedores-y-acceso-del-frontend-a-la-api.md) | Contenedores y acceso del frontend a la API | Aceptado |
| [0009](0009-auditoria-con-tabla-propia.md) | Auditoría con tabla propia a través de un puerto | Aceptado |
| [0010](0010-arquitectura-del-cliente-angular.md) | Arquitectura del cliente Angular | Aceptado |

Los registros nuevos parten de [la plantilla](plantilla.md).

- **Mientras el proyecto está en planeación** (antes de empezar la implementación), cualquier
  registro puede reescribirse, renumerarse o eliminarse, para que el conjunto se lea siempre
  como un diseño coherente.
- **Cuando empieza la implementación**, un registro aceptado ya no se reescribe: lo reemplaza
  un registro posterior, y del anterior solo cambia la línea de estado.
