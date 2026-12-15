package br.edu.ifrn.chamados.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

/** Atualização PARCIAL (PATCH): todos os campos são opcionais; o que vier null é ignorado. */
public record TecnicoUpdateRequest(
        @Size(max = 100) String nome,
        @Email @Size(max = 120) String email,
        @Size(min = 6, max = 60) String senha,
        @Size(max = 20) String matricula,
        Long setorId) {
}
