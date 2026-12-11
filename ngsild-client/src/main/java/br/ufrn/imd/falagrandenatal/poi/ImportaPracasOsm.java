package br.ufrn.imd.falagrandenatal.poi;

import br.ufrn.imd.falagrandenatal.cidades.Cidade;
import br.ufrn.imd.falagrandenatal.cidades.CidadesRmNatal;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Converte praças e parques do OpenStreetMap (place=square e leisure=park),
 * baixados pela Overpass API um arquivo por município (praca_&lt;codigoIbge&gt;.json,
 * ver scripts/baixar-pracas-osm.sh), em pontos de interesse.
 *
 * <p>Dados © colaboradores do OpenStreetMap, licença ODbL.
 */
public final class ImportaPracasOsm {

    private ImportaPracasOsm() {
    }

    public static void main(String[] args) throws IOException {
        ObjectMapper json = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
        Map<String, Cidade> cidades = CidadesRmNatal.todas().stream()
                .collect(Collectors.toMap(Cidade::codigoIbge, Function.identity()));
        List<PontoDeInteresse> pracas = new ArrayList<>();
        Set<String> vistos = new HashSet<>();
        try (var arquivos = Files.list(Path.of(args[0]))) {
            for (Path p : arquivos.filter(f -> f.getFileName().toString().matches("praca_\\d{7}\\.json")).sorted().toList()) {
                Cidade cidade = cidades.get(p.getFileName().toString().substring(6, 13));
                JsonNode raiz;
                try {
                    raiz = json.readTree(p.toFile());
                } catch (IOException e) {
                    System.err.println("Ignorado (não é JSON; a Overpass devolveu erro): " + p.getFileName());
                    continue;
                }
                for (JsonNode el : raiz.path("elements")) {
                    converter(el, cidade).filter(x -> vistos.add(x.id())).ifPresent(pracas::add);
                }
            }
        }
        pracas.sort(Comparator.comparing(PontoDeInteresse::cidadeNome).thenComparing(PontoDeInteresse::nome));
        json.writeValue(Path.of(args[1]).toFile(), pracas);
        System.out.println(pracas.size() + " praças e parques gravados em " + args[1]);
    }

    static Optional<PontoDeInteresse> converter(JsonNode el, Cidade cidade) {
        JsonNode tags = el.path("tags");
        JsonNode centro = el.has("center") ? el.get("center") : el;
        if (cidade == null || !centro.has("lat") || "private".equals(tags.path("access").asText())) {
            return Optional.empty();
        }
        boolean praca = "square".equals(tags.path("place").asText());
        String tipo = el.path("type").asText();
        long osmId = el.path("id").asLong();
        String nome = tags.path("name").asText(null);
        return Optional.of(new PontoDeInteresse(
                "urn:ngsi-ld:PointOfInterest:osm:" + tipo + ":" + osmId,
                nome != null ? nome : praca ? "Praça sem nome no OSM" : "Parque sem nome no OSM",
                praca ? "Praça" : "Praça / parque",
                List.of("leisure", praca ? "square" : "park"),
                cidade.id(),
                cidade.nome(),
                tags.path("addr:street").asText(null),
                tags.path("addr:suburb").asText(null),
                tags.path("addr:postcode").asText(null),
                "https://www.openstreetmap.org/" + tipo + "/" + osmId,
                "OpenStreetMap (ODbL)",
                tipo + "/" + osmId,
                centro.get("lat").asDouble(),
                centro.get("lon").asDouble()));
    }
}
