#!/bin/bash
# Baixa da API de dados abertos do CNES todos os estabelecimentos de saúde dos
# 15 municípios da RM Natal (uma página de 20 por arquivo) e gera a lista de
# unidades municipais usada pela carga.
#
# Uso: bash scripts/baixar-cnes.sh            (precisa de acesso à internet)
set -e
DESTINO="${1:-dados-brutos/cnes}"
mkdir -p "$DESTINO"
API="https://apidadosabertos.saude.gov.br/cnes/estabelecimentos"
# Códigos IBGE de 6 dígitos, usados pelo CNES
for MUN in 240120 240170 240260 240360 240420 240460 240710 240750 240780 240810 240820 240325 241200 241220 241480; do
  OFFSET=0
  while :; do
    ARQ="$DESTINO/${MUN}_$(printf %05d $OFFSET).json"
    curl -sf --retry 4 --max-time 60 -o "$ARQ" "$API?codigo_municipio=$MUN&limit=20&offset=$OFFSET"
    N=$(grep -o '"codigo_cnes"' "$ARQ" | wc -l | tr -d ' ')
    OFFSET=$((OFFSET + N))
    [ "$N" -lt 20 ] && break
  done
  echo "$MUN: $OFFSET estabelecimentos"
done
mvn -q -pl ngsild-client compile exec:java \
  -Dexec.mainClass=br.ufrn.imd.falagrandenatal.saude.ImportaCnes \
  -Dexec.args="$PWD/$DESTINO $PWD/ngsild-client/src/main/resources/unidades-saude-rm-natal.json"
