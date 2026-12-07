FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -B -ntp dependency:go-offline
COPY src src
RUN mvn -B -ntp -DskipTests package

FROM eclipse-temurin:21-jre-jammy
WORKDIR /app
COPY --from=build /build/target/arcade-api-1.0.0.jar arcade-api.jar
USER 10001:10001
EXPOSE 10000
ENV PORT=10000
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=55", "-jar", "/app/arcade-api.jar"]
