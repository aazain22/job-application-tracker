# Two stages: build the jar with the full JDK, then run it on a smaller JRE-only image.

# ---- 1. Build ----
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

# Download dependencies first, in their own layer, so they are cached between builds
# when only the source code changes.
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline

COPY src/ src/
# Tests run locally / in CI; skipping them here keeps the free-tier build fast.
RUN ./mvnw -B -q package -DskipTests

# ---- 2. Run ----
FROM eclipse-temurin:21-jre
WORKDIR /app

# Don't run as root.
RUN useradd --system --uid 1001 spring
COPY --from=build /app/target/*.jar app.jar
USER spring

# Render tells the app which port to use through $PORT (see server.port in application.properties).
EXPOSE 8080

# Free tier has 512 MB RAM: let the JVM use at most 75% of it, and use the low-overhead
# serial garbage collector, which suits a single small CPU.
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC"
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
