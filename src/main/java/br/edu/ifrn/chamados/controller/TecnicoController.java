package br.edu.ifrn.chamados.controller;

import br.edu.ifrn.chamados.dto.TecnicoRequest;
import br.edu.ifrn.chamados.dto.TecnicoUpdateRequest;
import br.edu.ifrn.chamados.dto.UsuarioResponse;
import br.edu.ifrn.chamados.service.TecnicoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Todas as rotas: somente ADMIN (regra por URL "/tecnicos/**" no SecurityConfig). */
@RestController
@RequestMapping("/tecnicos")
public class TecnicoController {

    private final TecnicoService tecnicoService;

    public TecnicoController(TecnicoService tecnicoService) {
        this.tecnicoService = tecnicoService;
    }

    @GetMapping
    public List<UsuarioResponse> listar() {
        return tecnicoService.listar();
    }

    @GetMapping("/{id}")
    public UsuarioResponse buscar(@PathVariable Long id) {
        return tecnicoService.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse cadastrar(@RequestBody @Valid TecnicoRequest request) {
        return tecnicoService.cadastrar(request);
    }

    @PatchMapping("/{id}")
    public UsuarioResponse editar(@PathVariable Long id, @RequestBody @Valid TecnicoUpdateRequest request) {
        return tecnicoService.editar(id, request);
    }

    @PatchMapping("/{id}/desativar")
    public UsuarioResponse desativar(@PathVariable Long id) {
        return tecnicoService.desativar(id);
    }
}
