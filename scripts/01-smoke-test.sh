#!/usr/bin/env bash
# Teste rápido: o Scorpio está de pé? Cria, lê e apaga uma entidade.
set -euo pipefail
BROKER="${BROKER_URL:-http://localhost:9090}"

echo "== Aguardando o Scorpio responder em $BROKER (até ~2 min na 1ª vez)"
for i in $(seq 1 60); do
  if curl -s -o /dev/null -w "%{http_code}" "$BROKER/ngsi-ld/v1/types" | grep -q "^2"; then
    echo "Pronto."; break
  fi
  sleep 2
  [ "$i" -eq 60 ] && { echo "Scorpio não respondeu. Veja: docker compose logs scorpio"; exit 1; }
done

echo; echo "== Criando entidade de teste (cidade de Natal)"
curl -s -o /dev/null -w "HTTP %{http_code} (esperado 201)\n" -X POST "$BROKER/ngsi-ld/v1/entities" \
  -H 'Content-Type: application/ld+json' \
  -d '{
    "id": "urn:ngsi-ld:Cidade:smoke-natal",
    "type": "Cidade",
    "nome": { "type": "Property", "value": "Natal" },
    "populacao": { "type": "Property", "value": 751300 },
    "location": { "type": "GeoProperty",
                  "value": { "type": "Point", "coordinates": [-35.2094, -5.7945] } },
    "@context": "https://uri.etsi.org/ngsi-ld/v1/ngsi-ld-core-context.jsonld"
  }'

echo; echo "== Lendo de volta"
curl -s "$BROKER/ngsi-ld/v1/entities/urn:ngsi-ld:Cidade:smoke-natal" \
  -H 'Accept: application/json' | python3 -m json.tool

echo; echo "== Apagando"
curl -s -o /dev/null -w "HTTP %{http_code} (esperado 204)\n" -X DELETE \
  "$BROKER/ngsi-ld/v1/entities/urn:ngsi-ld:Cidade:smoke-natal"

echo; echo "OK — Scorpio funcionando."
