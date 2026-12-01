FROM eclipse-temurin:21-jre
USER root
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY target/event-agency-backend-1.0.0.jar app.jar
ENTRYPOINT ["java","-jar","/app/app.jar"]
