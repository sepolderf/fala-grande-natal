package br.ufrn.imd.falagrandenatal.ngsild;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Cliente mínimo da API NGSI-LD (ETSI GS CIM 009).
 *
 * <p>Fala com qualquer broker NGSI-LD; no projeto usamos o Scorpio. Todas as
 * entidades são enviadas com o {@code @context} informado no construtor.
 */
public class NgsiLdClient {

    /** Contexto central do NGSI-LD, publicado pela ETSI. */
    public static final String CORE_CONTEXT =
            "https://uri.etsi.org/ngsi-ld/v1/ngsi-ld-core-context.jsonld";

    private static final String LD_JSON = "application/ld+json";
    private static final int TAMANHO_PAGINA = 100;

    private final String brokerUrl;
    private final String context;
    private final HttpClient http;
    private final ObjectMapper json = new ObjectMapper();

    public NgsiLdClient(String brokerUrl) {
        this(brokerUrl, CORE_CONTEXT);
    }

    public NgsiLdClient(String brokerUrl, String context) {
        this.brokerUrl = brokerUrl.replaceAll("/+$", "");
        this.context = context;
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .proxy(HttpClient.Builder.NO_PROXY)
                .build();
    }

    /** Contexto do projeto, como o broker o enxerga na rede interna do Docker. */
    public static final String CONTEXTO_PROJETO = "http://fgn-context/fgn-context.jsonld";

    /**
     * Lê BROKER_URL e CONTEXT_URL do ambiente. Sem elas, usa o Scorpio local na
     * porta 9090 e o contexto do projeto (termos dos Smart Data Models).
     */
    public static NgsiLdClient doAmbiente() {
        return new NgsiLdClient(variavel("BROKER_URL", "http://localhost:9090"),
                variavel("CONTEXT_URL", CONTEXTO_PROJETO));
    }

    private static String variavel(String nome, String padrao) {
        String v = System.getenv(nome);
        return v == null || v.isBlank() ? padrao : v;
    }

    public String contexto() {
        return context;
    }

    /** Cria a entidade. Devolve {@code false} se ela já existia (HTTP 409). */
    public boolean criar(ObjectNode entidade) {
        ObjectNode corpo = entidade.deepCopy().put("@context", context);
        HttpResponse<String> r = enviar(HttpRequest.newBuilder(uri("/entities"))
                .header("Content-Type", LD_JSON)
                .POST(HttpRequest.BodyPublishers.ofString(corpo.toString())));
        if (r.statusCode() == 409) {
            return false;
        }
        exigir(r, 201);
        return true;
    }

    /** Cria a entidade ou, se já existir, substitui os atributos enviados. */
    public void criarOuAtualizar(ObjectNode entidade) {
        if (!criar(entidade)) {
            ObjectNode atributos = entidade.deepCopy();
            String id = atributos.remove("id").asText();
            atributos.remove("type");
            atributos.put("@context", context);
            HttpResponse<String> r = enviar(HttpRequest.newBuilder(uri("/entities/" + codificar(id) + "/attrs"))
                    .header("Content-Type", LD_JSON)
                    .POST(HttpRequest.BodyPublishers.ofString(atributos.toString())));
            exigir(r, 204, 207);
        }
    }

    /** Lê uma entidade pelo id, em formato normalizado. */
    public Optional<JsonNode> ler(String id) {
        HttpResponse<String> r = enviar(HttpRequest.newBuilder(uri("/entities/" + codificar(id)))
                .header("Accept", LD_JSON)
                .header("Link", link())
                .GET());
        if (r.statusCode() == 404) {
            return Optional.empty();
        }
        exigir(r, 200);
        return Optional.of(parse(r.body()));
    }

    /** Lista todas as entidades de um tipo, percorrendo todas as páginas. */
    public List<JsonNode> listarPorTipo(String tipo) {
        return consultar("type=" + codificar(tipo));
    }

    /** Entidades de um tipo a até {@code metros} de um ponto (lon, lat). */
    public List<JsonNode> listarProximas(String tipo, double lon, double lat, int metros) {
        return consultar("type=" + codificar(tipo)
                + "&georel=" + codificar("near;maxDistance==" + metros)
                + "&geometry=Point"
                + "&coordinates=" + codificar("[" + lon + "," + lat + "]"));
    }

    /** Atualiza o valor de uma Property da entidade. */
    public void atualizarPropriedade(String id, String atributo, Object valor) {
        ObjectNode corpo = json.createObjectNode();
        corpo.put("type", "Property");
        corpo.set("value", json.valueToTree(valor));
        corpo.put("@context", context);
        HttpResponse<String> r = enviar(HttpRequest.newBuilder(
                        uri("/entities/" + codificar(id) + "/attrs/" + codificar(atributo)))
                .header("Content-Type", LD_JSON)
                .method("PATCH", HttpRequest.BodyPublishers.ofString(corpo.toString())));
        exigir(r, 204);
    }

    /** Apaga a entidade. Devolve {@code false} se ela não existia. */
    public boolean apagar(String id) {
        HttpResponse<String> r = enviar(HttpRequest.newBuilder(uri("/entities/" + codificar(id))).DELETE());
        if (r.statusCode() == 404) {
            return false;
        }
        exigir(r, 204);
        return true;
    }

    /** Verifica se o broker responde. */
    public boolean disponivel() {
        try {
            HttpResponse<String> r = http.send(HttpRequest.newBuilder(uri("/types"))
                            .header("Accept", "application/json")
                            .timeout(Duration.ofSeconds(3)).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            return r.statusCode() / 100 == 2;
        } catch (IOException e) {
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    public ObjectMapper json() {
        return json;
    }

    private List<JsonNode> consultar(String filtro) {
        List<JsonNode> todas = new ArrayList<>();
        for (int offset = 0; ; offset += TAMANHO_PAGINA) {
            HttpResponse<String> r = enviar(HttpRequest.newBuilder(
                            uri("/entities?" + filtro + "&limit=" + TAMANHO_PAGINA + "&offset=" + offset))
                    .header("Accept", LD_JSON)
                    .header("Link", link())
                    .GET());
            exigir(r, 200);
            JsonNode pagina = parse(r.body());
            pagina.forEach(todas::add);
            if (pagina.size() < TAMANHO_PAGINA) {
                return todas;
            }
        }
    }

    /** Cabeçalho Link que diz ao broker com qual @context compactar a resposta. */
    private String link() {
        return "<" + context + ">; rel=\"http://www.w3.org/ns/json-ld#context\"; type=\"application/ld+json\"";
    }

    private URI uri(String caminho) {
        return URI.create(brokerUrl + "/ngsi-ld/v1" + caminho);
    }

    private HttpResponse<String> enviar(HttpRequest.Builder req) {
        try {
            return http.send(req.timeout(Duration.ofSeconds(15)).build(), HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            throw new NgsiLdException("Broker indisponível em " + brokerUrl, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new NgsiLdException("Requisição interrompida", e);
        }
    }

    private static void exigir(HttpResponse<String> r, int... esperados) {
        for (int s : esperados) {
            if (r.statusCode() == s) {
                return;
            }
        }
        throw new NgsiLdException(r.request().method() + " " + r.uri() + " → HTTP " + r.statusCode() + ": " + r.body());
    }

    private JsonNode parse(String corpo) {
        try {
            return json.readTree(corpo);
        } catch (IOException e) {
            throw new NgsiLdException("Resposta inválida do broker: " + corpo, e);
        }
    }

    private static String codificar(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }
}
