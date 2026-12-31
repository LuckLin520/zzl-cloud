FROM eclipse-temurin:25-jre-alpine

RUN ln -snf /usr/share/zoneinfo/Asia/Shanghai /etc/localtime
ARG JAR
COPY $JAR app.jar

ENTRYPOINT ["java", "-jar", "/app.jar"]