# Fala, Grande Natal!

[![CI](https://github.com/sepolderf/fala-grande-natal/actions/workflows/ci.yml/badge.svg)](https://github.com/sepolderf/fala-grande-natal/actions/workflows/ci.yml)

Plataforma FIWARE para a Região Metropolitana de Natal. Ela junta dados de trânsito e
a voz das cidades no fediverso, e uma camada de IA gera painéis para os gestores.

- **Broker:** Scorpio (NGSI-LD), com PostgreSQL/PostGIS.
- **Código:** Java 21 e Maven. Spring Boot nos coletores e no serviço de IA, e LangChain4j para LLMs e agentes.

## Estado atual: etapa 1

| Módulo | O que faz |
|---|---|
| `ngsild-client` | Cliente NGSI-LD usado por todos os grupos e as cargas de dados (cidades, saúde, escolas, praças) |

## Dados no broker

| Tipo | O que é | Quantidade | Fonte |
|---|---|---|---|
| `Cidade` | Municípios da RM Natal | 15 | IBGE |
| `PointOfInterest` | Unidades de saúde municipais | 487 | CNES |
| `PointOfInterest` | Escolas municipais | 386 | CNEFE / Censo 2022 |
| `PointOfInterest` | Praças e parques | 647 | OpenStreetMap |

Os pontos de interesse seguem o modelo `PointOfInterest` dos
[Smart Data Models da FIWARE](https://github.com/smart-data-models/dataModel.PointOfInterest).
O `@context` do projeto está em `contracts/fgn-context.jsonld`.
**Consultas de exemplo: [docs/CONSULTAS.md](docs/CONSULTAS.md).**

| Etapa | Entrega | Status |
|---|---|---|
| 1 | Scorpio 6.0.1 + PostGIS; cliente NGSI-LD; 15 entidades `Cidade` | **concluída** |
| 2 | Coletor do fediverso (Mastodon) por cidade | próxima |
| 3 | Transporte coletivo (GTFS) e trânsito | |
| 4 | Agente de IA e painel para gestores | |
| 5 | Federação: um broker por cidade + um broker metropolitano | futuro |

## Pré-requisitos no Mac

- **Docker Desktop**, com *Settings → General → Use Rosetta for x86/amd64 emulation* ligado.
- **Java 21** e **Maven**: `brew install openjdk@21 maven`.
- **VS Code**: ao abrir a pasta, aceite instalar as extensões recomendadas (Java, Spring Boot, Docker, REST Client).

## Como rodar

```bash
docker compose up -d                       # sobe Scorpio + PostgreSQL/PostGIS (~1 min na 1ª vez)
bash scripts/01-smoke-test.sh              # confere se o broker responde
bash scripts/carregar-dados.sh             # grava cidades, saúde, escolas e praças (~20 s)
mvn verify                                 # testes unitários + testes contra o Scorpio
```

Para explorar o broker à mão, abra `requests/ngsild.http` no VS Code e clique em *Send Request*.

## Cliente NGSI-LD

```java
NgsiLdClient broker = NgsiLdClient.doAmbiente();   // BROKER_URL ou http://localhost:9090
broker.criarOuAtualizar(cidade.paraNgsiLd(broker.json()));
broker.ler("urn:ngsi-ld:Cidade:natal");
broker.listarPorTipo("Cidade");
broker.listarProximas("Cidade", -35.1986, -5.7936, 20_000);  // até 20 km de Natal
```

As coordenadas dos municípios vêm do conjunto de dados
[municipios-brasileiros](https://github.com/kelvins/municipios-brasileiros), com os códigos do IBGE.

## Problemas comuns

- **`exec format error` ou o container reiniciando:** o Rosetta está desligado no Docker Desktop.
- **Porta 9090 ou 5432 ocupada:** troque `BROKER_PORT` e `BROKER_URL` no `.env`.
- **Erro de banco no Scorpio:** rode `docker compose down -v && docker compose up -d` para recriar o volume.
