package br.ufrn.imd.falagrandenatal.saude;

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
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Converte o JSON bruto da API de dados abertos do CNES (um arquivo por município,
 * baixado por scripts/baixar-cnes.sh, em arrays ou no formato da API) na lista de unidades de saúde municipais
 * usada pela carga.
 *
 * <p>Critérios:
 * <ul>
 *   <li>natureza jurídica da administração pública municipal (códigos 1031, 1120,
 *       1155, 1180, 1244, 1279 e 1333);</li>
 *   <li>estabelecimento não desabilitado;</li>
 *   <li>tipo de unidade que atende a população (excluídas centrais de gestão,
 *       regulação, abastecimento e telessaúde);</li>
 *   <li>coordenadas presentes e dentro do Rio Grande do Norte.</li>
 * </ul>
 *
 * <p>Uso: {@code mvn -q -pl ngsild-client exec:java -Dexec.mainClass=br.ufrn.imd.falagrandenatal.saude.ImportaCnes -Dexec.args="<pasta-bruta> <saida.json>"}
 */
public final class ImportaCnes {

    static final Set<String> NATUREZA_MUNICIPAL = Set.of("1031", "1120", "1155", "1180", "1244", "1279", "1333");
    static final Set<Integer> TIPOS_EXCLUIDOS = Set.of(68, 75, 76, 81, 84);
    static final Set<Integer> TIPOS_HOSPITAL = Set.of(5, 7, 15, 62);

    static final Map<Integer, String> DESCRICAO_TIPO = Map.ofEntries(
            Map.entry(1, "Posto de saúde"),
            Map.entry(2, "Centro de saúde / Unidade básica"),
            Map.entry(4, "Policlínica"),
            Map.entry(5, "Hospital geral"),
            Map.entry(7, "Hospital especializado"),
            Map.entry(15, "Unidade mista"),
            Map.entry(20, "Pronto-socorro geral"),
            Map.entry(21, "Pronto-socorro especializado"),
            Map.entry(22, "Consultório isolado"),
            Map.entry(36, "Clínica / Centro de especialidade"),
            Map.entry(39, "Unidade de apoio diagnose e terapia (SADT)"),
            Map.entry(40, "Unidade móvel terrestre"),
            Map.entry(42, "Unidade móvel de urgência (pré-hospitalar)"),
            Map.entry(43, "Farmácia"),
            Map.entry(50, "Unidade de vigilância em saúde"),
            Map.entry(61, "Centro de parto normal"),
            Map.entry(62, "Hospital-dia"),
            Map.entry(67, "Laboratório central de saúde pública"),
            Map.entry(70, "Centro de atenção psicossocial (CAPS)"),
            Map.entry(71, "Centro de apoio à saúde da família"),
            Map.entry(72, "Unidade de atenção à saúde indígena"),
            Map.entry(73, "Pronto atendimento (UPA)"),
            Map.entry(74, "Polo academia da saúde"),
            Map.entry(80, "Laboratório de saúde pública"),
            Map.entry(83, "Polo de prevenção de doenças e promoção da saúde"),
            Map.entry(85, "Centro de imunização"));

    private ImportaCnes() {
    }

    public static void main(String[] args) throws IOException {
        if (args.length != 2) {
            System.err.println("Uso: ImportaCnes <pasta com os JSON do CNES> <arquivo de saída>");
            System.exit(2);
        }
        ObjectMapper json = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
        List<UnidadeSaude> unidades = new ArrayList<>();
        try (Stream<Path> arquivos = Files.list(Path.of(args[0]))) {
            for (Path p : arquivos.filter(f -> f.toString().endsWith(".json")).sorted().toList()) {
                JsonNode raiz = json.readTree(p.toFile());
                JsonNode lista = raiz.has("estabelecimentos") ? raiz.get("estabelecimentos") : raiz;
                for (JsonNode e : lista) {
                    converter(e).ifPresent(unidades::add);
                }
            }
        }
        unidades.sort(Comparator.comparing(UnidadeSaude::cidadeNome).thenComparing(UnidadeSaude::nome));
        json.writeValue(Path.of(args[1]).toFile(), unidades);
        System.out.println(unidades.size() + " unidades de saúde municipais gravadas em " + args[1]);
    }

    static java.util.Optional<UnidadeSaude> converter(JsonNode e) {
        Map<String, Cidade> porCodigo6 = CidadesRmNatal.todas().stream()
                .collect(Collectors.toMap(c -> c.codigoIbge().substring(0, 6), Function.identity()));
        Cidade cidade = porCodigo6.get(e.path("codigo_municipio").asText());
        int tipo = e.path("codigo_tipo_unidade").asInt();
        JsonNode lat = e.get("latitude_estabelecimento_decimo_grau");
        JsonNode lon = e.get("longitude_estabelecimento_decimo_grau");
        boolean valido = cidade != null
                && NATUREZA_MUNICIPAL.contains(e.path("descricao_natureza_juridica_estabelecimento").asText())
                && e.path("codigo_motivo_desabilitacao_estabelecimento").isNull()
                && !TIPOS_EXCLUIDOS.contains(tipo)
                && lat != null && lon != null && lat.isNumber() && lon.isNumber()
                && dentroDoRn(lat.asDouble(), lon.asDouble());
        if (!valido) {
            return java.util.Optional.empty();
        }
        String nome = texto(e, "nome_fantasia");
        String numero = texto(e, "numero_estabelecimento");
        String rua = texto(e, "endereco_estabelecimento");
        return java.util.Optional.of(new UnidadeSaude(
                e.path("codigo_cnes").asLong(),
                nome != null ? nome : texto(e, "nome_razao_social"),
                tipo,
                DESCRICAO_TIPO.getOrDefault(tipo, "Tipo " + tipo),
                TIPOS_HOSPITAL.contains(tipo) ? "hospital" : tipo == 43 ? "pharmacy" : "clinic",
                cidade.codigoIbge(),
                cidade.id(),
                cidade.nome(),
                rua == null ? null : numero == null ? rua : rua + ", " + numero,
                texto(e, "bairro_estabelecimento"),
                texto(e, "codigo_cep_estabelecimento"),
                texto(e, "numero_telefone_estabelecimento"),
                texto(e, "endereco_email_estabelecimento"),
                "SIM".equalsIgnoreCase(texto(e, "estabelecimento_faz_atendimento_ambulatorial_sus")),
                texto(e, "descricao_turno_atendimento"),
                lat.asDouble(),
                lon.asDouble(),
                texto(e, "data_atualizacao")));
    }

    static boolean dentroDoRn(double lat, double lon) {
        return lat > -7.0 && lat < -4.8 && lon > -38.6 && lon < -34.9;
    }

    private static String texto(JsonNode e, String campo) {
        JsonNode v = e.get(campo);
        if (v == null || v.isNull()) {
            return null;
        }
        String s = v.asText().trim();
        return s.isEmpty() ? null : s;
    }
}
