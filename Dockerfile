FROM eclipse-temurin:17-jdk-alpine

WORKDIR /app

COPY target/ja-chat-1.0.jar app.jar

EXPOSE 1234

ENTRYPOINT ["java", "-jar", "app.jar", "server"]
