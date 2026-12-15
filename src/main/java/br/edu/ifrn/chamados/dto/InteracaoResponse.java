package br.edu.ifrn.chamados.dto;

import br.edu.ifrn.chamados.entity.TipoUsuario;

import java.time.LocalDateTime;

public record InteracaoResponse(
        Long id,
        String texto,
        LocalDateTime dataHora,
        Long chamadoId,
        String autorNome,
        TipoUsuario autorTipo) {
}
