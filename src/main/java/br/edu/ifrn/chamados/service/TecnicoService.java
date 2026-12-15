package br.edu.ifrn.chamados.service;

import br.edu.ifrn.chamados.dto.TecnicoRequest;
import br.edu.ifrn.chamados.dto.TecnicoUpdateRequest;
import br.edu.ifrn.chamados.dto.UsuarioResponse;
import br.edu.ifrn.chamados.entity.TipoUsuario;
import br.edu.ifrn.chamados.entity.Usuario;
import br.edu.ifrn.chamados.exception.RecursoNaoEncontradoException;
import br.edu.ifrn.chamados.exception.RegraNegocioException;
import br.edu.ifrn.chamados.mapper.UsuarioMapper;
import br.edu.ifrn.chamados.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Gestão de técnicos (somente ADMIN): cadastrar, editar e desativar, vinculando cada um a um setor. */
@Service
public class TecnicoService {

    private final UsuarioRepository usuarioRepository;
    private final SetorService setorService;
    private final UsuarioMapper usuarioMapper;
    private final PasswordEncoder passwordEncoder;

    public TecnicoService(UsuarioRepository usuarioRepository, SetorService setorService,
                          UsuarioMapper usuarioMapper, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.setorService = setorService;
        this.usuarioMapper = usuarioMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar() {
        return usuarioMapper.toResponseList(usuarioRepository.findByTipoOrderByNome(TipoUsuario.TECNICO));
    }

    @Transactional(readOnly = true)
    public UsuarioResponse buscar(Long id) {
        return usuarioMapper.toResponse(buscarEntidade(id));
    }

    @Transactional
    public UsuarioResponse cadastrar(TecnicoRequest request) {
        if (usuarioRepository.existsByEmail(request.email())) {
            throw new RegraNegocioException("Já existe um usuário com o email " + request.email());
        }
        Usuario tecnico = usuarioMapper.toEntity(request);
        tecnico.setSenha(passwordEncoder.encode(request.senha()));
        tecnico.setTipo(TipoUsuario.TECNICO);
        tecnico.setSetor(setorService.buscarEntidade(request.setorId()));
        tecnico.setAtivo(true);
        return usuarioMapper.toResponse(usuarioRepository.save(tecnico));
    }

    /** PATCH: atualização parcial com @MappingTarget (campos null são ignorados pelo mapper). */
    @Transactional
    public UsuarioResponse editar(Long id, TecnicoUpdateRequest request) {
        Usuario tecnico = buscarEntidade(id);
        if (request.email() != null && !request.email().equals(tecnico.getEmail())
                && usuarioRepository.existsByEmail(request.email())) {
            throw new RegraNegocioException("Já existe um usuário com o email " + request.email());
        }
        usuarioMapper.atualizar(request, tecnico);
        if (request.senha() != null) {
            tecnico.setSenha(passwordEncoder.encode(request.senha()));
        }
        if (request.setorId() != null) {
            tecnico.setSetor(setorService.buscarEntidade(request.setorId()));
        }
        return usuarioMapper.toResponse(tecnico);
    }

    /** Exclusão lógica: o técnico não consegue mais logar, mas o histórico dos chamados é preservado. */
    @Transactional
    public UsuarioResponse desativar(Long id) {
        Usuario tecnico = buscarEntidade(id);
        tecnico.setAtivo(false);
        return usuarioMapper.toResponse(tecnico);
    }

    private Usuario buscarEntidade(Long id) {
        return usuarioRepository.findByIdAndTipo(id, TipoUsuario.TECNICO)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Técnico " + id + " não encontrado"));
    }
}
