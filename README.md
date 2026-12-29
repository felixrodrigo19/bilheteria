# Bilheteria

[![CI](https://github.com/felixrodrigo19/bilheteria/actions/workflows/ci.yml/badge.svg)](https://github.com/felixrodrigo19/bilheteria/actions/workflows/ci.yml)

Sistema de reserva de ingressos em Java e Spring Boot, feito para estudar problemas reais de uma bilheteria: dois compradores no mesmo assento, pagamento que falha no meio e mensagem duplicada.

> **Em construção.** Hoje funciona a busca de eventos. Reserva, pagamento e notificação estão no [roadmap](#roadmap).

## O que já funciona

- Busca de eventos por texto, local e data, com paginação e ordenação
- Schema do domínio versionado com Flyway: sessões, lotes, assentos, reservas e ingressos
- Catálogo de exemplo gerado na primeira subida
- CI com build e testes, incluindo a subida da aplicação com Testcontainers

## Busca de eventos

`GET /api/v1/events?q=opera` encontra "Ópera". A consulta combina dois recursos do PostgreSQL:

| Recurso | O que resolve |
|---|---|
| Full-text search em português, com `unaccent` | Variações da palavra, prefixos, acentos e relevância |
| Trigramas (`pg_trgm`) | Trechos no meio da palavra, que o full-text não encontra |

Cada recurso tem o próprio índice GIN. Sem `sort`, uma busca com texto ordena por relevância.

**Por que não Elasticsearch?** Para buscar em nome e descrição, o PostgreSQL resolve sem outro serviço para operar nem dados para sincronizar. Como o objetivo do projeto é aprender, também interessa descobrir onde essa escolha deixa de servir. Eu a revisaria se:

- a latência continuasse alta sob carga, mesmo com os índices ajustados;
- a busca precisasse de facetas, sinônimos ou tolerância a erros de digitação;
- a busca disputasse recursos do banco com a venda de ingressos.

Uma possível continuação, fora do escopo atual, é fazer essa troca e sincronizar os dados por CDC.

## Arquitetura

Linha cheia: existe hoje. Linha tracejada: planejado.

```mermaid
flowchart LR
    cliente([Cliente]) --> reserva[reserva-service]
    reserva --> db[(PostgreSQL)]
    reserva -.-> cache[(Valkey)]
    reserva <-.-> kafka{{Kafka}}
    kafka <-.-> pagamento[pagamento-service]
    kafka -.-> notificacao[notificacao-service]
    pagamento -.-> gateway[Gateway fake]
    classDef planejado stroke-dasharray: 5 5
    class cache,kafka,pagamento,notificacao,gateway planejado
```

O `reserva-service` separa `domain`, `application` e `adapters`. Um teste com ArchUnit impede que domínio e aplicação dependam do Spring Data.

O código está em inglês e o banco, em português. É intencional: o banco usa a língua do negócio, com termos como meia, lote e cortesia, e as entidades JPA fazem a tradução.

## Stack

| Situação | Tecnologias |
|---|---|
| Em uso | Java 25, Spring Boot 4.1, PostgreSQL 18, Flyway, springdoc, Testcontainers, ArchUnit, Docker, GitHub Actions |
| Preparado para as próximas fases | Kafka e Valkey já sobem no Compose, mas nenhuma funcionalidade os usa ainda |

## Como rodar

### Com Docker Compose

Requer apenas o Docker.

1. Copie o arquivo de ambiente:

   ```bash
   cp reserva-service/.env.example reserva-service/.env
   ```

2. Preencha `POSTGRES_PASSWORD` em `reserva-service/.env`. O PostgreSQL não sobe sem senha.
3. Suba tudo:

   ```bash
   docker compose up --build
   ```

4. Teste a busca:

   ```bash
   curl "http://localhost:8080/api/v1/events?q=opera&size=5"
   ```

A documentação interativa fica em <http://localhost:8080/api/swagger-ui/index.html>.

`SEED_SCALE` define o tamanho do catálogo e só vale na criação do banco. O exemplo usa `0.01`; `1.0` gera cerca de 10 milhões de linhas. Para gerar de novo, `docker compose down -v` **apaga o banco local**.

### Pela IDE

Requer JDK 25 e Docker. Execute `TestReservaServiceApplication`, na pasta de testes: ela sobe PostgreSQL, Kafka e Valkey com Testcontainers. Defina `SEED_SCALE=0.01` na configuração de execução; sem isso, o padrão é `1.0`.

Nesse modo, a API responde em `http://localhost:8081/api`.

## API

`GET /api/v1/events`

| Parâmetro | Padrão | Descrição |
|---|---|---|
| `q` | — | Texto no nome ou na descrição |
| `venue` | — | Trecho do local, que inclui a cidade |
| `date` | — | Eventos com sessão a partir desta data, como `2027-01-15T00:00:00` |
| `page` | `1` | Página, a partir de 1 |
| `size` | `10` | Itens por página, de 1 a 100 |
| `sort` | relevância com `q`; senão, mais recentes | `name`, `venue` ou `createdAt` |
| `asc` | `true` | Direção, quando há `sort` |

## Testes

```bash
./mvnw verify
```

Requer JDK 25 e Docker em execução. No Windows, use `mvnw.cmd verify`.

## Roadmap

- [ ] **1. Fundação:** multi-módulo, Compose, Flyway e CI prontos; em finalização
- [ ] **2. Catálogo:** busca pronta; faltam administração, mapa de assentos e cache
- [ ] **3. Reserva concorrente:** bloqueio de assentos, idempotência e expiração
- [ ] **4. Eventos e pagamento:** outbox, saga e gateway fake
- [ ] **5. Notificação e segurança:** e-mails, Keycloak e papéis de acesso
- [ ] **6. Observabilidade:** métricas, logs e tracing entre serviços
- [ ] **7. Polimento:** teste de carga e registros de decisão (ADRs)
