# Contexto de build é a raiz do repositório (precisa enxergar protos/).
FROM gradle:8.13-jdk21 AS build
WORKDIR /app
COPY protos ./protos
COPY api-ktor ./api-ktor
WORKDIR /app/api-ktor
RUN gradle installDist --no-daemon

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/api-ktor/build/install/replay-api /app
EXPOSE 8080
CMD ["/app/bin/replay-api"]
