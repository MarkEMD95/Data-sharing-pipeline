# Build stage
FROM maven:3.8.6-eclipse-temurin-17 AS build
WORKDIR /build

# Copy everything (parent pom + all modules)
COPY ../.. .

# Install shared libs into local Maven repo (container)
RUN mvn install -DskipTests -pl common-dtos -am
RUN mvn install -DskipTests -pl aggregation-service/aggregation-core -am

# Now package only this service
WORKDIR /build/aggregation-service/aggregation-serving
RUN mvn clean package -DskipTests

# Run stage
FROM eclipse-temurin:17-jdk
WORKDIR /app
COPY --from=build /build/aggregation-service/aggregation-serving/target/aggregation-serving-*.jar /app/aggregation-serving.jar
EXPOSE 8082
ENTRYPOINT ["java", "-jar", "aggregation-serving.jar"]
