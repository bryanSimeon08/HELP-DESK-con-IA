# Imagen del backend (Spring Boot). Ver docker-compose.yml en la raíz del repositorio.

# ---------- 1. Compilación ----------
FROM eclipse-temurin:17-jdk AS compilacion
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
# En Windows el wrapper puede llegar con saltos de línea CRLF.
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw
COPY src src
# La caché de Maven sobrevive entre compilaciones (BuildKit). Las pruebas corren en CI, no aquí.
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -q package -DskipTests && cp target/*.jar app.jar

# ---------- 2. Ejecución ----------
FROM eclipse-temurin:17-jre
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system app && useradd --system --gid app --home-dir /app app \
    && mkdir -p /app/adjuntos && chown -R app:app /app
WORKDIR /app
COPY --from=compilacion --chown=app:app /app/app.jar app.jar
# Nunca como root.
USER app
ENV STORAGE_DIR=/app/adjuntos
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
    CMD curl -fsS http://127.0.0.1:8080/actuator/health || exit 1
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-XX:+ExitOnOutOfMemoryError", "-jar", "/app/app.jar"]
