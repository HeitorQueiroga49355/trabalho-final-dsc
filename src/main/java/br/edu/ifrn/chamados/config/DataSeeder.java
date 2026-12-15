package br.edu.ifrn.chamados.config;

import br.edu.ifrn.chamados.entity.TipoUsuario;
import br.edu.ifrn.chamados.entity.Usuario;
import br.edu.ifrn.chamados.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Seed: roda uma vez quando a aplicação sobe e cria o ADMIN, caso ainda não exista.
 * Email e senha vêm das variáveis ADMIN_EMAIL e ADMIN_SENHA (docker-compose.yml).
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final String adminSenha;

    public DataSeeder(UsuarioRepository usuarioRepository,
                      PasswordEncoder passwordEncoder,
                      @Value("${seed.admin.email}") String adminEmail,
                      @Value("${seed.admin.senha}") String adminSenha) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail;
        this.adminSenha = adminSenha;
    }

    @Override
    public void run(String... args) {
        if (usuarioRepository.existsByEmail(adminEmail)) {
            return;
        }
        Usuario admin = new Usuario();
        admin.setNome("Administrador");
        admin.setEmail(adminEmail);
        admin.setSenha(passwordEncoder.encode(adminSenha));
        admin.setTipo(TipoUsuario.ADMIN);
        usuarioRepository.save(admin);
        log.info("Usuário ADMIN criado pelo seed: {}", adminEmail);
    }
}
