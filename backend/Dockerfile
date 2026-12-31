# Etapa 1: build (compila el proyecto)
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app

# Instala Maven directamente (no necesita mvnw)
RUN apk add --no-cache maven

# Copia los archivos del proyecto
COPY pom.xml .
COPY src ./src

# Compila y genera el JAR (sin correr tests)
RUN mvn clean package -DskipTests

# Separa el JAR en app.jar + lib/: la JVM no puede archivar clases de un JAR dentro de otro
RUN java -Djarmode=tools -jar target/*.jar extract --destination extraido \
 && mv extraido/*.jar extraido/app.jar

# Etapa 2: runtime
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /app/extraido ./

# Arranque de entrenamiento: levanta la app, guarda en app.jsa las clases ya procesadas y termina.
# Render gratuito da 0,1 de CPU, y cargar las clases era casi todo el tiempo de arranque.
# No usa la base ni datos reales: estos valores son de relleno y solo existen en este paso.
RUN DATABASE_URL=jdbc:postgresql://localhost:5432/entrenamiento \
    DATABASE_USER=entrenamiento DATABASE_PASSWORD=entrenamiento \
    JWT_SECRET=dmFsb3ItZGUtcmVsbGVuby1zb2xvLXBhcmEtZWwtZW50cmVuYW1pZW50bw== \
    java -XX:ArchiveClassesAtExit=app.jsa -Xlog:cds=off -Xlog:cds+dynamic=off \
      -Dspring.context.exit=onRefresh \
      -Dspring.flyway.enabled=false \
      -Dspring.jpa.hibernate.ddl-auto=none \
      -Dspring.jpa.properties.hibernate.boot.allow_jdbc_metadata_access=false \
      -Dspring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect \
      -jar app.jar \
 && test -s app.jsa

# La app corre sin privilegios y sus archivos siguen siendo de root: si alguien lograra ejecutar algo
# adentro, no podría cambiarlos
RUN adduser -D -H app
USER app

# En producción la conexión a la base va siempre cifrada. En local no, porque el PostgreSQL de desarrollo no tiene TLS
ENV DATABASE_SSLMODE=require

EXPOSE 8080
# TieredStopAtLevel=1: compila rápido en vez de optimizar a fondo, que con tan poca CPU demora el arranque
ENTRYPOINT ["java", "-XX:SharedArchiveFile=app.jsa", "-XX:TieredStopAtLevel=1", "-jar", "app.jar"]
