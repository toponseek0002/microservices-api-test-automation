FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
COPY orders/pom.xml orders/pom.xml
COPY inventory/pom.xml inventory/pom.xml
ARG SERVICE
COPY orders/src orders/src
COPY inventory/src inventory/src
RUN mvn -B -pl ${SERVICE} -am package -DskipTests && cp ${SERVICE}/target/${SERVICE}-1.0.0.jar /app.jar
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /app.jar .
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/app.jar"]
