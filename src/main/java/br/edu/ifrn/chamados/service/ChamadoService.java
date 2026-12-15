package br.edu.ifrn.chamados.service;

import br.edu.ifrn.chamados.dto.ChamadoRequest;
import br.edu.ifrn.chamados.dto.ChamadoResponse;
import br.edu.ifrn.chamados.dto.EncerrarChamadoRequest;
import br.edu.ifrn.chamados.dto.InteracaoRequest;
import br.edu.ifrn.chamados.dto.InteracaoResponse;
import br.edu.ifrn.chamados.entity.Chamado;
import br.edu.ifrn.chamados.entity.Interacao;
import br.edu.ifrn.chamados.entity.StatusChamado;
import br.edu.ifrn.chamados.entity.Usuario;
import br.edu.ifrn.chamados.exception.RecursoNaoEncontradoException;
import br.edu.ifrn.chamados.exception.RegraNegocioException;
import br.edu.ifrn.chamados.mapper.ChamadoMapper;
import br.edu.ifrn.chamados.mapper.InteracaoMapper;
import br.edu.ifrn.chamados.repository.ChamadoRepository;
import br.edu.ifrn.chamados.repository.InteracaoRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Regras de negócio dos chamados e do histórico (interações).
 * O "usuario" recebido em cada método é SEMPRE o usuário autenticado (vem do token JWT via
 * @AuthenticationPrincipal no controller) — nunca um id enviado pelo cliente.
 */
@Service
public class ChamadoService {

    private final ChamadoRepository chamadoRepository;
    private final InteracaoRepository interacaoRepository;
    private final CategoriaService categoriaService;
    private final ChamadoMapper chamadoMapper;
    private final InteracaoMapper interacaoMapper;

    public ChamadoService(ChamadoRepository chamadoRepository, InteracaoRepository interacaoRepository,
                          CategoriaService categoriaService, ChamadoMapper chamadoMapper,
                          InteracaoMapper interacaoMapper) {
        this.chamadoRepository = chamadoRepository;
        this.interacaoRepository = interacaoRepository;
        this.categoriaService = categoriaService;
        this.chamadoMapper = chamadoMapper;
        this.interacaoMapper = interacaoMapper;
    }

    // ---------------------------------------------------------------- SOLICITANTE abre

    @Transactional
    public ChamadoResponse abrir(ChamadoRequest request, Usuario solicitante) {
        Chamado chamado = chamadoMapper.toEntity(request);
        chamado.setCategoria(categoriaService.buscarEntidade(request.categoriaId()));
        chamado.setSolicitante(solicitante);
        chamado.setStatus(StatusChamado.ABERTO);
        chamado.setDataAbertura(LocalDateTime.now());
        return chamadoMapper.toResponse(chamadoRepository.save(chamado));
    }

    // ---------------------------------------------------------------- Listagem depende do perfil

    @Transactional(readOnly = true)
    public List<ChamadoResponse> listar(Usuario usuario) {
        List<Chamado> chamados = switch (usuario.getTipo()) {
            case ADMIN -> chamadoRepository.findAllByOrderByDataAberturaDesc();
            case SOLICITANTE -> chamadoRepository.findBySolicitanteIdOrderByDataAberturaDesc(usuario.getId());
            case TECNICO -> chamadoRepository.findByCategoriaSetorIdOrderByDataAberturaDesc(usuario.getSetor().getId());
        };
        return chamadoMapper.toResponseList(chamados);
    }

    @Transactional(readOnly = true)
    public ChamadoResponse buscar(Long id, Usuario usuario) {
        Chamado chamado = buscarEntidade(id);
        verificarAcesso(chamado, usuario);
        return chamadoMapper.toResponse(chamado);
    }

    // ---------------------------------------------------------------- TECNICO assume e encerra

    /** ABERTO -> EM_ATENDIMENTO. O técnico autenticado passa a ser o responsável. */
    @Transactional
    public ChamadoResponse assumir(Long id, Usuario tecnico) {
        Chamado chamado = buscarEntidade(id);
        verificarMesmoSetor(chamado, tecnico);
        if (chamado.getStatus() != StatusChamado.ABERTO) {
            throw new RegraNegocioException("Só é possível assumir chamados com status ABERTO (atual: "
                    + chamado.getStatus() + ")");
        }
        chamado.setTecnico(tecnico);
        chamado.setStatus(StatusChamado.EM_ATENDIMENTO);
        return chamadoMapper.toResponse(chamado);
    }

    /** EM_ATENDIMENTO -> RESOLVIDO, registrando a solução e a data de fechamento. */
    @Transactional
    public ChamadoResponse encerrar(Long id, EncerrarChamadoRequest request, Usuario tecnico) {
        Chamado chamado = buscarEntidade(id);
        verificarMesmoSetor(chamado, tecnico);
        if (chamado.getStatus() != StatusChamado.EM_ATENDIMENTO) {
            throw new RegraNegocioException("Só é possível encerrar chamados EM_ATENDIMENTO (atual: "
                    + chamado.getStatus() + ")");
        }
        if (!chamado.getTecnico().getId().equals(tecnico.getId())) {
            throw new AccessDeniedException("Apenas o técnico que assumiu o chamado pode encerrá-lo");
        }
        chamado.setSolucao(request.solucao());
        chamado.setStatus(StatusChamado.RESOLVIDO);
        chamado.setDataFechamento(LocalDateTime.now());
        return chamadoMapper.toResponse(chamado);
    }

    // ---------------------------------------------------------------- Histórico (interações)

    @Transactional
    public InteracaoResponse adicionarInteracao(Long chamadoId, InteracaoRequest request, Usuario autor) {
        Chamado chamado = buscarEntidade(chamadoId);
        verificarAcesso(chamado, autor);
        if (chamado.getStatus() == StatusChamado.RESOLVIDO) {
            throw new RegraNegocioException("Não é possível adicionar interação em chamado RESOLVIDO");
        }
        Interacao interacao = interacaoMapper.toEntity(request);
        interacao.setChamado(chamado);
        interacao.setAutor(autor);
        interacao.setDataHora(LocalDateTime.now());
        return interacaoMapper.toResponse(interacaoRepository.save(interacao));
    }

    @Transactional(readOnly = true)
    public List<InteracaoResponse> listarInteracoes(Long chamadoId, Usuario usuario) {
        Chamado chamado = buscarEntidade(chamadoId);
        verificarAcesso(chamado, usuario);
        return interacaoMapper.toResponseList(interacaoRepository.findByChamadoIdOrderByDataHoraAsc(chamadoId));
    }

    // ---------------------------------------------------------------- Regras de acesso

    /**
     * Regra de DONO DO RECURSO: compara o chamado com o usuário autenticado.
     * ADMIN vê tudo; SOLICITANTE só os próprios; TECNICO só os do seu setor.
     */
    private void verificarAcesso(Chamado chamado, Usuario usuario) {
        switch (usuario.getTipo()) {
            case ADMIN -> { }
            case SOLICITANTE -> {
                if (!chamado.getSolicitante().getId().equals(usuario.getId())) {
                    throw new AccessDeniedException("Você só pode acessar os seus próprios chamados");
                }
            }
            case TECNICO -> verificarMesmoSetor(chamado, usuario);
        }
    }

    /** Um técnico não pode assumir, encerrar nem ver chamado de outro setor. O setor do chamado é o da categoria. */
    private void verificarMesmoSetor(Chamado chamado, Usuario tecnico) {
        Long setorDoChamado = chamado.getCategoria().getSetor().getId();
        Long setorDoTecnico = tecnico.getSetor() == null ? null : tecnico.getSetor().getId();
        if (!setorDoChamado.equals(setorDoTecnico)) {
            throw new AccessDeniedException("Este chamado pertence a outro setor");
        }
    }

    private Chamado buscarEntidade(Long id) {
        return chamadoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Chamado " + id + " não encontrado"));
    }
}
