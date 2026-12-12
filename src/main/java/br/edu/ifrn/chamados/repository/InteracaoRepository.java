package br.edu.ifrn.chamados.repository;

import br.edu.ifrn.chamados.entity.Interacao;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InteracaoRepository extends JpaRepository<Interacao, Long> {

    @EntityGraph(attributePaths = "autor")
    List<Interacao> findByChamadoIdOrderByDataHoraAsc(Long chamadoId);
}
