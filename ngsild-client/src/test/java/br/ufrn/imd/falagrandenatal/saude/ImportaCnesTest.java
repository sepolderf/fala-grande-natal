package br.ufrn.imd.falagrandenatal.saude;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImportaCnesTest {

    private final ObjectMapper json = new ObjectMapper();

    private ObjectNode estabelecimento() {
        ObjectNode e = json.createObjectNode();
        e.put("codigo_cnes", 2374528);
        e.put("nome_fantasia", "CENTRO DE SAUDE MANOEL DA COSTA SOUZA");
        e.put("codigo_municipio", 240120);
        e.put("codigo_tipo_unidade", 2);
        e.put("descricao_natureza_juridica_estabelecimento", "1244");
        e.putNull("codigo_motivo_desabilitacao_estabelecimento");
        e.put("latitude_estabelecimento_decimo_grau", -6.193);
        e.put("longitude_estabelecimento_decimo_grau", -35.16);
        e.put("estabelecimento_faz_atendimento_ambulatorial_sus", "SIM");
        return e;
    }

    @Test
    void aceitaUnidadeBasicaMunicipal() {
        UnidadeSaude u = ImportaCnes.converter(estabelecimento()).orElseThrow();
        assertEquals("urn:ngsi-ld:Cidade:ares", u.cidadeId());
        assertEquals("clinic", u.categoria());
        assertTrue(u.atendimentoSus());
    }

    @Test
    void descartaPrivadoDesabilitadoGestaoESemCoordenada() {
        assertTrue(ImportaCnes.converter(estabelecimento().put("descricao_natureza_juridica_estabelecimento", "2062")).isEmpty());
        assertTrue(ImportaCnes.converter(estabelecimento().put("codigo_motivo_desabilitacao_estabelecimento", "04")).isEmpty());
        assertTrue(ImportaCnes.converter(estabelecimento().put("codigo_tipo_unidade", 68)).isEmpty());
        assertTrue(ImportaCnes.converter(estabelecimento().put("latitude_estabelecimento_decimo_grau", 40.0)).isEmpty());
        ObjectNode semCoordenada = estabelecimento();
        semCoordenada.putNull("latitude_estabelecimento_decimo_grau");
        assertTrue(ImportaCnes.converter(semCoordenada).isEmpty());
    }

    @Test
    void publicaComoPointOfInterestDosSmartDataModels() {
        ObjectNode e = ImportaCnes.converter(estabelecimento().put("codigo_tipo_unidade", 5)).orElseThrow().paraNgsiLd(json);
        assertEquals("PointOfInterest", e.get("type").asText());
        assertEquals("urn:ngsi-ld:PointOfInterest:cnes:2374528", e.get("id").asText());
        assertEquals("hospital", e.at("/category/value/1").asText());
        assertEquals("Relationship", e.at("/refCidade/type").asText());
        assertEquals(-35.16, e.at("/location/value/coordinates/0").asDouble());
    }

    @Test
    void recursoTemUnidadesDeTodasAsCidades() throws IOException {
        var unidades = CargaUnidadesSaude.todas();
        assertTrue(unidades.size() > 400);
        assertEquals(15, unidades.stream().map(UnidadeSaude::cidadeId).distinct().count());
    }
}
