#!/bin/bash
# Baixa o CNEFE (Censo 2022, IBGE) do RN, separa os estabelecimentos de ensino
# (COD_ESPECIE = 4) dos 15 municípios da RM Natal e gera a lista de escolas
# municipais usada pela carga. Precisa de acesso à internet.
set -e
DESTINO="${1:-dados-brutos}"
mkdir -p "$DESTINO"
URL="https://ftp.ibge.gov.br/Cadastro_Nacional_de_Enderecos_para_Fins_Estatisticos/Censo_Demografico_2022/Arquivos_CNEFE/CSV/UF/24_RN.zip"
curl -sf --retry 3 -o "$DESTINO/24_RN.zip" "$URL"
RMN='^(2401206|2401701|2402600|2403608|2404200|2404606|2407104|2407500|2407807|2408102|2408201|2403251|2412005|2412203|2414803)$'
unzip -p "$DESTINO/24_RN.zip" 24_RN.csv \
  | awk -F';' -v rmn="$RMN" 'NR==1 || ($29=="4" && $3 ~ rmn)' > "$DESTINO/cnefe_ensino_rmn.csv"
mvn -q -pl ngsild-client compile exec:java \
  -Dexec.mainClass=br.ufrn.imd.falagrandenatal.poi.ImportaEscolasCnefe \
  -Dexec.args="$PWD/$DESTINO/cnefe_ensino_rmn.csv $PWD/ngsild-client/src/main/resources/escolas-municipais-rm-natal.json"
