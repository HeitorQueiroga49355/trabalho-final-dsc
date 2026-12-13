package br.edu.ifrn.chamados.service;

import br.edu.ifrn.chamados.dto.CategoriaRequest;
import br.edu.ifrn.chamados.dto.CategoriaResponse;
import br.edu.ifrn.chamados.entity.Categoria;
import br.edu.ifrn.chamados.exception.RecursoNaoEncontradoException;
import br.edu.ifrn.chamados.exception.RegraNegocioException;
import br.edu.ifrn.chamados.mapper.CategoriaMapper;
import br.edu.ifrn.chamados.repository.CategoriaRepository;
import br.edu.ifrn.chamados.repository.ChamadoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final ChamadoRepository chamadoRepository;
    private final SetorService setorService;
    private final CategoriaMapper categoriaMapper;

    public CategoriaService(CategoriaRepository categoriaRepository, ChamadoRepository chamadoRepository,
                            SetorService setorService, CategoriaMapper categoriaMapper) {
        this.categoriaRepository = categoriaRepository;
        this.chamadoRepository = chamadoRepository;
        this.setorService = setorService;
        this.categoriaMapper = categoriaMapper;
    }

    @Transactional(readOnly = true)
    public List<CategoriaResponse> listar() {
        return categoriaMapper.toResponseList(categoriaRepository.findAll());
    }

    @Transactional(readOnly = true)
    public CategoriaResponse buscar(Long id) {
        return categoriaMapper.toResponse(buscarEntidade(id));
    }

    @Transactional
    public CategoriaResponse criar(CategoriaRequest request) {
        Categoria categoria = categoriaMapper.toEntity(request);
        categoria.setSetor(setorService.buscarEntidade(request.setorId()));
        return categoriaMapper.toResponse(categoriaRepository.save(categoria));
    }

    @Transactional
    public CategoriaResponse atualizar(Long id, CategoriaRequest request) {
        Categoria categoria = buscarEntidade(id);
        categoriaMapper.atualizar(request, categoria);
        categoria.setSetor(setorService.buscarEntidade(request.setorId()));
        return categoriaMapper.toResponse(categoria);
    }

    @Transactional
    public void excluir(Long id) {
        Categoria categoria = buscarEntidade(id);
        if (chamadoRepository.existsByCategoriaId(id)) {
            throw new RegraNegocioException("Categoria possui chamados e não pode ser excluída");
        }
        categoriaRepository.delete(categoria);
    }

    Categoria buscarEntidade(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Categoria " + id + " não encontrada"));
    }
}
