# --- Build: compile the Spring Boot jar ---
FROM maven:3.9.6-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
# the Maven cache is kept between builds, so dependencies are downloaded only once
# tests run in CI, not while building the image
RUN --mount=type=cache,target=/root/.m2 mvn -q -B package -DskipTests

# --- Run: small JRE image, non-root user ---
FROM eclipse-temurin:17-jre-alpine
RUN addgroup -S ticketflow && adduser -S -G ticketflow ticketflow \
 && mkdir -p /app/attachments && chown ticketflow:ticketflow /app/attachments
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
USER ticketflow
EXPOSE 8082
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
