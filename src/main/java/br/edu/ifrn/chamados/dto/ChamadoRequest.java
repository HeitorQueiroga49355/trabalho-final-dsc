package br.edu.ifrn.chamados.dto;

import br.edu.ifrn.chamados.entity.Prioridade;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Entrada para abrir chamado. Note que NÃO existe solicitanteId: o solicitante
 * é sempre o usuário autenticado (vem do token), nunca um id enviado pelo cliente.
 */
public record ChamadoRequest(
        @NotBlank @Size(max = 120) String titulo,
        @NotBlank @Size(max = 1000) String descricao,
        @NotBlank @Size(max = 120) String local,
        @NotNull Prioridade prioridade,
        @NotNull Long categoriaId) {
}
