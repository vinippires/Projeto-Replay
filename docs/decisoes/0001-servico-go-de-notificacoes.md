# ADR 0001 — Serviço Go de notificações

Status: aceita (Sprint 2)

## Contexto

Quando alguém publica um anúncio no Replay, os outros usuários da mesma cidade devem ser avisados. Enviar uma notificação é trabalho de E/S que espera por terceiros (um provedor de e-mail, por exemplo). É lento, pode falhar e se repete para cada destinatário. Ao mesmo tempo, o cadastro de anúncios precisa continuar rápido e disponível.

## Decisão

Criamos um serviço separado em Go, o `notificacoes`, com uma única responsabilidade: enviar a mesma mensagem a vários destinatários, de forma concorrente e respeitando um prazo.

- A API (Kotlin/Ktor) o chama por gRPC. O contrato fica em `protos/replay/notificacao/v1/notificacao.proto`, com o pacote versionado e todos os elementos comentados. O `buf lint` (regras `STANDARD` e `COMMENTS`) roda no CI.
- A chamada é feita em segundo plano, depois que o anúncio já foi salvo, sempre com prazo de 2 segundos. Os códigos `UNAVAILABLE`, `DEADLINE_EXCEEDED` e `INVALID_ARGUMENT` são tratados e registrados no log. A resposta da API não depende do resultado.
- O Go usa goroutines com um limite de concorrência, `context.Context` como primeiro parâmetro e interrompe os envios quando o prazo acaba. O domínio é Go puro, e os erros têm nome (`errors.Is`) e contexto (`%w`).
- O envio real é simulado (`enviador.Simulado`), com latência configurável. Endereços terminados em `@falha.com` falham de propósito, para demonstrar falhas parciais.

## Alternativas consideradas

- **Coroutines dentro da API.** Mais simples, mas os envios lentos e as quedas do provedor passam a consumir recursos da API, e o escalonamento e o deploy ficam acoplados.
- **Fila de mensagens (RabbitMQ, Kafka).** Garantiria entrega mesmo com o serviço fora do ar, mas é infraestrutura demais para o prazo e para o tamanho do projeto.
- **REST entre os serviços.** Funciona, mas perde o contrato tipado, a geração de código e os prazos nativos do gRPC.
- **Separar o CRUD em dois serviços.** Descartada. Dois serviços dividindo as mesmas tabelas deixariam de poder mudar de forma independente.

## O que aconteceria se ficasse dentro da API

Cada anúncio criado dispararia vários envios lentos dentro do mesmo processo. Uma lentidão ou queda do provedor de e-mail degradaria o cadastro de anúncios, e qualquer mudança nas notificações exigiria novo deploy da API inteira.

## Consequências

- Há um processo a mais para subir, monitorar e versionar (o contrato).
- A API tolera a falta do serviço: o anúncio é criado e a falha é só registrada. Isso é coberto por teste automatizado.
- Não há retentativa nem persistência. Se o serviço estiver fora do ar, a notificação daquele anúncio é perdida. Aceitamos isso por ser acessória. Uma fila seria a evolução natural.
- O serviço Go é avaliado rodando junto da API no `docker compose`.
