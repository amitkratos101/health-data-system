# ===================================================================
# Multi-stage Dockerfile for Health Data Management and Informatics System
# Build: docker build -t health-data-system .
# Run:   docker run -p 8080:8080 \
#          -e MYSQL_URL="jdbc:mysql://host.docker.internal:3306/health_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8" \
#          -e MYSQL_USERNAME=root -e MYSQL_PASSWORD=... -e GEMINI_API_KEY=... \
#          health-data-system
# ===================================================================

FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -B -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/health-data-system-1.0.0.jar app.jar
EXPOSE 8080
ENV JAVA_OPTS=""
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar"]
