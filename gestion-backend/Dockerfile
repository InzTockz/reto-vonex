# Etapa 1: compila el jar. Las herramientas de compilación (JDK, Maven) no llegan a la imagen final.
FROM maven:3.9-eclipse-temurin-21 AS compilacion
WORKDIR /compilacion

# Primero solo el pom: mientras no cambien las dependencias, Docker reutiliza esta capa y no las vuelve a descargar.
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
# Los tests se ejecutan fuera de la imagen (./mvnw test): necesitan Docker para Testcontainers.
RUN mvn -B -q package -DskipTests

# Etapa 2: solo el JRE y el jar.
FROM eclipse-temurin:21-jre

# Usuario sin privilegios: si alguien explotara la aplicación, no sería root dentro del contenedor.
# La carpeta de fotos se crea con ese dueño para que el volumen montado en ella herede los permisos.
RUN useradd --system --no-create-home gestion \
    && mkdir -p /app/fotos \
    && chown gestion:gestion /app/fotos

WORKDIR /app
COPY --from=compilacion /compilacion/target/*.jar app.jar

USER gestion
ENV FOTOS_DIR=/app/fotos
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
