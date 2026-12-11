package br.ufrn.imd.falagrandenatal.poi;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.List;

/**
 * Ponto de interesse genérico (escola, praça...), publicado como
 * {@code PointOfInterest} dos Smart Data Models da FIWARE.
 *
 * @param id          identificador NGSI-LD completo
 * @param nome        nome do lugar
 * @param descricao   tipo do lugar, em português
 * @param categorias  categorias no padrão do OpenStreetMap ("education", "school", "park"...)
 * @param cidadeId    id NGSI-LD da Cidade (urn:ngsi-ld:Cidade:...)
 * @param cidadeNome  nome do município
 * @param endereco    logradouro e número, quando houver
 * @param bairro      bairro ou localidade, quando houver
 * @param cep         CEP, quando houver
 * @param fonte       URL da fonte dos dados
 * @param provedor    quem publica os dados
 * @param codigoFonte identificador do registro na fonte
 * @param latitude    latitude, em graus
 * @param longitude   longitude, em graus
 */
public record PontoDeInteresse(
        String id,
        String nome,
        String descricao,
        List<String> categorias,
        String cidadeId,
        String cidadeNome,
        String endereco,
        String bairro,
        String cep,
        String fonte,
        String provedor,
        String codigoFonte,
        double latitude,
        double longitude) {

    public static final String TIPO = "PointOfInterest";

    public ObjectNode paraNgsiLd(ObjectMapper json) {
        ObjectNode e = json.createObjectNode();
        e.put("id", id);
        e.put("type", TIPO);
        prop(json, e, "name", nome);
        prop(json, e, "description", descricao);

        ObjectNode cat = json.createObjectNode().put("type", "Property");
        categorias.forEach(cat.putArray("value")::add);
        e.set("category", cat);

        ObjectNode addr = json.createObjectNode();
        if (endereco != null) addr.put("streetAddress", endereco);
        if (bairro != null) addr.put("district", bairro);
        if (cep != null) addr.put("postalCode", cep);
        addr.put("addressLocality", cidadeNome);
        addr.put("addressRegion", "RN");
        addr.put("addressCountry", "BR");
        e.set("address", json.createObjectNode().put("type", "Property").set("value", addr));

        prop(json, e, "source", fonte);
        prop(json, e, "dataProvider", provedor);
        prop(json, e, "codigoFonte", codigoFonte);
        e.set("refCidade", json.createObjectNode().put("type", "Relationship").put("object", cidadeId));

        ObjectNode ponto = json.createObjectNode().put("type", "Point");
        ponto.putArray("coordinates").add(longitude).add(latitude);
        e.set("location", json.createObjectNode().put("type", "GeoProperty").set("value", ponto));
        return e;
    }

    private static void prop(ObjectMapper json, ObjectNode e, String nome, String valor) {
        if (valor != null && !valor.isBlank()) {
            e.set(nome, json.createObjectNode().put("type", "Property").put("value", valor));
        }
    }
}
