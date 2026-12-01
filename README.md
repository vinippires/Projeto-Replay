# Replay

O **Replay** é uma plataforma para colecionadores e entusiastas comprarem, venderem e trocarem CDs e DVDs usados com pessoas da mesma cidade.

Quem anuncia um disco cadastra título, artista, formato, estado de conservação e preço. Os outros usuários da mesma cidade são avisados do novo anúncio por um serviço de notificações separado.

## Equipe

- **Vinícius Daniel Pires Thome** — Matrícula 20230037303
- **Pedro Vitor de Oliveira Moura** — Matrícula 20230036093

**Coorte:** b, apresentações online

## Entregas

- **Sprint 0** — Vídeo: https://drive.google.com/file/d/11irgwcPDJ9cGOTLo1x2IQ1zPy8-ml4Hu/view?usp=sharing · Proposta: [docs/proposta.md](docs/proposta.md)
- **Sprint 1** — Vídeo: https://drive.google.com/file/d/1jHXerhGFnBM0f9DEbFxq6AOeTjAmySKe/view
- **Sprint 2** — Vídeo: https://drive.google.com/file/d/1-xeGvKEzH6CQs6am7cW-EUZaQeOa9p3T/view?usp=sharing
- **Backlog:** https://github.com/users/vinippires/projects/1/views/1

## Arquitetura

```mermaid
flowchart LR
    C["Cliente ou Swagger UI"] -->|REST| A["API Ktor (Kotlin)"]
    A -->|SQL| D[("PostgreSQL")]
    A -->|"gRPC, prazo de 2 s"| N["Serviço de notificações (Go)"]
```

| Peça | Tecnologia | Responsabilidade |
|---|---|---|
| `api-ktor/` | Kotlin, Ktor, Exposed, Flyway | CRUD de usuários e anúncios, validação, OpenAPI |
| `services/notificacoes/` | Go, gRPC | Enviar notificações a vários destinatários, com concorrência e prazo |
| `protos/` | Protocol Buffers, Buf | Contrato gRPC versionado (`replay.notificacao.v1`) |
| PostgreSQL 16 | Docker | Persistência, com migrações em `api-ktor/src/main/resources/db/migration` |

A API é organizada em camadas (`dominio`, `casosdeuso`, `adaptadores`), e um teste de arquitetura impede que o domínio dependa de framework, banco ou gRPC. As decisões estão em [docs/decisoes](docs/decisoes).

## No ar

SEÇÃO_NO_AR

## Pré-requisitos

Para rodar o sistema, apenas **Docker** com Docker Compose.

Para desenvolver e testar fora do Docker, use o [Mise](https://mise.jdx.dev), que instala Java 21, Go 1.24 e o Buf conforme o `mise.toml`.

## Como rodar

```bash
docker compose up --build
```

Na primeira vez o build leva alguns minutos. Ao final sobem três serviços, todos com health check.

| Serviço | Endereço |
|---|---|
| API | http://localhost:8080 |
| Swagger UI | http://localhost:8080/swagger/index.html |
| OpenAPI (JSON) | http://localhost:8080/api.json |
| Serviço Go (gRPC) | localhost:50051 |
| PostgreSQL | localhost:5432 |

Variáveis de ambiente (todas têm valor padrão para desenvolvimento).

| Variável | Serviço | Padrão |
|---|---|---|
| `DB_URL` | API | `jdbc:postgresql://localhost:5432/replay` |
| `DB_USER`, `DB_PASSWORD` | API e banco | `replay` |
| `NOTIFICACOES_ADDR` | API | `localhost:50051` (no Compose, `notificacoes:50051`) |
| `PORT` | API e serviço Go | `8080` e `50051` |
| `LATENCIA_ENVIO_MS` | Serviço Go | `200` |
| `CONCORRENCIA` | Serviço Go | `10` |

Para zerar o banco, rode `docker compose down -v`.

## Como testar

```bash
mise run lint    # buf lint nos contratos
mise run test    # testes do Go e do Kotlin
```

Sem o Mise, use Java 21 e Docker e rode `cd api-ktor && ./gradlew test`. Para o Go, rode `buf generate` em `services/notificacoes` e depois `go test ./...`.

| Suíte | O que cobre |
|---|---|
| Unitários do domínio (Kotlin) | Validação, regras dos casos de uso, notificação dos vizinhos e API funcionando com o notificador falhando |
| Integração com banco (Kotlin) | Repositórios contra um PostgreSQL real via Testcontainers, com as migrações Flyway, paginação, filtros e restrições |
| Arquitetura (ArchUnit) | O domínio e os casos de uso não dependem de Ktor, Exposed, JDBC nem gRPC |
| Cliente gRPC (Kotlin) | A API chamando um servidor em memória, com sucesso, serviço fora do ar, prazo estourado e entrada inválida |
| Go (`go test`) | Validação, falhas parciais, limite de concorrência e respeito ao prazo |

O CI (`.github/workflows/ci.yml`) roda `buf lint`, o build e todos os testes a cada push e pull request.

## Exemplos

Criar um usuário (`201 Created` e cabeçalho `Location`).

```bash
curl -i -X POST localhost:8080/usuarios -H 'Content-Type: application/json' \
  -d '{"nome":"Vinícius","email":"vini@email.com","cidade":"Natal"}'
```

Criar um anúncio. Os outros usuários de Natal são notificados em segundo plano.

```bash
curl -i -X POST localhost:8080/usuarios/1/anuncios -H 'Content-Type: application/json' \
  -d '{"titulo":"Abbey Road","artista":"The Beatles","formato":"CD","estado":"USADO","preco":42}'
```

Listar com filtro e paginação.

```bash
curl 'localhost:8080/anuncios?formato=CD&titulo=abbey&pagina=0&tamanho=10'
```

Um erro de validação volta como `application/problem+json`.

```bash
curl -i -X POST localhost:8080/usuarios -H 'Content-Type: application/json' -d '{"nome":"","email":"x","cidade":""}'
```

Chamar o serviço Go diretamente por gRPC.

```bash
docker run --rm --network host fullstorydev/grpcurl -plaintext \
  -d '{"destinatarios":["a@b.com","c@falha.com"],"assunto":"Novo CD","mensagem":"oi"}' \
  localhost:50051 replay.notificacao.v1.NotificacaoService/EnviarNotificacao
```

Resposta esperada: `"enviados": 1` e `"falhas": ["c@falha.com"]`.

Para ver a API funcionando sem o Go, rode `docker compose stop notificacoes` e crie outro anúncio. A API responde `201` normalmente e registra um aviso no log.

## Licença

Distribuído sob a licença MIT. Veja o arquivo [LICENSE](LICENSE).
