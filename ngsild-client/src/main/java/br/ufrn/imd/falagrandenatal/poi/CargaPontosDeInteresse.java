package br.ufrn.imd.falagrandenatal.poi;

import br.ufrn.imd.falagrandenatal.ngsild.NgsiLdClient;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * Grava no broker as escolas municipais (CNEFE) e as praças (OpenStreetMap) da
 * RM Natal como PointOfInterest dos Smart Data Models.
 */
public final class CargaPontosDeInteresse {

    public static final List<String> RECURSOS = List.of("/escolas-municipais-rm-natal.json", "/pracas-rm-natal.json");

    private CargaPontosDeInteresse() {
    }

    public static List<PontoDeInteresse> ler(String recurso) throws IOException {
        try (InputStream in = CargaPontosDeInteresse.class.getResourceAsStream(recurso)) {
            if (in == null) {
                return List.of();
            }
            return new ObjectMapper().readValue(in, new TypeReference<List<PontoDeInteresse>>() { });
        }
    }

    public static void main(String[] args) throws IOException {
        NgsiLdClient broker = NgsiLdClient.doAmbiente();
        if (!broker.disponivel()) {
            System.err.println("Broker não respondeu. Rode 'docker compose up -d' e tente de novo.");
            System.exit(1);
        }
        for (String recurso : RECURSOS) {
            List<PontoDeInteresse> pontos = ler(recurso);
            for (PontoDeInteresse p : pontos) {
                broker.apagar(p.id());
                broker.criar(p.paraNgsiLd(broker.json()));
            }
            System.out.println(pontos.size() + " entidades de " + recurso + " gravadas no broker.");
        }
    }
}
