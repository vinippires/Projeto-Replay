# Contexto de build é a raiz do repositório (precisa enxergar protos/).
FROM golang:1.24-alpine AS build
COPY --from=bufbuild/buf:latest /usr/local/bin/buf /usr/local/bin/buf
WORKDIR /src
COPY protos ./protos
COPY services/notificacoes ./services/notificacoes
WORKDIR /src/services/notificacoes
RUN buf generate && go mod tidy && CGO_ENABLED=0 go build -o /out/notificacoes ./cmd/notificacoes

FROM alpine:3.21
COPY --from=build /out/notificacoes /app/notificacoes
EXPOSE 50051
USER nobody
ENTRYPOINT ["/app/notificacoes"]
