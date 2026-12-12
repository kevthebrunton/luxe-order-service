# Stage 1: Build
FROM maven:3.9-eclipse-temurin-17 AS build

WORKDIR /app

COPY pom.xml .
COPY src ./src

RUN mvn -B -DskipTests package


# Stage 2: Runtime
FROM eclipse-temurin:17-jre-alpine

# Update Alpine Linux security packages
RUN apk update && apk upgrade --no-cache

# Create non-root user
RUN addgroup -S app && adduser -S app -G app

WORKDIR /app

COPY --from=build /app/target/order-service-1.0.0.jar app.jar

# Run as non-root user
USER app

EXPOSE 8081

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]