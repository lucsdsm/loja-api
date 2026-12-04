package br.edu.ifrn.loja_api.testdrive.controller;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.edu.ifrn.loja_api.testdrive.dto.AgendamentoRequest;
import br.edu.ifrn.loja_api.testdrive.dto.AgendamentoResponse;
import br.edu.ifrn.loja_api.testdrive.service.AgendamentoService;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import br.edu.ifrn.loja_api.auditoria.AuditoriaFiltro;

@RestController
@RequestMapping("/api/test-drives")
public class AgendamentoController {
    private final AgendamentoService service;

    public AgendamentoController(AgendamentoService service) { this.service = service; }

    @GetMapping
    public List<AgendamentoResponse> listar(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
            @RequestParam(required = false) Long veiculoId) {
        return service.listar(data, veiculoId);
    }

    @GetMapping("/disponibilidade")
    public List<LocalTime> disponibilidade(@RequestParam Long veiculoId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data) {
        return service.horariosDisponiveis(veiculoId, data);
    }

    @GetMapping("/meus")
    public List<AgendamentoResponse> meus(@AuthenticationPrincipal Jwt jwt) {
        return service.listarDoUsuario(Long.valueOf(jwt.getSubject()));
    }

    @PostMapping
    public AgendamentoResponse agendar(@Valid @RequestBody AgendamentoRequest dados,
                                       @AuthenticationPrincipal Jwt jwt, Authentication auth, HttpServletRequest request) {
        boolean admin = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        AgendamentoResponse resposta = service.agendar(Long.valueOf(jwt.getSubject()), dados, admin);
        request.setAttribute(AuditoriaFiltro.ID_CRIADO, resposta.id());
        return resposta;
    }

    @DeleteMapping("/{id}")
    public void cancelar(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt, Authentication auth) {
        boolean admin = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        service.cancelar(id, Long.valueOf(jwt.getSubject()), admin);
    }

    @PostMapping("/{id}/realizar")
    public AgendamentoResponse realizar(@PathVariable Long id) {
        return service.realizar(id);
    }
}
