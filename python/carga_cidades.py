"""Carga inicial: os municípios da Região Metropolitana de Natal como entidades NGSI-LD.

Rode:  python python/carga_cidades.py

TODO (Exercício 1): os dados abaixo estão incompletos de propósito.
  - Complete a lista com os demais municípios da RM Natal.
  - Acrescente um atributo "instanciaFediverso" (Property, texto) — por enquanto
    pode ficar vazio; na Etapa 2 ele dirá de qual instância Mastodon ler os posts.
"""
from ngsild import criar_entidade

# (id, nome, longitude, latitude) — GeoJSON é [lon, lat]
CIDADES = [
    ("natal", "Natal", -35.2094, -5.7945),
    ("parnamirim", "Parnamirim", -35.2629, -5.9157),
    ("sao-goncalo-do-amarante", "São Gonçalo do Amarante", -35.3289, -5.7906),
    # TODO: Macaíba, Extremoz, Ceará-Mirim, ...
]


def para_ngsi_ld(slug: str, nome: str, lon: float, lat: float) -> dict:
    return {
        "id": f"urn:ngsi-ld:Cidade:{slug}",
        "type": "Cidade",
        "nome": {"type": "Property", "value": nome},
        "location": {"type": "GeoProperty",
                     "value": {"type": "Point", "coordinates": [lon, lat]}},
    }


if __name__ == "__main__":
    for c in CIDADES:
        criar_entidade(para_ngsi_ld(*c))
