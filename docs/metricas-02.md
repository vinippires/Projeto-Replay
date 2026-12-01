# Métricas DORA — Sprint 2

Dados coletados em 30/11/2026 (por volta das 20h20 UTC), no repositório `vinippires/Projeto-Replay`. Todos os horários estão em UTC, como o GitHub os devolve.

## O que é uma implantação neste projeto

O Replay ainda não roda em uma plataforma de nuvem. Por isso **contamos como implantação cada push na branch `main` cujo CI terminou com sucesso**. Um push com CI vermelho é uma mudança que falhou. Essa escolha vale para todas as métricas abaixo.

Limitação geral. O CI verde mostra que o código compila e passa nos testes, não que ele funcionou para um usuário real. As métricas descrevem o processo de integração, e não a operação em produção.

## 1. Frequência de implantação

Definição: número de pushes na `main` com CI verde, por semana (semanas começando na segunda-feira).

Comando.

```bash
gh run list --workflow "CI Pipeline - Replay" --branch main --event push --limit 100 \
  --json conclusion,createdAt --jq '.[] | select(.conclusion=="success") | .createdAt[0:10]' | sort | uniq -c
```

Resultado: 4 em 2026-09-16, 5 em 2026-09-17, 1 em 2026-10-15 e 1 em 2026-10-17. Total de **11 implantações em 76 dias** (16/09 a 30/11), o que dá média de 1,0 por semana e **mediana de 0**.

| Semana (segunda-feira) | Implantações |
|---|---|
| 14/09 | 9 |
| 21/09, 28/09, 05/10 | 0 |
| 12/10 | 2 |
| 19/10, 26/10, 02/11, 09/11, 16/11, 23/11 | 0 |

Distribuição dos intervalos entre implantações consecutivas.

| Intervalo | Duração |
|---|---|
| Entre as 9 primeiras (16/09 22h55 a 17/09 01h22) | 2 h 27 min no total |
| Da nona (17/09) para a décima (15/10) | 28 dias e 19 h |
| Da décima (15/10) para a décima primeira (17/10) | 1 dia e 3 h |
| Da décima primeira (17/10) até a coleta (30/11) | 44 dias, ainda aberto |

Interpretação. A média de 1 por semana esconde o padrão real. Nove das onze implantações aconteceram em menos de 2 h 30 min, nos dois dias em que o pipeline foi montado. Em 9 das 11 semanas não houve nenhuma. As integrações se concentram perto das entregas (16/09, 15/10 e 30/11). Isso é entrega em picos, e não entrega contínua. A métrica não diz o tamanho nem o valor de cada mudança.

## 2. Tempo de espera da mudança

Definição: do primeiro commit do pull request até o merge na `main`.

Comando.

```bash
gh pr view 6 --json commits,createdAt,mergedAt \
  --jq '{primeiro_commit: .commits[0].committedDate, aberto: .createdAt, merge: .mergedAt}'
```

| Item | Primeiro commit | PR aberto | Merge | Tempo de espera |
|---|---|---|---|---|
| PR #6, CRUD de usuários e anúncios | 15/10 20:51:17 | 15/10 21:06:10 | 15/10 21:06:22 | **15 min 05 s** |

Do primeiro commit até o CI verde na `main` (fim da execução de 21:07:58) foram **16 min 41 s**.

Limitações. Só há um PR mesclado, então não existe distribuição. Os quatro commits do PR têm o mesmo horário (20:51:17), porque foram criados de uma vez, então o tempo real de desenvolvimento é muito maior do que o medido. O PR #7 (serviço Go) estava aberto, com CI verde, e ficou fora da conta. Basta repetir o comando com o número 7 depois do merge.

Interpretação. O número é baixo porque o PR foi aberto e mesclado em 12 segundos, sem revisão (0 revisões) e antes de o CI terminar (a execução do PR foi de 21:06:15 a 21:07:45). A métrica não mostra uma integração rápida e saudável. Mostra que não havia espera nenhuma, nem pela revisão, nem pelo CI.

## 3. Taxa de falha de mudança

Definição: pushes na `main` com CI vermelho, divididos pelo total de pushes na `main`.

Comando.

```bash
gh run list --workflow "CI Pipeline - Replay" --branch main --event push --limit 100 \
  --json conclusion --jq '[.[].conclusion] | group_by(.) | map({(.[0]): length}) | add'
```

Resultado: `{"failure":2,"success":11}`, ou seja, **2 de 13 pushes, 15,4%**.

Interpretação. As duas falhas foram em 16/09 às 22h46 e 22h50, nos primeiros minutos de vida do pipeline. Depois disso há 11 execuções seguidas sem falha. A taxa reflete o aprendizado de configurar o CI, e não a qualidade do código ao longo do tempo. Pelo mesmo motivo, ela não diz nada sobre falhas fora do CI, como um bug que passou nos testes.

## 4. Tempo de recuperação

Definição: do início do primeiro CI vermelho até o fim do primeiro CI verde seguinte.

Comando.

```bash
gh run list --workflow "CI Pipeline - Replay" --branch main --event push --limit 100 \
  --json conclusion,createdAt,updatedAt --jq 'reverse | .[] | [.createdAt,.updatedAt,.conclusion] | @tsv'
```

Resultado: a falha começou em 16/09 às 22:46:05, houve uma segunda falha às 22:50:23, e o primeiro verde terminou às 22:56:44. **Tempo de recuperação de 10 min 39 s**, com um único incidente (n = 1).

Interpretação. Um incidente não permite falar em média nem em distribuição. O dado mostra só que, quando o CI quebrou, o grupo o consertou em minutos, no mesmo dia, em duas tentativas.

## Resumo

| Métrica | Valor | Confiança |
|---|---|---|
| Frequência de implantação | 11 em 76 dias, mediana de 0 por semana | Média engana, a distribuição é em picos |
| Tempo de espera da mudança | 15 min 05 s (n = 1) | Baixa, sem revisão e sem espera pelo CI |
| Taxa de falha de mudança | 15,4% (2 de 13) | Dominada pela configuração inicial do CI |
| Tempo de recuperação | 10 min 39 s (n = 1) | Um único incidente |

Para repetir as métricas depois dos merges desta sprint, rodem de novo os comandos acima. Um PR de prova que quebra um teste está registrado como evidência da proteção da `main` (ver `docs/retrospectiva-02.md`).
