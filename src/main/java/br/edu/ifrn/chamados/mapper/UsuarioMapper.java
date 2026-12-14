package br.edu.ifrn.chamados.mapper;

import br.edu.ifrn.chamados.dto.RegistroRequest;
import br.edu.ifrn.chamados.dto.TecnicoRequest;
import br.edu.ifrn.chamados.dto.TecnicoUpdateRequest;
import br.edu.ifrn.chamados.dto.UsuarioResponse;
import br.edu.ifrn.chamados.entity.Usuario;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

import java.util.List;

@Mapper(componentModel = "spring")
public interface UsuarioMapper {

    // UsuarioResponse não tem "senha", então a senha nunca é copiada para a resposta
    @Mapping(target = "setorId", source = "setor.id")
    @Mapping(target = "setorNome", source = "setor.nome")
    UsuarioResponse toResponse(Usuario usuario);

    List<UsuarioResponse> toResponseList(List<Usuario> usuarios);

    // Campos que o cliente NÃO pode definir: id, senha (o service grava o hash BCrypt), tipo, setor, ativo
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "senha", ignore = true)
    @Mapping(target = "tipo", ignore = true)
    @Mapping(target = "setor", ignore = true)
    @Mapping(target = "ativo", ignore = true)
    Usuario toEntity(RegistroRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "senha", ignore = true)
    @Mapping(target = "tipo", ignore = true)
    @Mapping(target = "setor", ignore = true)
    @Mapping(target = "ativo", ignore = true)
    Usuario toEntity(TecnicoRequest request);

    /**
     * Atualização PARCIAL (PATCH) com @MappingTarget: só sobrescreve os campos que vieram
     * preenchidos. Campos null no request são ignorados (NullValuePropertyMappingStrategy.IGNORE).
     */
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "senha", ignore = true)
    @Mapping(target = "tipo", ignore = true)
    @Mapping(target = "setor", ignore = true)
    @Mapping(target = "ativo", ignore = true)
    void atualizar(TecnicoUpdateRequest request, @MappingTarget Usuario usuario);
}
