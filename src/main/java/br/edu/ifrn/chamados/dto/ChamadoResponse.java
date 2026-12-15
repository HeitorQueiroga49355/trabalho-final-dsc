package br.edu.ifrn.chamados.dto;

import br.edu.ifrn.chamados.entity.Prioridade;
import br.edu.ifrn.chamados.entity.StatusChamado;

import java.time.LocalDateTime;

public record ChamadoResponse(
        Long id,
        String titulo,
        String descricao,
        String local,
        Prioridade prioridade,
        StatusChamado status,
        LocalDateTime dataAbertura,
        LocalDateTime dataFechamento,
        String solucao,
        Long categoriaId,
        String categoriaNome,
        String setorSigla,
        Long solicitanteId,
        String solicitanteNome,
        Long tecnicoId,
        String tecnicoNome) {
}
