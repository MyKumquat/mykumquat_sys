FROM maven:3.9-eclipse-temurin-8 AS build

WORKDIR /workspace

COPY pom.xml .
RUN mvn -B -DskipTests dependency:go-offline

COPY src ./src
RUN mvn -B -DskipTests package

FROM eclipse-temurin:8-jre

WORKDIR /app

COPY --from=build /workspace/target/yxtyg-admin-1.0.0.jar app.jar

ENV JAVA_OPTS=""

EXPOSE 10010

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
