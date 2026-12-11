# Fala, Grande Natal! — Etapa 1: base FIWARE

Plataforma FIWARE para a Região Metropolitana de Natal que junta dados de trânsito
e a voz das cidades no fediverso. Uma camada de IA gera painéis para os gestores.

Nesta etapa o objetivo é **subir o Scorpio Broker no seu Mac e falar NGSI-LD com ele**:
primeiro com curl, depois com código Python escrito por você.

## Roteiro do projeto

| Etapa | Entrega | Status |
|---|---|---|
| 1 | Scorpio + PostgreSQL/PostGIS; entidades `Cidade` da RM Natal | **agora** |
| 2 | Coletor de posts do Mastodon por cidade, gravando cada post no broker | próxima |
| 3 | Dados de trânsito convertidos para os Smart Data Models de transporte | |
| 4 | Histórico (API temporal do Scorpio), agente com LLM e dashboard | |
| 5 | **Federação**: um broker por cidade + um broker metropolitano que agrega via Context Source Registrations | |

## 0. Pré-requisitos (no Mac)

- **Docker Desktop**: ative *Settings → General → Use Rosetta for x86/amd64 emulation*.
  O compose força `platform: linux/amd64` para garantir compatibilidade das imagens.
- **Python 3.12 ou mais novo** (`brew install python@3.12`), **git** e um editor (VS Code ou Cursor).

## 1. Subir a base

```bash
cd fala-grande-natal
docker compose up -d
docker compose ps          # espere o postgres ficar "healthy"; o Scorpio leva ~1 min para subir
bash scripts/01-smoke-test.sh
```

Se o smoke test terminar com `OK`, a base FIWARE está funcionando.

## 2. Ambiente Python

```bash
python3 -m venv .venv
source .venv/bin/activate
pip install -r python/requirements.txt
```

## 3. Exercícios (a parte que é sua)

Os exercícios estão marcados com `TODO` em `python/ngsild.py` e `python/carga_cidades.py`.
A função `criar_entidade` já vem pronta como modelo.

1. **Carga das cidades**: complete a lista de municípios da RM Natal, acrescente o
   atributo `instanciaFediverso` e rode `python python/carga_cidades.py`.
2. **`ler_entidade`**: implemente o GET de uma entidade. Compare as respostas com
   `Accept: application/json` e com `application/ld+json`. O que muda no `@context`?
3. **`listar_por_tipo`**: liste todas as `Cidade`, tratando a paginação (`limit` e `offset`).
4. **`atualizar_atributo`**: use PATCH para mudar a população de uma cidade.
5. **`apagar_entidade`**: implemente o DELETE.
6. **Consulta geográfica (bônus)**: quais cidades ficam a até 20 km de Natal?
   Dica: `georel=near;maxDistance==20000&geometry=Point&coordinates=[-35.2094,-5.7945]`.

Teste cada função no terminal interativo:

```bash
cd python && python -i ngsild.py
>>> ler_entidade("urn:ngsi-ld:Cidade:natal")
```

## 4. Para inspecionar por dentro

- `docker compose logs -f scorpio` mostra os logs do broker.
- O PostgreSQL fica exposto na porta 5432 (usuário, senha e banco: `ngb`). Abra com DBeaver
  ou pgAdmin e veja como o Scorpio guarda as entidades: o JSON-LD **expandido** fica em colunas `jsonb`.

## Problemas comuns

- **`exec format error` ou o container reiniciando**: o Rosetta está desligado no Docker Desktop.
- **Porta 9090 ou 5432 ocupada**: troque `BROKER_PORT` (e `BROKER_URL`) no `.env`, ou a porta do Postgres no compose.
- **Scorpio sobe mas dá erro de banco**: rode `docker compose down -v && docker compose up -d` para recriar o volume.
- **A tag `java-latest` quebrou algo**: fixe uma versão de release no `.env` (`SCORPIO_TAG`).

## Próximo passo (Etapa 2, uma prévia)

Nas instâncias Mastodon, a timeline pública fica em `GET https://<instancia>/api/v1/timelines/public`
ou em `/api/v1/timelines/tag/<hashtag>`. A ideia é transformar cada post em uma entidade
`PostFediverso` ligada à sua `Cidade` por um `Relationship`. Para isso vamos criar um `@context`
próprio do projeto.
