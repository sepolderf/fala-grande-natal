# Consultas de exemplo

Todas foram testadas no Scorpio 6.0.1 com os dados carregados por `scripts/carregar-dados.sh`.

## O que há no broker

| Tipo NGSI-LD | O que é | Quantidade | Fonte | `category` |
|---|---|---|---|---|
| `Cidade` | Os 15 municípios da RM Natal | 15 | IBGE | — |
| `PointOfInterest` | Unidades de saúde municipais | 487 | CNES (Ministério da Saúde) | `healthcare` + `clinic`, `hospital` ou `pharmacy` |
| `PointOfInterest` | Escolas municipais | 386 | CNEFE, Censo 2022 (IBGE) | `education` + `school` ou `kindergarten` |
| `PointOfInterest` | Praças e parques | 647 | OpenStreetMap | `leisure` + `square` ou `park` |

Todo `PointOfInterest` segue o modelo `dataModel.PointOfInterest` dos
[Smart Data Models](https://github.com/smart-data-models/dataModel.PointOfInterest)
e tem um `refCidade` que aponta para o município.

## Antes de começar: o cabeçalho `Link`

O NGSI-LD usa um `@context` para traduzir nomes curtos (`PointOfInterest`, `name`, `category`)
em identificadores completos. O contexto do projeto fica em `contracts/fgn-context.jsonld`
(no navegador: http://localhost:8090/fgn-context.jsonld). Cada consulta precisa informar
esse contexto no cabeçalho `Link`. Sem ele, os filtros por nome curto não encontram nada.

- **No VS Code:** abra `requests/ngsild.http`. O cabeçalho já está em todas as requisições.
- **No terminal:** defina uma vez e use nos `curl` abaixo:

```bash
export B=http://localhost:9090/ngsi-ld/v1
export L='Link: <http://fgn-context/fgn-context.jsonld>; rel="http://www.w3.org/ns/json-ld#context"; type="application/ld+json"'
```

O navegador não envia o `Link`. Para ver os resultados sem terminal, use a interface gráfica
(próxima etapa) ou o REST Client do VS Code.

Para contar sem trazer os dados, troque `limit` por `limit=0&count=true` e veja o cabeçalho
`NGSILD-Results-Count` (no curl, acrescente `-i`).

## Por tipo e por município

```bash
# Os 15 municípios
curl -s -G "$B/entities" -H "$L" -d type=Cidade -d options=keyValues -d attrs=nome,codigoIbge -d limit=50

# Escolas municipais de Natal (298 escolas e 88 de educação infantil na RM)
curl -s -G "$B/entities" -H "$L" -d type=PointOfInterest -d options=keyValues -d attrs=name,address \
  --data-urlencode 'q=category=="education";refCidade=="urn:ngsi-ld:Cidade:natal"' -d limit=200

# Só os CMEIs de Natal (42)
curl -s -G "$B/entities" -H "$L" -d type=PointOfInterest -d options=keyValues -d attrs=name \
  --data-urlencode 'q=category=="kindergarten";refCidade=="urn:ngsi-ld:Cidade:natal"' -d limit=100

# Praças e parques de Parnamirim (91)
curl -s -G "$B/entities" -H "$L" -d type=PointOfInterest -d options=keyValues -d attrs=name,source \
  --data-urlencode 'q=category=="leisure";refCidade=="urn:ngsi-ld:Cidade:parnamirim"' -d limit=100

# Hospitais municipais da RM Natal
curl -s -G "$B/entities" -H "$L" -d type=PointOfInterest -d options=keyValues -d attrs=name,refCidade \
  --data-urlencode 'q=category=="hospital"'

# Unidades com atendimento ambulatorial SUS em Macaíba (40)
curl -s -G "$B/entities" -H "$L" -d type=PointOfInterest -d options=keyValues -d attrs=name,description \
  --data-urlencode 'q=atendimentoSus==true;refCidade=="urn:ngsi-ld:Cidade:macaiba"' -d limit=100
```

## Geográficas

```bash
# Municípios a até 20 km de Natal
curl -s -G "$B/entities" -H "$L" -d type=Cidade -d options=keyValues -d attrs=nome \
  --data-urlencode 'georel=near;maxDistance==20000' -d geometry=Point --data-urlencode 'coordinates=[-35.1986,-5.79357]'

# Tudo (saúde, escolas, praças) a até 500 m do centro histórico de Natal
curl -s -G "$B/entities" -H "$L" -d type=PointOfInterest -d options=keyValues -d attrs=name,category \
  --data-urlencode 'georel=near;maxDistance==500' -d geometry=Point --data-urlencode 'coordinates=[-35.2094,-5.7945]'

# Escolas a até 1 km do Centro de Saúde de Arês
curl -s -G "$B/entities" -H "$L" -d type=PointOfInterest -d options=keyValues -d attrs=name \
  --data-urlencode 'q=category=="education"' \
  --data-urlencode 'georel=near;maxDistance==1000' -d geometry=Point --data-urlencode 'coordinates=[-35.16,-6.193]'

# Tudo dentro de um retângulo da Zona Sul de Natal (111 entidades)
curl -s -G "$B/entities" -H "$L" -d type=PointOfInterest -d options=keyValues -d attrs=name,category -d limit=200 \
  --data-urlencode 'georel=within' -d geometry=Polygon \
  --data-urlencode 'coordinates=[[[-35.22,-5.86],[-35.18,-5.86],[-35.18,-5.82],[-35.22,-5.82],[-35.22,-5.86]]]'

# Praças a até 2 km de um ponto, já em GeoJSON (para jogar num mapa)
curl -s -G "$B/entities" -H "$L" -H 'Accept: application/geo+json' -d type=PointOfInterest -d attrs=name,location \
  --data-urlencode 'q=category=="leisure"' \
  --data-urlencode 'georel=near;maxDistance==2000' -d geometry=Point --data-urlencode 'coordinates=[-35.2094,-5.7945]'
```

## Uma entidade e o vocabulário

```bash
curl -s "$B/entities/urn:ngsi-ld:PointOfInterest:cnes:2374528" -H "$L"   # Centro de Saúde de Arês
curl -s "$B/types" -H "$L"                                               # tipos existentes
curl -s "$B/attributes" -H "$L"                                          # atributos existentes
```

## Limitações conhecidas

- **Escolas:** o CNEFE não informa se a escola é municipal. A classificação vem do nome
  ("ESCOLA MUNICIPAL", "CMEI"...), então faltam escolas municipais sem essa palavra no nome,
  e alguns nomes vêm truncados ou genéricos. O próximo passo é cruzar com o Censo Escolar do INEP.
- **Praças:** 421 das 647 não têm nome no OpenStreetMap. Em Bom Jesus, Ielmo Marinho,
  São José de Mipibu e Vera Cruz, a instância da Overpass falhou nas consultas por município.
  Os dados vieram da consulta conjunta da RM, com o município atribuído pela sede mais próxima.
- **Filtro por texto (`~=`):** o Scorpio 6.0.1 recusa expressões regulares no `q`.
- **Limites municipais:** a API de malhas do IBGE estava fora do ar. Os polígonos dos
  municípios entram numa próxima carga.
