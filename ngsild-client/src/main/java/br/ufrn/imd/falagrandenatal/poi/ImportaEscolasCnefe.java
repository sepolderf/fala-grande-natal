package br.ufrn.imd.falagrandenatal.poi;

import br.ufrn.imd.falagrandenatal.cidades.Cidade;
import br.ufrn.imd.falagrandenatal.cidades.CidadesRmNatal;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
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
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Extrai as escolas municipais da RM Natal do CNEFE (Cadastro Nacional de Endereços
 * para Fins Estatísticos, Censo 2022, IBGE), que traz as coordenadas de cada
 * estabelecimento de ensino (COD_ESPECIE = 4).
 *
 * <p>O CNEFE não diz se a escola é municipal, estadual ou privada. Aqui a escola é
 * considerada municipal pelo nome ("ESCOLA MUNICIPAL", "CMEI", "CENTRO MUNICIPAL
 * DE EDUCAÇÃO INFANTIL"...). É uma aproximação: escolas municipais sem essa palavra
 * no nome ficam de fora. O próximo passo é cruzar com o Censo Escolar do INEP.
 *
 * <p>Entrada: CSV do CNEFE já filtrado para ensino na RM Natal (scripts/baixar-cnefe.sh).
 */
public final class ImportaEscolasCnefe {

    static final String FONTE = "https://ftp.ibge.gov.br/Cadastro_Nacional_de_Enderecos_para_Fins_Estatisticos/Censo_Demografico_2022/Arquivos_CNEFE/";
    static final Pattern MUNICIPAL = Pattern.compile(
            "MUNICIPAL|^E\\.? ?M\\.? |^EM |\\bCMEI\\b|\\bC\\.M\\.E\\.I\\b|^UEI\\b|\\bCEMEI\\b");
    static final Pattern INFANTIL = Pattern.compile("INFANTIL|CMEI|CEMEI|C\\.M\\.E\\.I|CRECHE|^UEI\\b");

    private ImportaEscolasCnefe() {
    }

    public static void main(String[] args) throws IOException {
        List<String> linhas = Files.readAllLines(Path.of(args[0]), StandardCharsets.UTF_8);
        List<String> cab = List.of(linhas.getFirst().split(";", -1));
        Map<String, Cidade> cidades = CidadesRmNatal.todas().stream()
                .collect(Collectors.toMap(Cidade::codigoIbge, Function.identity()));
        Set<String> vistos = new HashSet<>();
        List<PontoDeInteresse> escolas = new ArrayList<>();
        for (String linha : linhas.subList(1, linhas.size())) {
            String[] c = linha.split(";", -1);
            converter(c, cab, cidades).filter(p -> vistos.add(p.cidadeId() + "|" + p.nome())).ifPresent(escolas::add);
        }
        escolas.sort(Comparator.comparing(PontoDeInteresse::cidadeNome).thenComparing(PontoDeInteresse::nome));
        new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT).writeValue(Path.of(args[1]).toFile(), escolas);
        System.out.println(escolas.size() + " escolas municipais gravadas em " + args[1]);
    }

    static Optional<PontoDeInteresse> converter(String[] c, List<String> cab, Map<String, Cidade> cidades) {
        String nome = campo(c, cab, "DSC_ESTABELECIMENTO");
        Cidade cidade = cidades.get(campo(c, cab, "COD_MUNICIPIO"));
        if (nome == null || cidade == null || !"4".equals(campo(c, cab, "COD_ESPECIE"))
                || !MUNICIPAL.matcher(nome).find()) {
            return Optional.empty();
        }
        double lat = Double.parseDouble(campo(c, cab, "LATITUDE"));
        double lon = Double.parseDouble(campo(c, cab, "LONGITUDE"));
        String logradouro = String.join(" ", naoNulos(campo(c, cab, "NOM_TIPO_SEGLOGR"),
                campo(c, cab, "NOM_TITULO_SEGLOGR"), campo(c, cab, "NOM_SEGLOGR")));
        String numero = campo(c, cab, "NUM_ENDERECO");
        boolean infantil = INFANTIL.matcher(nome).find();
        String codigo = campo(c, cab, "COD_UNICO_ENDERECO");
        return Optional.of(new PontoDeInteresse(
                "urn:ngsi-ld:PointOfInterest:cnefe:" + codigo,
                nome,
                infantil ? "Escola municipal de educação infantil" : "Escola municipal",
                List.of("education", infantil ? "kindergarten" : "school"),
                cidade.id(),
                cidade.nome(),
                logradouro.isBlank() ? null : numero == null || "0".equals(numero) ? logradouro : logradouro + ", " + numero,
                campo(c, cab, "DSC_LOCALIDADE"),
                campo(c, cab, "CEP"),
                FONTE,
                "IBGE - CNEFE (Censo 2022)",
                codigo,
                lat,
                lon));
    }

    private static List<String> naoNulos(String... v) {
        List<String> r = new ArrayList<>();
        for (String s : v) if (s != null) r.add(s);
        return r;
    }

    private static String campo(String[] c, List<String> cab, String nome) {
        int i = cab.indexOf(nome);
        if (i < 0 || i >= c.length) return null;
        String s = c[i].trim();
        return s.isEmpty() ? null : s;
    }
}
