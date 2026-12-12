package br.edu.ifrn.chamados.repository;

import br.edu.ifrn.chamados.entity.TipoUsuario;
import br.edu.ifrn.chamados.entity.Usuario;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmail(String email);

    boolean existsByEmail(String email);

    @EntityGraph(attributePaths = "setor")
    List<Usuario> findByTipoOrderByNome(TipoUsuario tipo);

    @EntityGraph(attributePaths = "setor")
    Optional<Usuario> findByIdAndTipo(Long id, TipoUsuario tipo);

    boolean existsBySetorIdAndTipo(Long setorId, TipoUsuario tipo);
}
