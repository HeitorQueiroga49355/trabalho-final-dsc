package br.edu.ifrn.chamados.repository;

import br.edu.ifrn.chamados.entity.Categoria;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoriaRepository extends JpaRepository<Categoria, Long> {

    // @EntityGraph busca o setor no mesmo SELECT (JOIN) e evita o problema N+1 ao mapear setorNome
    @Override
    @EntityGraph(attributePaths = "setor")
    List<Categoria> findAll();

    @Override
    @EntityGraph(attributePaths = "setor")
    Optional<Categoria> findById(Long id);

    boolean existsBySetorId(Long setorId);
}
