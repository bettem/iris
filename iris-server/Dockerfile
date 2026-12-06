ARG JAVA_VERSION=25

FROM --platform=$BUILDPLATFORM eclipse-temurin:${JAVA_VERSION}-jre AS layers
WORKDIR /build
ARG JAR_FILE=target/iris-server-*.jar
COPY ${JAR_FILE} app.jar
RUN java -Djarmode=tools -jar app.jar extract --layers --launcher --destination layers \
 && mkdir data

FROM eclipse-temurin:${JAVA_VERSION}-jre
WORKDIR /app
COPY --from=layers /build/layers/dependencies/ ./
COPY --from=layers /build/layers/spring-boot-loader/ ./
COPY --from=layers /build/layers/snapshot-dependencies/ ./
COPY --from=layers /build/layers/application/ ./
COPY --from=layers --chown=1000:1000 /build/data /data

ENV IRIS_DB_ENGINE=sqlite \
    IRIS_DATA_DIR=/data \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"

# The SQLite / H2 database files
VOLUME /data
EXPOSE 8080

# Non-root
USER 1000:1000
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
