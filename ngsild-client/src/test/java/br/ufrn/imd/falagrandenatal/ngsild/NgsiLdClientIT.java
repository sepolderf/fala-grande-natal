package br.ufrn.imd.falagrandenatal.ngsild;

import br.ufrn.imd.falagrandenatal.cidades.Cidade;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Testes contra um Scorpio rodando (docker compose up -d). Pulados se o broker não responder. */
class NgsiLdClientIT {

    private final NgsiLdClient broker = NgsiLdClient.doAmbiente();
    private final Cidade teste = new Cidade("0000000", "Cidade Teste IT", -5.80, -35.20);
    private final Cidade vizinha = new Cidade("0000001", "Vizinha Teste IT", -5.85, -35.25);
    private final Cidade distante = new Cidade("0000002", "Distante Teste IT", -6.60, -36.00);

    @BeforeEach
    void exigeBroker() {
        assumeTrue(broker.disponivel(), "Scorpio fora do ar — rode 'docker compose up -d'");
        limpar();
    }

    @AfterEach
    void limpar() {
        broker.apagar(teste.id());
        broker.apagar(vizinha.id());
        broker.apagar(distante.id());
    }

    @Test
    void criaLeAtualizaEApaga() {
        assertTrue(broker.criar(teste.paraNgsiLd(broker.json())));
        assertFalse(broker.criar(teste.paraNgsiLd(broker.json())), "segunda criação deve dar 409");

        JsonNode lida = broker.ler(teste.id()).orElseThrow();
        assertEquals("Cidade Teste IT", lida.at("/nome/value").asText());

        broker.atualizarPropriedade(teste.id(), "nome", "Cidade Renomeada");
        assertEquals("Cidade Renomeada", broker.ler(teste.id()).orElseThrow().at("/nome/value").asText());

        assertTrue(broker.apagar(teste.id()));
        assertTrue(broker.ler(teste.id()).isEmpty());
    }

    @Test
    void criarOuAtualizarEIdempotente() {
        broker.criarOuAtualizar(teste.paraNgsiLd(broker.json()));
        broker.criarOuAtualizar(teste.paraNgsiLd(broker.json()));
        assertTrue(broker.ler(teste.id()).isPresent());
    }

    @Test
    void consultaGeograficaFiltraPorDistancia() {
        broker.criar(teste.paraNgsiLd(broker.json()));
        broker.criar(vizinha.paraNgsiLd(broker.json()));
        broker.criar(distante.paraNgsiLd(broker.json()));

        List<String> proximas = broker.listarProximas(Cidade.TIPO, -35.20, -5.80, 20_000).stream()
                .map(e -> e.get("id").asText()).toList();

        assertTrue(proximas.contains(teste.id()));
        assertTrue(proximas.contains(vizinha.id()));
        assertFalse(proximas.contains(distante.id()));
    }
}
