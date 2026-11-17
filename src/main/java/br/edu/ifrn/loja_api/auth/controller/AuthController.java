package br.edu.ifrn.loja_api.auth.controller;

import java.util.Map;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.edu.ifrn.loja_api.auth.dto.CadastroRequest;
import br.edu.ifrn.loja_api.auth.dto.LoginRequest;
import br.edu.ifrn.loja_api.auth.dto.UsuarioResponse;
import br.edu.ifrn.loja_api.auth.service.AuthService;

@RestController
@RequestMapping("/api")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/auth/cadastro")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse cadastrar(
            @Valid @RequestBody CadastroRequest dados) {

        return authService.cadastrar(dados);
    }

    @PostMapping("/auth/login")
    public Map<String, String> login(
            @Valid @RequestBody LoginRequest dados) {

        String token = authService.login(dados);

        return Map.of(
                "accessToken", token,
                "tokenType", "Bearer"
        );
    }

    @GetMapping("/usuarios/me")
    public UsuarioResponse consultarMeuUsuario(
            @AuthenticationPrincipal Jwt jwt) {

        Long id = Long.valueOf(jwt.getSubject());

        return authService.consultarUsuario(id);
    }
}