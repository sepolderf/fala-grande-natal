package br.ufrn.imd.falagrandenatal.cidades;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;

/** Os 15 municípios da Região Metropolitana de Natal, lidos de cidades-rm-natal.json. */
public final class CidadesRmNatal {

    private static final String RECURSO = "/cidades-rm-natal.json";

    private CidadesRmNatal() {
    }

    public static List<Cidade> todas() {
        try (InputStream in = CidadesRmNatal.class.getResourceAsStream(RECURSO)) {
            if (in == null) {
                throw new IllegalStateException("Recurso não encontrado: " + RECURSO);
            }
            return List.copyOf(new ObjectMapper().readValue(in, new TypeReference<List<Cidade>>() { }));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
