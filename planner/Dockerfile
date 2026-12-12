# Build context is the repository root (the planner needs ../proto and ../web).
FROM maven:3.9.9-eclipse-temurin-21 AS dev
WORKDIR /src
COPY proto proto
COPY planner planner
WORKDIR /src/planner
RUN mvn -B -q -DskipTests compile

FROM dev AS build
RUN mvn -B -q -DskipTests package

FROM eclipse-temurin:21.0.5_11-jre-alpine AS runtime
WORKDIR /app
COPY --from=build /src/planner/target/planner.jar planner.jar
COPY web web
ENV WEB_DIR=file:/app/web/
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "planner.jar"]
