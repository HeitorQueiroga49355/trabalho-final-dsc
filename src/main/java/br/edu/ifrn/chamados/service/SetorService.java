package br.edu.ifrn.chamados.service;

import br.edu.ifrn.chamados.dto.SetorRequest;
import br.edu.ifrn.chamados.dto.SetorResponse;
import br.edu.ifrn.chamados.entity.Setor;
import br.edu.ifrn.chamados.entity.TipoUsuario;
import br.edu.ifrn.chamados.exception.RecursoNaoEncontradoException;
import br.edu.ifrn.chamados.exception.RegraNegocioException;
import br.edu.ifrn.chamados.mapper.SetorMapper;
import br.edu.ifrn.chamados.repository.CategoriaRepository;
import br.edu.ifrn.chamados.repository.SetorRepository;
import br.edu.ifrn.chamados.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SetorService {

    private final SetorRepository setorRepository;
    private final CategoriaRepository categoriaRepository;
    private final UsuarioRepository usuarioRepository;
    private final SetorMapper setorMapper;

    public SetorService(SetorRepository setorRepository, CategoriaRepository categoriaRepository,
                        UsuarioRepository usuarioRepository, SetorMapper setorMapper) {
        this.setorRepository = setorRepository;
        this.categoriaRepository = categoriaRepository;
        this.usuarioRepository = usuarioRepository;
        this.setorMapper = setorMapper;
    }

    @Transactional(readOnly = true)
    public List<SetorResponse> listar() {
        return setorMapper.toResponseList(setorRepository.findAll());
    }

    @Transactional(readOnly = true)
    public SetorResponse buscar(Long id) {
        return setorMapper.toResponse(buscarEntidade(id));
    }

    @Transactional
    public SetorResponse criar(SetorRequest request) {
        if (setorRepository.existsBySiglaIgnoreCase(request.sigla())) {
            throw new RegraNegocioException("Já existe um setor com a sigla " + request.sigla());
        }
        Setor setor = setorMapper.toEntity(request);
        setor.setSigla(setor.getSigla().toUpperCase());
        return setorMapper.toResponse(setorRepository.save(setor));
    }

    @Transactional
    public SetorResponse atualizar(Long id, SetorRequest request) {
        Setor setor = buscarEntidade(id);
        if (setorRepository.existsBySiglaIgnoreCaseAndIdNot(request.sigla(), id)) {
            throw new RegraNegocioException("Já existe um setor com a sigla " + request.sigla());
        }
        setorMapper.atualizar(request, setor); // @MappingTarget: altera a entidade gerenciada
        setor.setSigla(setor.getSigla().toUpperCase());
        // Sem save(): a entidade está gerenciada e o Hibernate faz o UPDATE no commit (dirty checking)
        return setorMapper.toResponse(setor);
    }

    @Transactional
    public void excluir(Long id) {
        Setor setor = buscarEntidade(id);
        if (categoriaRepository.existsBySetorId(id) || usuarioRepository.existsBySetorIdAndTipo(id, TipoUsuario.TECNICO)) {
            throw new RegraNegocioException("Setor possui categorias ou técnicos vinculados e não pode ser excluído");
        }
        setorRepository.delete(setor);
    }

    Setor buscarEntidade(Long id) {
        return setorRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Setor " + id + " não encontrado"));
    }
}
