FROM eclipse-temurin:25-jdk AS build
WORKDIR /src
COPY gradlew settings.gradle.kts build.gradle.kts ./
COPY gradle gradle
COPY src/main src/main
# Tests need Docker, so they run before the image build with ./gradlew check.
RUN --mount=type=cache,target=/root/.gradle ./gradlew --no-daemon bootJar

FROM eclipse-temurin:25-jre
RUN useradd --system --uid 10001 monitor
WORKDIR /app
COPY --from=build /src/build/libs/tx-monitor-server-0.1.0.jar app.jar
USER monitor
EXPOSE 8090
# Each thread otherwise keeps its own pool of native memory, which nearly fills the 512 MB limit.
ENV MALLOC_ARENA_MAX=2
ENTRYPOINT ["java", "-jar", "app.jar"]
