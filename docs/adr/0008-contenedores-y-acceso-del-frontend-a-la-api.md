# 0008. Contenedores y acceso del frontend a la API

- Estado: Aceptado
- Fecha: 2026-12-12

## Contexto

El enunciado valora los contenedores. Quien evalúe la prueba debe poder levantar la base de
datos, el backend y el frontend con un solo comando, sin instalar Java ni Node.

En el navegador, el frontend y la API pueden servirse desde el mismo origen o desde orígenes
distintos. Con orígenes distintos, el backend tiene que habilitar CORS para el origen del
frontend.

## Decisión

### Imágenes

- **Backend: `backend/Dockerfile` multi-stage.**
  - La etapa de construcción (`eclipse-temurin:21-jdk-alpine`) ejecuta
    `./mvnw package -DskipTests -pl http -am` y extrae el jar en capas con
    `-Djarmode=tools ... extract --layers --launcher`.
  - Las pruebas no se ejecutan dentro de la imagen, porque necesitan Docker (Testcontainers);
    las ejecuta el CI.
  - La etapa de ejecución (`eclipse-temurin:21-jre-alpine`) copia cada capa de Spring Boot en
    una capa de imagen distinta (dependencias, loader, snapshots, aplicación). Un cambio de
    código solo reconstruye la última.
  - La aplicación se ejecuta con un usuario sin privilegios y con
    `-XX:MaxRAMPercentage=75` para respetar el límite de memoria del contenedor.
- **Frontend: `frontend/Dockerfile` multi-stage.**
  - `node:24-alpine` ejecuta `npm ci` y `npm run build`.
  - `nginx:1.30-alpine` sirve el resultado y reenvía `/api` al backend.
- **`compose.yaml` en la raíz** con `db` (`postgres:18-alpine`), `backend` y `frontend`.
  - Las credenciales vienen de `.env`, que no se versiona; `.env.example` es la plantilla.
    Compose falla con un mensaje claro si falta una variable obligatoria.
  - El backend espera a que la base de datos pase su *healthcheck* (`pg_isready`).
  - Solo se publica el puerto del frontend (`FRONTEND_PORT`, 8090 por defecto). El backend y
    la base de datos no son accesibles desde el host.

### Un solo origen: nginx como proxy de `/api`

- **La API vive bajo el prefijo `/api` en el propio backend.** El proxy reenvía la ruta sin
  modificarla, así que las mismas URL funcionan con proxy y sin él.
- **nginx reenvía `/api/` al backend** (`BACKEND_URL`, `http://backend:8080` por defecto).
  - La configuración es una plantilla que la imagen de nginx procesa con `envsubst` al
    arrancar, así que el destino se cambia sin reconstruir la imagen.
  - Cualquier otra ruta cae en `index.html`, para que el enrutador de Angular la resuelva.
- **En desarrollo, `ng serve` hace lo mismo** con `frontend/proxy.conf.json`: `/api` va a
  `http://localhost:8080`.
- El frontend llama a la API con rutas relativas (`/api/...`). El navegador ve un único origen,
  así que no hace falta CORS.

### Camino documentado para separar frontend y backend

Si más adelante el frontend y el backend se despliegan en orígenes distintos (por ejemplo, el
frontend en un CDN), el cambio queda acotado a tres puntos:

1. **Frontend:** la URL base de la API sale de la configuración por entorno de Angular, no de
   rutas fijas en los servicios. Con proxy vale `/api`; separado, la URL absoluta del backend.
2. **Backend:** la configuración de Spring Security lee los orígenes permitidos de una
   propiedad (`app.cors.allowed-origins`, vacía por defecto). Vacía, no se registra ninguna
   regla CORS y el navegador bloquea las peticiones de otros orígenes, como ahora. Con valor,
   se permiten esos orígenes con los métodos y cabeceras de la API, incluida
   `Authorization`.
3. **Contenedores:** se publica el puerto del backend, o cada parte se despliega por separado.
   nginx sigue sirviendo el frontend y deja de necesitar el bloque `/api/`.

Los puntos 1 y 2 se implementan con la primera feature que los necesita: la URL base, con el
primer servicio HTTP del frontend; la propiedad CORS, con la configuración de seguridad de
`identity`. Así, pasar a orígenes separados solo requiere configuración, no código.

## Alternativas consideradas

- **Buildpacks (`spring-boot:build-image`) o Jib:** no requieren Dockerfile y generan
  imágenes optimizadas, pero son opacos y no dejan un archivo que revisar ni explicar.
- **CORS como único mecanismo:** funciona, pero obliga a configurar orígenes en cada entorno
  y añade peticiones *preflight*. Queda como camino documentado, no como opción por defecto.
- **Que el proxy quite el prefijo `/api`:** las URL del backend cambiarían según hubiera proxy
  o no, y romperían el paso a orígenes separados.
- **`eclipse-temurin` en Ubuntu o `amazoncorretto`:** imágenes más pesadas, y Corretto no
  publica una imagen oficial solo con el JRE.

## Consecuencias

- `cp .env.example .env && docker compose up --build` levanta todo; la aplicación queda en
  `http://localhost:8090`.
- La imagen del backend no garantiza que las pruebas pasen; lo garantiza el CI.
- Los controladores se mapean bajo `/api`.
- Mientras no exista la configuración de seguridad de `identity`, Spring Security protege toda
  la API con su configuración por defecto (401 con autenticación básica).
- El backend no tiene *healthcheck* en compose todavía: `/actuator/health` debe ser público
  primero, y eso se decide con la configuración de seguridad.
