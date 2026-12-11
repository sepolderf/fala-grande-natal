#!/bin/bash
# Baixa do OpenStreetMap (Overpass API) as praças (place=square) e parques
# (leisure=park) de cada município da RM Natal e gera a lista usada pela carga.
# A instância pública pode falhar de vez em quando: o script tenta de novo.
set -e
DESTINO="${1:-dados-brutos/osm}"
OVERPASS="${OVERPASS:-https://overpass.private.coffee/api/interpreter}"
mkdir -p "$DESTINO"
for MUN in 2401206 2401701 2402600 2403608 2404200 2404606 2407104 2407500 2407807 2408102 2408201 2403251 2412005 2412203 2414803; do
  Q="[out:json][timeout:120];area[\"IBGE:GEOCODIGO\"=\"$MUN\"]->.a;(nwr[\"place\"=\"square\"](area.a);nwr[\"leisure\"=\"park\"](area.a););out center tags;"
  for TENTATIVA in 1 2 3 4 5; do
    curl -s --max-time 150 -o "$DESTINO/praca_$MUN.json" --data-urlencode "data=$Q" "$OVERPASS"
    head -c 1 "$DESTINO/praca_$MUN.json" | grep -q '{' && break
    sleep 20
  done
  echo "$MUN: $(grep -o '"type": *"\(node\|way\|relation\)"' "$DESTINO/praca_$MUN.json" | wc -l | tr -d ' ') elementos"
done
mvn -q -pl ngsild-client compile exec:java \
  -Dexec.mainClass=br.ufrn.imd.falagrandenatal.poi.ImportaPracasOsm \
  -Dexec.args="$PWD/$DESTINO $PWD/ngsild-client/src/main/resources/pracas-rm-natal.json"
