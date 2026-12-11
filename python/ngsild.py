"""Cliente mínimo NGSI-LD (testado contra o Scorpio, mas vale para qualquer broker NGSI-LD).

Este arquivo é SEU: as funções com TODO são os exercícios da Etapa 1.
A primeira (criar_entidade) está pronta como exemplo.
"""
import os

import requests
from dotenv import load_dotenv

load_dotenv(os.path.join(os.path.dirname(__file__), "..", ".env"))

BROKER_URL = os.getenv("BROKER_URL", "http://localhost:9090")
CORE_CONTEXT = "https://uri.etsi.org/ngsi-ld/v1/ngsi-ld-core-context.jsonld"
ENTITIES = f"{BROKER_URL}/ngsi-ld/v1/entities"


def criar_entidade(entidade: dict) -> None:
    """POST /entities — exemplo pronto."""
    corpo = {**entidade, "@context": CORE_CONTEXT}
    r = requests.post(ENTITIES, json=corpo,
                      headers={"Content-Type": "application/ld+json"}, timeout=10)
    if r.status_code == 409:
        print(f"Já existe: {entidade['id']}")
        return
    r.raise_for_status()  # 201 Created
    print(f"Criada: {entidade['id']}")


def ler_entidade(entity_id: str) -> dict:
    """GET /entities/{id}

    TODO (Exercício 2): faça o GET e devolva o JSON.
    Dica: use o header Accept: application/json  (e veja o que muda com application/ld+json).
    """
    raise NotImplementedError


def listar_por_tipo(tipo: str) -> list[dict]:
    """GET /entities?type=...

    TODO (Exercício 3): liste todas as entidades de um tipo.
    Desafio: o broker pagina os resultados (padrão típico: 20) — use os parâmetros limit e offset.
    """
    raise NotImplementedError


def atualizar_atributo(entity_id: str, atributo: str, valor) -> None:
    """PATCH /entities/{id}/attrs/{atributo}

    TODO (Exercício 4): atualize um único atributo (Property) da entidade.
    Resposta esperada: 204 No Content.
    """
    raise NotImplementedError


def apagar_entidade(entity_id: str) -> None:
    """DELETE /entities/{id}

    TODO (Exercício 5).
    """
    raise NotImplementedError
