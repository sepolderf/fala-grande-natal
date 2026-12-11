package br.ufrn.imd.falagrandenatal.cidades;

import br.ufrn.imd.falagrandenatal.ngsild.NgsiLdClient;

/**
 * Grava no broker as 15 cidades da RM Natal como entidades NGSI-LD.
 * Pode rodar quantas vezes quiser: cidades existentes são atualizadas.
 *
 * <p>Uso: {@code ./mvnw -q -pl ngsild-client exec:java} (broker em BROKER_URL ou localhost:9090).
 */
public final class CargaCidades {

    private CargaCidades() {
    }

    public static void main(String[] args) {
        NgsiLdClient broker = NgsiLdClient.doAmbiente();
        if (!broker.disponivel()) {
            System.err.println("Broker não respondeu. Rode 'docker compose up -d' e tente de novo.");
            System.exit(1);
        }
        for (Cidade c : CidadesRmNatal.todas()) {
            broker.apagar(c.id()); // recria do zero, para não sobrar atributo de versões antigas
            broker.criar(c.paraNgsiLd(broker.json()));
            System.out.println("OK  " + c.id());
        }
        System.out.println(broker.listarPorTipo(Cidade.TIPO).size() + " cidades no broker.");
    }
}
