FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY pom.xml .
COPY src ./src
RUN mvn -B -DskipTests package

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /workspace/target/smart-ev-charging-1.0.0.jar /app/app.jar

ENV PORT=80 \
    SPRING_DATASOURCE_URL="jdbc:h2:mem:smartev;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE" \
    SPRING_H2_CONSOLE_ENABLED=false \
    SMARTEV_REPORT_EXPORT_DIR=/tmp/reports

EXPOSE 80
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
