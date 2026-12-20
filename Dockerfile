FROM eclipse-temurin:25-jdk AS build
ARG MODULE
WORKDIR /src
COPY . .
RUN --mount=type=cache,target=/root/.gradle,sharing=locked \
    ./gradlew --no-daemon ":${MODULE}:bootJar" \
    && cp "$(ls ${MODULE}/build/libs/*.jar | grep -v -- '-plain.jar')" /src/app.jar

FROM eclipse-temurin:25-jre
COPY --from=build /src/app.jar /app.jar
ENTRYPOINT ["java", "-jar", "/app.jar"]
