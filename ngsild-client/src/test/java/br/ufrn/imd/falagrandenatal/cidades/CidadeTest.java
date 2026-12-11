package br.ufrn.imd.falagrandenatal.cidades;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CidadeTest {

    private final ObjectMapper json = new ObjectMapper();

    @Test
    void slugRemoveAcentosEEspacos() {
        Cidade c = new Cidade("2412005", "São Gonçalo do Amarante", -5.79, -35.33);
        assertEquals("sao-goncalo-do-amarante", c.slug());
        assertEquals("urn:ngsi-ld:Cidade:sao-goncalo-do-amarante", c.id());
    }

    @Test
    void geraEntidadeNgsiLdComGeoJsonEmLonLat() {
        ObjectNode e = new Cidade("2408102", "Natal", -5.79357, -35.1986).paraNgsiLd(json);
        assertEquals("Cidade", e.get("type").asText());
        assertEquals("Natal", e.at("/nome/value").asText());
        assertEquals("GeoProperty", e.at("/location/type").asText());
        assertEquals(-35.1986, e.at("/location/value/coordinates/0").asDouble());
        assertEquals(-5.79357, e.at("/location/value/coordinates/1").asDouble());
    }

    @Test
    void rmNatalTemQuinzeCidadesComIdsUnicos() {
        List<Cidade> cidades = CidadesRmNatal.todas();
        assertEquals(15, cidades.size());
        assertEquals(15, new HashSet<>(cidades.stream().map(Cidade::id).toList()).size());
        assertEquals("Natal", cidades.getFirst().nome());
    }
}
