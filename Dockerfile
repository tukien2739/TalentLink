FROM eclipse-temurin:17-jdk-jammy AS build
WORKDIR /build
RUN apt-get update && apt-get install -y --no-install-recommends unzip && rm -rf /var/lib/apt/lists/*
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN set -eu; \
    for attempt in 1 2 3; do \
        if ./mvnw --version; then exit 0; fi; \
        if [ "$attempt" -lt 3 ]; then sleep "$((attempt * 5))"; fi; \
    done; \
    exit 1
COPY src/main/ src/main/
RUN ./mvnw --batch-mode --no-transfer-progress -Dmaven.test.skip=true package

FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
COPY --from=build /build/target/talentlink-0.0.1-SNAPSHOT.jar app.jar
RUN mkdir -p /app/uploads/certificates /app/uploads/company-logos && chown -R 10001:10001 /app/uploads
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
