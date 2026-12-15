package br.edu.ifrn.chamados.controller;

import br.edu.ifrn.chamados.dto.ChamadoRequest;
import br.edu.ifrn.chamados.dto.ChamadoResponse;
import br.edu.ifrn.chamados.dto.EncerrarChamadoRequest;
import br.edu.ifrn.chamados.dto.InteracaoRequest;
import br.edu.ifrn.chamados.dto.InteracaoResponse;
import br.edu.ifrn.chamados.entity.Usuario;
import br.edu.ifrn.chamados.service.ChamadoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * @AuthenticationPrincipal injeta o Usuario que o JwtAuthenticationFilter colocou no SecurityContext.
 * Assim o service sempre trabalha com o usuário do TOKEN, nunca com um id vindo do cliente.
 */
@RestController
@RequestMapping("/chamados")
public class ChamadoController {

    private final ChamadoService chamadoService;

    public ChamadoController(ChamadoService chamadoService) {
        this.chamadoService = chamadoService;
    }

    /** SOLICITANTE (regra por URL no SecurityConfig + @PreAuthorize). */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('SOLICITANTE')")
    public ChamadoResponse abrir(@RequestBody @Valid ChamadoRequest request,
                                 @AuthenticationPrincipal Usuario usuario) {
        return chamadoService.abrir(request, usuario);
    }

    /** ADMIN: todos | SOLICITANTE: os próprios | TECNICO: os do seu setor. */
    @GetMapping
    public List<ChamadoResponse> listar(@AuthenticationPrincipal Usuario usuario) {
        return chamadoService.listar(usuario);
    }

    /** Verifica o dono do recurso no service (403 se for chamado de outro solicitante / outro setor). */
    @GetMapping("/{id}")
    public ChamadoResponse buscar(@PathVariable Long id, @AuthenticationPrincipal Usuario usuario) {
        return chamadoService.buscar(id, usuario);
    }

    @PatchMapping("/{id}/assumir")
    @PreAuthorize("hasRole('TECNICO')")
    public ChamadoResponse assumir(@PathVariable Long id, @AuthenticationPrincipal Usuario usuario) {
        return chamadoService.assumir(id, usuario);
    }

    @PatchMapping("/{id}/encerrar")
    @PreAuthorize("hasRole('TECNICO')")
    public ChamadoResponse encerrar(@PathVariable Long id, @RequestBody @Valid EncerrarChamadoRequest request,
                                    @AuthenticationPrincipal Usuario usuario) {
        return chamadoService.encerrar(id, request, usuario);
    }

    @PostMapping("/{id}/interacoes")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SOLICITANTE', 'TECNICO')")
    public InteracaoResponse adicionarInteracao(@PathVariable Long id, @RequestBody @Valid InteracaoRequest request,
                                                @AuthenticationPrincipal Usuario usuario) {
        return chamadoService.adicionarInteracao(id, request, usuario);
    }

    /** Histórico do chamado: mesma regra de acesso da consulta do chamado. */
    @GetMapping("/{id}/interacoes")
    public List<InteracaoResponse> listarInteracoes(@PathVariable Long id, @AuthenticationPrincipal Usuario usuario) {
        return chamadoService.listarInteracoes(id, usuario);
    }
}
