FROM maven:3.9.9-eclipse-temurin-11 AS builder
WORKDIR /app

COPY pom.xml ./
COPY src ./src
RUN mvn -q -DskipTests package

FROM eclipse-temurin:11-jre
WORKDIR /app

COPY --from=builder /app/target/bulk-email-1.0-SNAPSHOT.jar /app/bulk-email.jar
COPY resume.pdf /app/resume.pdf
COPY emails.csv /app/emails.csv

ENTRYPOINT ["java", "-jar", "/app/bulk-email.jar"]
CMD ["emails.csv"]
