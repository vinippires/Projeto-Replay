# Registro de uso de IA

Este registro foi escrito em 30/11/2026, a partir do histórico das conversas com o Claude (Anthropic). Ele não foi mantido durante a Sprint 1, e isso é uma falha de processo que a retrospectiva também registra. As informações abaixo vêm das conversas, e não da memória do grupo.

## Sprint 1 (15 a 16/10)

O que foi pedido. A partir do guia da sprint e da proposta, o Claude ajudou no desenvolvimento do CRUD de usuários e anúncios em Kotlin e Ktor, com migrações Flyway, repositórios Exposed, camadas, erros em problem details, OpenAPI e Docker Compose.

Onde ajudou. Entregou a estrutura parcial de camadas e as migrações de uma vez, e as respostas aos testes manuais com `curl` bateram com o esperado (201, 400, 404 e 409).

Onde atrapalhou. O código foi entregue sem ter sido compilado. Em seguida apareceram três problemas de ambiente que levaram várias rodadas de correção: o plugin `io.ktor.plugin` não funcionava com o Gradle 9 do projeto, o Gradle 8.13 não aceitava o Java 25 do Codespace, e a rede bridge do Docker no Codespace impedia a API de falar com o banco.

## Sprint 2 (30/11)

O que foi pedido. A partir dos guias das duas matérias, o Claude gerou o serviço Go de notificações, o contrato Protobuf, o cliente gRPC na API, a suíte de testes (26 em Kotlin e os do Go), o CI, o `docker-compose.yml`, o README, a ADR e esta documentação.

Onde ajudou. O grupo executou o `mise run test` e todos os 26 testes Kotlin passaram, incluindo os de banco real com Testcontainers, os de arquitetura e os de gRPC. Também foi verificada a chamada gRPC real com `grpcurl`, e a API continuou respondendo `201` com o serviço Go parado.

Onde atrapalhou. As instruções assumiram o `mise` instalado, e ele não estava. A primeira execução dos testes mostrou `up-to-date` em 1 segundo, e foi preciso forçar a execução para confirmar os números. Os passos para provar a proteção da `main` foram dados em um bloco só e acabaram executados antes do merge, o que criou uma branch vazia duas vezes. Os números das métricas só puderam ser escritos depois de o grupo colar a saída dos comandos, porque a IA não acessa o repositório.

## O que o grupo faria diferente

- Manter este registro durante a sprint, uma linha por uso, e não escrevê-lo no fim.
- Pedir à IA passos pequenos, cada um verificável, antes de pedir o próximo.
- Compilar e rodar o que a IA gera antes de commitar, e abrir o PR para que o outro integrante leia e aprove o código gerado.
- Dizer na descrição do PR quais partes foram geradas com IA.
