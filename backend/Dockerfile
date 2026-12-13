FROM maven:3.9-eclipse-temurin-17-alpine AS build
WORKDIR /workspace
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline
COPY src src
RUN ./mvnw -B -q clean package

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
RUN addgroup -S apiforge && adduser -S apiforge -G apiforge
COPY --from=build /workspace/target/backend-0.0.1-SNAPSHOT.jar app.jar
USER apiforge
EXPOSE 8080 10000
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
