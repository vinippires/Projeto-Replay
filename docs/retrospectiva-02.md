# Retrospectiva final — Sprint 2

Dados de 30/11/2026. As fontes e os comandos estão em [`metricas-02.md`](metricas-02.md).

## As ações da retrospectiva 01

Não existe `docs/retrospectiva-01.md` no repositório. Até 30/11 a pasta `docs/` continha só `proposta.md`. Portanto **não há ações a conferir**, e nenhuma delas pode ser apresentada como cumprida.

Consequência. O grupo não tinha ações registradas para checar, o que anula o ciclo de melhoria entre as sprints. A ação 3 abaixo trata disso.

## A evolução do processo, com dados

| Aspecto | Sprint 1 (até 16/10) | Sprint 2 (até 30/11) |
|---|---|---|
| Testes no CI | Nenhum. O CI rodava `build -x test`. | Lint do contrato (`buf lint`), build e 26 testes Kotlin e os testes do Go |
| CI como portão | Não. O PR #6 foi mesclado 12 s após aberto, antes de o CI terminar (1 min 30 s). | Proteção da `main` ligada, com um PR de prova bloqueado: LINK_PR_PROVA |
| Revisões nos PRs | 0 de 1 PR mesclado | PR #7 REVISOES_PR7 |
| Integrações na `main` | 11 implantações, 9 delas em 2 dias | O PR #7 é o primeiro merge depois de 44 dias |
| Falhas do CI na `main` | 2 de 13 pushes, ambas em 16/09, resolvidas em 10 min 39 s | Sem falhas |
| Colaboração (commits) | Vinícius 21 de 28, Pedro 7 de 28 (25%) | Ver ação 2 |

O número que mais mudou foi o do CI. Na Sprint 1 ele existia, mas não decidia nada. Agora ele roda os testes e bloqueia o merge, e a proteção da branch está comprovada por um PR que quebra um teste de propósito.

## O uso de IA

O registro em [`uso-de-ia.md`](uso-de-ia.md) foi escrito de forma retroativa. A IA ajudou a montar rapidamente a estrutura do código e os 26 testes, que passaram quando o grupo os executou. Atrapalhou quando entregou código sem compilar e com instruções que assumiam ferramentas ausentes, o que custou várias rodadas de correção de ambiente. Faríamos diferente mantendo o registro durante a sprint e exigindo a revisão, por outro integrante, do código gerado.

## Fatos, causas e ações

### Fatos

1. O PR #6 foi mesclado sem revisão e antes do CI terminar. Nenhum PR tem revisão registrada até o fechamento dos dados.
2. 9 das 11 semanas do período ficaram sem nenhuma integração. A maior pausa foi de 44 dias, de 17/10 a 30/11.
3. Pedro fez 7 dos 28 commits (25%), todos de documentação. Nenhum PR integrado até 30/11 é de autoria dele.
4. Não há retrospectiva 01 nem registro de uso de IA feitos durante as sprints.

### Causas

- Antes desta sprint a `main` não tinha proteção, então nada obrigava a esperar o CI nem a pedir revisão.
- As integrações se concentram nas datas de entrega (16/09, 15/10 e 30/11), o que indica trabalho em picos, e não em fluxo contínuo.
- Os registros do processo (retrospectiva e uso de IA) não faziam parte da definição de pronto de nenhuma sprint, então ficaram para depois.

### Ações para o próximo projeto

1. **Revisão obrigatória de PR por outro integrante.** A proteção da `main` com PR e CI obrigatórios já está ligada. Meta: 100% dos PRs mesclados com pelo menos 1 revisão. Responsáveis: os dois integrantes. Prazo: desde o primeiro PR do próximo projeto.
2. **PRs pequenos e integração semanal, com os dois integrantes entregando.** Cada integrante abre pelo menos 1 PR por sprint, e cada PR vive no máximo 1 dia. Meta: pelo menos 1 implantação por semana em 80% das semanas (hoje, 2 de 11). Responsáveis: os dois integrantes. Prazo: primeira semana do próximo projeto.
3. **Retrospectiva e registro de uso de IA na definição de pronto.** O PR de fim de sprint só é mesclado se `docs/retrospectiva-NN.md` e `docs/uso-de-ia.md` estiverem atualizados. Meta: 1 retrospectiva por sprint, com as ações da anterior conferidas. Responsáveis: os dois integrantes. Prazo: fim da primeira sprint do próximo projeto.
