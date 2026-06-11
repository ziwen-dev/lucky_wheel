# syntax=docker/dockerfile:1

FROM maven:3.9-eclipse-temurin-8 AS builder
WORKDIR /build
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

FROM eclipse-temurin:8-jre-jammy
WORKDIR /app

RUN groupadd -r app && useradd -r -g app app \
    && mkdir -p /app/uploads /app/logs \
    && chown -R app:app /app

COPY --from=builder /build/target/lucky-wheel-1.0.0.jar /app/app.jar

USER app
EXPOSE 8080

VOLUME ["/app/uploads"]

ENV JAVA_OPTS="-Xms256m -Xmx512m -Dfile.encoding=UTF-8"

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar"]
