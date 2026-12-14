package br.edu.ifrn.chamados.config;

import br.edu.ifrn.chamados.security.JsonAccessDeniedHandler;
import br.edu.ifrn.chamados.security.JsonAuthenticationEntryPoint;
import br.edu.ifrn.chamados.security.JwtAuthenticationFilter;
import br.edu.ifrn.chamados.security.JwtService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity // habilita @PreAuthorize nos controllers
public class SecurityConfig {

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;
    private final JsonAuthenticationEntryPoint authenticationEntryPoint;
    private final JsonAccessDeniedHandler accessDeniedHandler;

    public SecurityConfig(JwtService jwtService,
                          UserDetailsService userDetailsService,
                          JsonAuthenticationEntryPoint authenticationEntryPoint,
                          JsonAccessDeniedHandler accessDeniedHandler) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
        this.authenticationEntryPoint = authenticationEntryPoint;
        this.accessDeniedHandler = accessDeniedHandler;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // API stateless com token no cabeçalho: não há cookie de sessão, então CSRF não se aplica
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                // Regras por URL (a ordem importa: a primeira regra que casar vence)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/auth/registrar", "/auth/login").permitAll()
                        .requestMatchers("/error").permitAll()
                        // qualquer usuário logado pode consultar setores/categorias (o solicitante precisa escolher a categoria)
                        .requestMatchers(HttpMethod.GET, "/setores/**", "/categorias/**").authenticated()
                        // criar/editar/excluir setor e categoria + gestão de técnicos: só ADMIN
                        .requestMatchers("/setores/**", "/categorias/**", "/tecnicos/**").hasRole("ADMIN")
                        // abrir chamado: só SOLICITANTE
                        .requestMatchers(HttpMethod.POST, "/chamados").hasRole("SOLICITANTE")
                        // demais rotas de /chamados: autenticado + @PreAuthorize e regras no service
                        .anyRequest().authenticated())

                // Respostas JSON para 401 e 403 gerados na cadeia de filtros
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))

                // Nosso filtro JWT roda antes do filtro padrão de login por formulário
                .addFilterBefore(new JwtAuthenticationFilter(jwtService, userDetailsService),
                        UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Usado no AuthService para validar email + senha no login (DaoAuthenticationProvider + BCrypt). */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }
}
