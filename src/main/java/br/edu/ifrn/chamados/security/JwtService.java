package br.edu.ifrn.chamados.security;

import br.edu.ifrn.chamados.entity.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * Emite e valida os tokens JWT (assinatura HMAC-SHA256).
 * Chave e expiração vêm das variáveis de ambiente JWT_SECRET e JWT_EXPIRATION (docker-compose.yml).
 */
@Service
public class JwtService {

    private final SecretKey chave;
    private final long expiracaoMs;

    public JwtService(@Value("${jwt.secret}") String segredo,
                      @Value("${jwt.expiration}") long expiracaoMs) {
        this.chave = Keys.hmacShaKeyFor(segredo.getBytes(StandardCharsets.UTF_8));
        this.expiracaoMs = expiracaoMs;
    }

    /** Conteúdo do token: sub = email, perfil, nome, iat (emitido em) e exp (expira em). */
    public String gerarToken(Usuario usuario) {
        Date agora = new Date();
        return Jwts.builder()
                .subject(usuario.getEmail())
                .claim("perfil", usuario.getTipo().name())
                .claim("nome", usuario.getNome())
                .issuedAt(agora)
                .expiration(new Date(agora.getTime() + expiracaoMs))
                .signWith(chave)
                .compact();
    }

    /**
     * Valida assinatura e expiração e devolve o email (subject).
     * Lança JwtException se o token for inválido, adulterado ou expirado.
     */
    public String validarEExtrairEmail(String token) throws JwtException {
        Claims claims = Jwts.parser()
                .verifyWith(chave)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        return claims.getSubject();
    }

    public long getExpiracaoMs() {
        return expiracaoMs;
    }
}
