package br.edu.ifrn.chamados.service;

import br.edu.ifrn.chamados.dto.LoginRequest;
import br.edu.ifrn.chamados.dto.RegistroRequest;
import br.edu.ifrn.chamados.dto.TokenResponse;
import br.edu.ifrn.chamados.dto.UsuarioResponse;
import br.edu.ifrn.chamados.entity.TipoUsuario;
import br.edu.ifrn.chamados.entity.Usuario;
import br.edu.ifrn.chamados.exception.RegraNegocioException;
import br.edu.ifrn.chamados.mapper.UsuarioMapper;
import br.edu.ifrn.chamados.repository.UsuarioRepository;
import br.edu.ifrn.chamados.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final UsuarioMapper usuarioMapper;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(UsuarioRepository usuarioRepository, UsuarioMapper usuarioMapper,
                       PasswordEncoder passwordEncoder, AuthenticationManager authenticationManager,
                       JwtService jwtService) {
        this.usuarioRepository = usuarioRepository;
        this.usuarioMapper = usuarioMapper;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    /** Cadastro público: o perfil é SEMPRE SOLICITANTE, independente do que o cliente mandar. */
    @Transactional
    public UsuarioResponse registrar(RegistroRequest request) {
        if (usuarioRepository.existsByEmail(request.email())) {
            throw new RegraNegocioException("Já existe um usuário com o email " + request.email());
        }
        Usuario usuario = usuarioMapper.toEntity(request);
        usuario.setSenha(passwordEncoder.encode(request.senha()));
        usuario.setTipo(TipoUsuario.SOLICITANTE);
        usuario.setAtivo(true);
        return usuarioMapper.toResponse(usuarioRepository.save(usuario));
    }

    /**
     * O AuthenticationManager usa o UserDetailsService (busca pelo email) e o BCrypt para comparar a senha.
     * Se falhar, lança BadCredentialsException/DisabledException -> 401 no GlobalExceptionHandler.
     */
    @Transactional(readOnly = true)
    public TokenResponse login(LoginRequest request) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.senha()));
        Usuario usuario = (Usuario) auth.getPrincipal();
        String token = jwtService.gerarToken(usuario);
        return new TokenResponse(token, "Bearer", jwtService.getExpiracaoMs(),
                usuarioMapper.toResponse(usuario));
    }
}
