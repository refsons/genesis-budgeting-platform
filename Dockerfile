FROM eclipse-temurin:21-jre-jammy
WORKDIR /app
RUN groupadd -r genesis && useradd -r -g genesis genesis
USER genesis
COPY target/budgeting-platform-0.1.0-SNAPSHOT.jar app.jar
EXPOSE 8200
ENTRYPOINT ["java", "-jar", "app.jar"]
