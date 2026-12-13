package br.edu.ifrn.chamados.controller;

import br.edu.ifrn.chamados.dto.SetorRequest;
import br.edu.ifrn.chamados.dto.SetorResponse;
import br.edu.ifrn.chamados.service.SetorService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** GET: qualquer autenticado. POST/PUT/DELETE: ADMIN (regras por URL no SecurityConfig). */
@RestController
@RequestMapping("/setores")
public class SetorController {

    private final SetorService setorService;

    public SetorController(SetorService setorService) {
        this.setorService = setorService;
    }

    @GetMapping
    public List<SetorResponse> listar() {
        return setorService.listar();
    }

    @GetMapping("/{id}")
    public SetorResponse buscar(@PathVariable Long id) {
        return setorService.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SetorResponse criar(@RequestBody @Valid SetorRequest request) {
        return setorService.criar(request);
    }

    @PutMapping("/{id}")
    public SetorResponse atualizar(@PathVariable Long id, @RequestBody @Valid SetorRequest request) {
        return setorService.atualizar(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable Long id) {
        setorService.excluir(id);
    }
}
