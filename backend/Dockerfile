# Etapa 1: compila el jar con Maven Wrapper (sin tests: ya los ejecuta la CI)
FROM eclipse-temurin:25.0.5.1_2-jdk-noble AS build
WORKDIR /build
COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY src src
# La caché de Maven evita descargar todas las dependencias en cada construcción
RUN --mount=type=cache,target=/root/.m2 sh ./mvnw -B -DskipTests package && mv target/yoofinans-*.jar app.jar

# Etapa 2: imagen final solo con el JRE y el jar; la misma sirve para el backend y para el Job de ingestión
FROM eclipse-temurin:25.0.5.1_2-jre-noble
WORKDIR /app
# Usuario sin privilegios para no ejecutar la aplicación como root
RUN useradd --system --uid 10001 appuser
COPY --from=build /build/app.jar app.jar
USER appuser
# El perfil (por ejemplo ingestion) llega por la variable SPRING_PROFILES_ACTIVE; el límite de memoria de la JVM se adapta al contenedor
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=70", "-jar", "/app/app.jar"]