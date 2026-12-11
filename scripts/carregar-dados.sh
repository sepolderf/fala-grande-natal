#!/bin/bash
# Grava no Scorpio todos os contextos do projeto (pode rodar várias vezes).
# Uso: bash scripts/carregar-dados.sh   (com 'docker compose up -d' já rodando)
set -e
export BROKER_URL="${BROKER_URL:-http://localhost:9090}"
P=br.ufrn.imd.falagrandenatal
mvn -q -pl ngsild-client compile
for CLASSE in cidades.CargaCidades saude.CargaUnidadesSaude poi.CargaPontosDeInteresse; do
  mvn -q -pl ngsild-client exec:java -Dexec.mainClass=$P.$CLASSE
done
