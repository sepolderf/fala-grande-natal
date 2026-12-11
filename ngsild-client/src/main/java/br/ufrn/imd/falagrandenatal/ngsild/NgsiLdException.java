package br.ufrn.imd.falagrandenatal.ngsild;

/** Erro ao falar com o broker NGSI-LD. */
public class NgsiLdException extends RuntimeException {

    public NgsiLdException(String mensagem) {
        super(mensagem);
    }

    public NgsiLdException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
