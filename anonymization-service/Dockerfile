# Build stage
FROM maven:3.8.6-eclipse-temurin-17 AS build
WORKDIR /build

# Copy everything (including parent pom and all modules)
COPY ../.. .

# Install common modules into local Maven repo
RUN mvn install -DskipTests -pl common-dtos -am

# Now package only this service
WORKDIR /build/anonymization-service
RUN mvn clean package -DskipTests

# Run stage
FROM eclipse-temurin:17-jdk
WORKDIR /app
COPY --from=build /build/anonymization-service/target/anonymization-service-*.jar /app/anonymization-service.jar
EXPOSE 8083
ENTRYPOINT ["java", "-jar", "anonymization-service.jar"]
