package br.edu.ifrn.chamados.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record InteracaoRequest(@NotBlank @Size(max = 1000) String texto) {
}
