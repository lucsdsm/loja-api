package br.edu.ifrn.loja_api.auth.controller;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import br.edu.ifrn.loja_api.auditoria.AuditoriaFiltro;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.edu.ifrn.loja_api.auth.dto.AtualizacaoUsuarioRequest;
import br.edu.ifrn.loja_api.auth.dto.CadastroRequest;
import br.edu.ifrn.loja_api.auth.dto.UsuarioResponse;
import br.edu.ifrn.loja_api.auth.service.AuthService;

@RestController
@RequestMapping("/api/admin/usuarios")
public class AdminUsuarioController {

    private final AuthService authService;

    public AdminUsuarioController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping
    public List<UsuarioResponse> listar() {
        return authService.listarUsuarios();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse cadastrar(@Valid @RequestBody CadastroRequest dados, HttpServletRequest request) {
        UsuarioResponse usuario = authService.cadastrar(dados);
        request.setAttribute(AuditoriaFiltro.ID_CRIADO, usuario.id());
        return usuario;
    }

    @PutMapping("/{id}")
    public UsuarioResponse atualizar(
            @PathVariable Long id,
            @Valid @RequestBody AtualizacaoUsuarioRequest dados,
            @AuthenticationPrincipal Jwt jwt) {
        return authService.atualizarUsuario(id, Long.valueOf(jwt.getSubject()), dados);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt) {
        authService.excluirUsuario(id, Long.valueOf(jwt.getSubject()));
    }
}
