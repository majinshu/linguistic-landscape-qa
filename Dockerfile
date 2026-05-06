FROM eclipse-temurin:17-jdk-jammy AS build

WORKDIR /app

COPY pom.xml .
COPY src ./src

RUN apt-get update && apt-get install -y maven && \
    mvn clean package -DskipTests

FROM eclipse-temurin:17-jre-jammy

WORKDIR /app

COPY --from=build /app/target/retrieval-tool-1.0.0.jar app.jar

ARG PORT=8082
EXPOSE $PORT

ENTRYPOINT ["java", "-jar", "app.jar"]