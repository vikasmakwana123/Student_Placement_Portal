FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /workspace
RUN echo '<settings><mirrors><mirror><id>google</id><mirrorOf>central</mirrorOf><url>https://maven-central.storage-download.googleapis.com/maven2/</url></mirror></mirrors></settings>' > /tmp/settings.xml
COPY pom.xml .
COPY src ./src
RUN mvn -B -s /tmp/settings.xml package

FROM eclipse-temurin:21-jre

WORKDIR /app
RUN useradd --system --uid 10001 spring
COPY --from=build /workspace/target/StudentPlacementPortalBackend-0.0.1-SNAPSHOT.jar /app/app.jar
USER 10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]