package br.edu.ifrn.chamados.dto;

public record TokenResponse(String token, String tipo, long expiraEmMs, UsuarioResponse usuario) {
}
