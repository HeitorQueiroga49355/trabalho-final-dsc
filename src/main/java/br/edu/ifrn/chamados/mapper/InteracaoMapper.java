package br.edu.ifrn.chamados.mapper;

import br.edu.ifrn.chamados.dto.InteracaoRequest;
import br.edu.ifrn.chamados.dto.InteracaoResponse;
import br.edu.ifrn.chamados.entity.Interacao;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface InteracaoMapper {

    @Mapping(target = "chamadoId", source = "chamado.id")
    @Mapping(target = "autorNome", source = "autor.nome")
    @Mapping(target = "autorTipo", source = "autor.tipo")
    InteracaoResponse toResponse(Interacao interacao);

    List<InteracaoResponse> toResponseList(List<Interacao> interacoes);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "dataHora", ignore = true)
    @Mapping(target = "chamado", ignore = true)
    @Mapping(target = "autor", ignore = true)
    Interacao toEntity(InteracaoRequest request);
}
