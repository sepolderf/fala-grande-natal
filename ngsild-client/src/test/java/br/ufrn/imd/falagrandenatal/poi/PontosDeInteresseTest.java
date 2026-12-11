package br.ufrn.imd.falagrandenatal.poi;

import br.ufrn.imd.falagrandenatal.cidades.Cidade;
import br.ufrn.imd.falagrandenatal.cidades.CidadesRmNatal;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PontosDeInteresseTest {

    private final ObjectMapper json = new ObjectMapper();
    private final Map<String, Cidade> cidades = CidadesRmNatal.todas().stream()
            .collect(Collectors.toMap(Cidade::codigoIbge, Function.identity()));
    private final List<String> cab = List.of("COD_UNICO_ENDERECO", "COD_MUNICIPIO", "CEP", "DSC_LOCALIDADE",
            "NOM_TIPO_SEGLOGR", "NOM_TITULO_SEGLOGR", "NOM_SEGLOGR", "NUM_ENDERECO",
            "LATITUDE", "LONGITUDE", "COD_ESPECIE", "DSC_ESTABELECIMENTO");

    private String[] linha(String especie, String nome) {
        return new String[]{"123", "2408102", "59000000", "CIDADE ALTA", "RUA", "", "DAS FLORES", "10",
                "-5.79", "-35.20", especie, nome};
    }

    @Test
    void escolaMunicipalPeloNome() {
        PontoDeInteresse p = ImportaEscolasCnefe.converter(linha("4", "ESCOLA MUNICIPAL AUGUSTO SEVERO"), cab, cidades).orElseThrow();
        assertEquals(List.of("education", "school"), p.categorias());
        assertEquals("urn:ngsi-ld:Cidade:natal", p.cidadeId());
        assertEquals("RUA DAS FLORES, 10", p.endereco());
    }

    @Test
    void cmeiViraEducacaoInfantilEPrivadaFicaDeFora() {
        assertEquals("kindergarten", ImportaEscolasCnefe.converter(linha("4", "CMEI COTEMINAS"), cab, cidades)
                .orElseThrow().categorias().get(1));
        assertTrue(ImportaEscolasCnefe.converter(linha("4", "COLEGIO SALESIANO"), cab, cidades).isEmpty());
        assertTrue(ImportaEscolasCnefe.converter(linha("1", "ESCOLA MUNICIPAL X"), cab, cidades).isEmpty());
    }

    @Test
    void pracaDoOsm() throws IOException {
        var el = json.readTree("""
                {"type":"way","id":42,"center":{"lat":-5.79,"lon":-35.21},
                 "tags":{"leisure":"park","name":"Praça Pedro Velho"}}""");
        PontoDeInteresse p = ImportaPracasOsm.converter(el, cidades.get("2408102")).orElseThrow();
        assertEquals("urn:ngsi-ld:PointOfInterest:osm:way:42", p.id());
        assertEquals("https://www.openstreetmap.org/way/42", p.fonte());
        var privada = json.readTree("""
                {"type":"node","id":1,"lat":-5.79,"lon":-35.21,"tags":{"leisure":"park","access":"private"}}""");
        assertTrue(ImportaPracasOsm.converter(privada, cidades.get("2408102")).isEmpty());
    }

    @Test
    void publicaComoPointOfInterest() {
        ObjectNode e = ImportaEscolasCnefe.converter(linha("4", "ESCOLA MUNICIPAL ROTARI"), cab, cidades)
                .orElseThrow().paraNgsiLd(json);
        assertEquals("PointOfInterest", e.get("type").asText());
        assertEquals("education", e.at("/category/value/0").asText());
        assertEquals("Relationship", e.at("/refCidade/type").asText());
    }

    @Test
    void recursosCarregados() throws IOException {
        assertTrue(CargaPontosDeInteresse.ler("/escolas-municipais-rm-natal.json").size() > 300);
        assertTrue(CargaPontosDeInteresse.ler("/pracas-rm-natal.json").size() > 500);
    }
}
