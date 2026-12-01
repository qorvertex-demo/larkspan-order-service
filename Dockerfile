# Build context is the PARENT directory, so the contracts repository is visible:
#   docker build -f order-service/Dockerfile -t larkspan/order-service .
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY contracts/proto contracts/proto
COPY order-service/pom.xml order-service/pom.xml
RUN mvn -B -f order-service/pom.xml dependency:go-offline -q
COPY order-service/src order-service/src
RUN mvn -B -f order-service/pom.xml package

FROM eclipse-temurin:21-jre
RUN useradd --system --uid 10001 app
USER app
COPY --from=build /src/order-service/target/order-service-*.jar /app/order-service.jar
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/order-service.jar"]
