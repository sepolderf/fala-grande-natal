package br.ufrn.imd.falagrandenatal.saude;

import br.ufrn.imd.falagrandenatal.ngsild.NgsiLdClient;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * Grava no broker as unidades de saúde municipais da RM Natal (CNES) como
 * PointOfInterest dos Smart Data Models.
 *
 * <p>Uso: {@code mvn -q -pl ngsild-client exec:java -Dexec.mainClass=br.ufrn.imd.falagrandenatal.saude.CargaUnidadesSaude}
 */
public final class CargaUnidadesSaude {

    private CargaUnidadesSaude() {
    }

    public static List<UnidadeSaude> todas() throws IOException {
        try (InputStream in = CargaUnidadesSaude.class.getResourceAsStream("/unidades-saude-rm-natal.json")) {
            return new ObjectMapper().readValue(in, new TypeReference<List<UnidadeSaude>>() { });
        }
    }

    public static void main(String[] args) throws IOException {
        NgsiLdClient broker = NgsiLdClient.doAmbiente();
        if (!broker.disponivel()) {
            System.err.println("Broker não respondeu. Rode 'docker compose up -d' e tente de novo.");
            System.exit(1);
        }
        List<UnidadeSaude> unidades = todas();
        for (UnidadeSaude u : unidades) {
            broker.apagar(u.id());
            broker.criar(u.paraNgsiLd(broker.json()));
        }
        System.out.println(unidades.size() + " unidades de saúde gravadas no broker.");
    }
}
