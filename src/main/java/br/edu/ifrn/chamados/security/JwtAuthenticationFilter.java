package br.edu.ifrn.chamados.security;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Executa UMA vez por requisição, antes do UsernamePasswordAuthenticationFilter.
 * 1. Lê o cabeçalho "Authorization: Bearer <token>".
 * 2. Valida o token e extrai o email (subject).
 * 3. Carrega o usuário do banco pelo email (UserDetailsService).
 * 4. Coloca a Authentication no SecurityContext -> a requisição passa a estar autenticada.
 * Se o token faltar ou for inválido, o filtro só segue a cadeia sem autenticar; mais adiante o
 * Spring Security percebe que a rota exige autenticação e chama o JsonAuthenticationEntryPoint (401).
 *
 * Não é @Component de propósito: se fosse, o Spring Boot também o registraria como filtro
 * comum do servlet, fora da cadeia do Spring Security. Ele é criado no SecurityConfig.
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String PREFIXO = "Bearer ";

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;

    public JwtAuthenticationFilter(JwtService jwtService, UserDetailsService userDetailsService) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith(PREFIXO)) {
            chain.doFilter(request, response);
            return;
        }

        String token = header.substring(PREFIXO.length());
        try {
            String email = jwtService.validarEExtrairEmail(token);
            UserDetails usuario = userDetailsService.loadUserByUsername(email);

            if (usuario.isEnabled()) {
                var autenticacao = new UsernamePasswordAuthenticationToken(
                        usuario, null, usuario.getAuthorities());
                autenticacao.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(autenticacao);
            }
        } catch (JwtException | IllegalArgumentException | UsernameNotFoundException e) {
            // token inválido/expirado ou usuário inexistente: não autentica (vai resultar em 401)
            SecurityContextHolder.clearContext();
        }

        chain.doFilter(request, response);
    }
}
