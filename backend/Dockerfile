FROM maven:3.9.6-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
RUN mvn clean package -DskipTests

FROM mcr.microsoft.com/playwright/java:v1.43.0-jammy
WORKDIR /app
COPY --from=build /app/target/cyberpatrol-ai-1.0.0.jar app.jar
RUN mkdir -p /app/screenshots /app/reports
EXPOSE 8080
ENTRYPOINT ["java", "-XX:+UseSerialGC", "-Xms96m", "-Xmx220m", "-XX:MaxMetaspaceSize=112m", "-jar", "app.jar"]
