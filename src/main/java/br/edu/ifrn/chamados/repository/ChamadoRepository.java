package br.edu.ifrn.chamados.repository;

import br.edu.ifrn.chamados.entity.Chamado;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ChamadoRepository extends JpaRepository<Chamado, Long> {

    /*
     * Todas as relações são LAZY. Como o ChamadoResponse precisa de categoria, setor, solicitante e técnico,
     * o @EntityGraph faz um único SELECT com JOINs em vez de 1 + N consultas (problema N+1).
     */

    @EntityGraph(attributePaths = {"categoria", "categoria.setor", "solicitante", "tecnico"})
    List<Chamado> findAllByOrderByDataAberturaDesc();

    @EntityGraph(attributePaths = {"categoria", "categoria.setor", "solicitante", "tecnico"})
    List<Chamado> findBySolicitanteIdOrderByDataAberturaDesc(Long solicitanteId);

    /** Chamados do setor = chamados cuja categoria pertence ao setor. */
    @EntityGraph(attributePaths = {"categoria", "categoria.setor", "solicitante", "tecnico"})
    List<Chamado> findByCategoriaSetorIdOrderByDataAberturaDesc(Long setorId);

    @Override
    @EntityGraph(attributePaths = {"categoria", "categoria.setor", "solicitante", "tecnico"})
    Optional<Chamado> findById(Long id);

    boolean existsByCategoriaId(Long categoriaId);
}
