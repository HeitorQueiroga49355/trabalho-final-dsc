package br.edu.ifrn.chamados.exception;

/** Violação de regra de negócio (ex.: assumir chamado que não está ABERTO, sigla duplicada). Vira HTTP 409. */
public class RegraNegocioException extends RuntimeException {
    public RegraNegocioException(String mensagem) {
        super(mensagem);
    }
}
