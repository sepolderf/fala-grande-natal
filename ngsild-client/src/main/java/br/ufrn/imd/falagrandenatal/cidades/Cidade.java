package br.ufrn.imd.falagrandenatal.cidades;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Município da Região Metropolitana de Natal.
 *
 * @param codigoIbge código do município no IBGE (7 dígitos)
 * @param nome       nome oficial
 * @param latitude   latitude da sede, em graus
 * @param longitude  longitude da sede, em graus
 */
public record Cidade(String codigoIbge, String nome, double latitude, double longitude) {

    public static final String TIPO = "Cidade";

    /** Nome sem acentos, em minúsculas e com hífens: "São Gonçalo do Amarante" → "sao-goncalo-do-amarante". */
    public String slug() {
        String semAcento = Normalizer.normalize(nome, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return semAcento.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
    }

    /** Identificador NGSI-LD: urn:ngsi-ld:Cidade:&lt;slug&gt;. */
    public String id() {
        return "urn:ngsi-ld:" + TIPO + ":" + slug();
    }

    /** Representação NGSI-LD normalizada (sem @context, que o cliente acrescenta). */
    public ObjectNode paraNgsiLd(ObjectMapper json) {
        ObjectNode e = json.createObjectNode();
        e.put("id", id());
        e.put("type", TIPO);
        propriedade(json, e, "nome", nome);
        propriedade(json, e, "codigoIbge", codigoIbge);
        ObjectNode ponto = json.createObjectNode().put("type", "Point");
        ponto.putArray("coordinates").add(longitude).add(latitude); // GeoJSON: [lon, lat]
        ObjectNode location = e.putObject("location");
        location.put("type", "GeoProperty");
        location.set("value", ponto);
        return e;
    }

    private static void propriedade(ObjectMapper json, ObjectNode e, String nome, String valor) {
        e.set(nome, json.createObjectNode().put("type", "Property").put("value", valor));
    }
}
