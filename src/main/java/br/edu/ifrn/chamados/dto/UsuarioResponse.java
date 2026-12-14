package br.edu.ifrn.chamados.dto;

import br.edu.ifrn.chamados.entity.TipoUsuario;

/** Note: não existe campo "senha" aqui. A senha nunca sai da API. */
public record UsuarioResponse(
        Long id,
        String nome,
        String email,
        String matricula,
        TipoUsuario tipo,
        Long setorId,
        String setorNome,
        boolean ativo) {
}
