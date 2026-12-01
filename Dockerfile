# One Dockerfile for every service. Build with:
#   docker build --build-arg MODULE=complaint-service -t ftr/complaint-service .
FROM maven:3.9-eclipse-temurin-21 AS build
ARG MODULE
WORKDIR /src
COPY . .
RUN mvn -q -B -pl ${MODULE} -am package -DskipTests

# Debian-based JRE: the in-process ONNX embedding model in resolution-agents needs glibc.
FROM eclipse-temurin:21-jre
ARG MODULE
WORKDIR /app
COPY --from=build /src/${MODULE}/target/*.jar app.jar
USER 1000
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
