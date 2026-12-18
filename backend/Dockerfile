# ---------------------------------------------------------------
# Backend EduManager (Spring Boot) : image en deux étapes
#  1. compilation avec Maven et le JDK 21
#  2. exécution avec un simple JRE 21 (image plus légère, sans les outils de compilation)
# ---------------------------------------------------------------
FROM maven:3.9-eclipse-temurin-21 AS compilation
WORKDIR /app
# Dépendances d'abord : cette couche reste en cache tant que pom.xml ne change pas
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
# L'application ne tourne pas en root
RUN useradd --system --uid 10001 edumanager
COPY --from=compilation /app/target/*.jar app.jar
USER edumanager
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
