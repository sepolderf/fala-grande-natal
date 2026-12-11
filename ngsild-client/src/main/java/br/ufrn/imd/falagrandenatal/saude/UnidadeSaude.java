package br.ufrn.imd.falagrandenatal.saude;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * Unidade de saúde da rede municipal, vinda do CNES (Ministério da Saúde).
 *
 * <p>Publicada como {@code PointOfInterest}, dos Smart Data Models da FIWARE
 * (dataModel.PointOfInterest), com {@code category} no padrão de etiquetas do
 * OpenStreetMap ("hospital", "clinic"...).
 */
public record UnidadeSaude(
        long codigoCnes,
        String nome,
        int tipoUnidade,
        String descricaoTipo,
        String categoria,
        String codigoIbgeMunicipio,
        String cidadeId,
        String cidadeNome,
        String endereco,
        String bairro,
        String cep,
        String telefone,
        String email,
        boolean atendimentoSus,
        String turnoAtendimento,
        double latitude,
        double longitude,
        String dataAtualizacao) {

    public static final String TIPO = "PointOfInterest";
    public static final String FONTE = "https://apidadosabertos.saude.gov.br/cnes/estabelecimentos";

    public String id() {
        return "urn:ngsi-ld:PointOfInterest:cnes:" + codigoCnes;
    }

    public ObjectNode paraNgsiLd(ObjectMapper json) {
        ObjectNode e = json.createObjectNode();
        e.put("id", id());
        e.put("type", TIPO);
        prop(json, e, "name", nome);
        prop(json, e, "description", descricaoTipo);

        ObjectNode cat = json.createObjectNode().put("type", "Property");
        cat.putArray("value").add("healthcare").add(categoria);
        e.set("category", cat);

        ObjectNode addr = json.createObjectNode();
        if (endereco != null) addr.put("streetAddress", endereco);
        if (bairro != null) addr.put("district", bairro);
        if (cep != null) addr.put("postalCode", cep);
        addr.put("addressLocality", cidadeNome);
        addr.put("addressRegion", "RN");
        addr.put("addressCountry", "BR");
        e.set("address", json.createObjectNode().put("type", "Property").set("value", addr));

        if (telefone != null || email != null) {
            ObjectNode contato = json.createObjectNode();
            if (telefone != null) contato.put("telephone", telefone);
            if (email != null) contato.put("email", email);
            e.set("contactPoint", json.createObjectNode().put("type", "Property").set("value", contato));
        }

        prop(json, e, "source", FONTE);
        prop(json, e, "dataProvider", "CNES - Ministério da Saúde");
        prop(json, e, "codigoCnes", String.valueOf(codigoCnes));
        prop(json, e, "tipoUnidadeCnes", tipoUnidade + " - " + descricaoTipo);
        e.set("atendimentoSus", json.createObjectNode().put("type", "Property").put("value", atendimentoSus));
        if (turnoAtendimento != null) prop(json, e, "turnoAtendimento", turnoAtendimento);

        e.set("refCidade", json.createObjectNode().put("type", "Relationship").put("object", cidadeId));

        ObjectNode ponto = json.createObjectNode().put("type", "Point");
        ponto.putArray("coordinates").add(longitude).add(latitude);
        e.set("location", json.createObjectNode().put("type", "GeoProperty").set("value", ponto));
        return e;
    }

    private static void prop(ObjectMapper json, ObjectNode e, String nome, String valor) {
        if (valor != null) {
            e.set(nome, json.createObjectNode().put("type", "Property").put("value", valor));
        }
    }
}
