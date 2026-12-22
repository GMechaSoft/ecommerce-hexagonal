# syntax=docker/dockerfile:1

# Build stage: compile the reactor and extract the executable jar into layers.
FROM eclipse-temurin:25-jdk-alpine AS build
# GNU wget instead of the BusyBox applet: mvnw downloads Maven with wget, and Maven
# Central answered the BusyBox client with HTTP 429 on GitHub-hosted runners.
RUN apk add --no-cache wget
WORKDIR /workspace
COPY . .
# Tests need Docker (Testcontainers), so they run in CI, not inside the image build.
RUN --mount=type=cache,target=/root/.m2 \
    ./mvnw -B -ntp package -DskipTests -pl http -am
RUN java -Djarmode=tools -jar http/target/http-*.jar \
    extract --layers --launcher --destination /extracted

# Runtime stage: JRE only, non-root user, one image layer per Spring Boot layer
# so a code change does not invalidate the dependency layers.
FROM eclipse-temurin:25-jre-alpine
RUN addgroup -S app && adduser -S app -G app
USER app
WORKDIR /app
COPY --from=build /extracted/dependencies/ ./
COPY --from=build /extracted/spring-boot-loader/ ./
COPY --from=build /extracted/snapshot-dependencies/ ./
COPY --from=build /extracted/application/ ./
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"
EXPOSE 8080
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
