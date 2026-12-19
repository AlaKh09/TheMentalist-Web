ARG JAVA_RUNTIME=eclipse-temurin:17-jre
FROM ${JAVA_RUNTIME}
WORKDIR /app
COPY h2.jar /opt/test-db/h2.jar
COPY app.jar /app/app.jar
ENTRYPOINT ["java","-Dloader.path=/opt/test-db/","-cp","/app/app.jar","org.springframework.boot.loader.launch.PropertiesLauncher"]
