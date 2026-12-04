package br.edu.ifrn.loja_api.auth.controller;

import java.util.Map;

import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import br.edu.ifrn.loja_api.auditoria.AuditoriaFiltro;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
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
    private final JwtDecoder jwtDecoder;

    public AuthController(AuthService authService, JwtDecoder jwtDecoder) {
        this.authService = authService;
        this.jwtDecoder = jwtDecoder;
    }

    @PostMapping("/auth/cadastro")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse cadastrar(
            @Valid @RequestBody CadastroRequest dados, HttpServletRequest request) {

        UsuarioResponse usuario = authService.cadastrar(dados);
        request.setAttribute(AuditoriaFiltro.USUARIO, usuario.id().toString());
        request.setAttribute(AuditoriaFiltro.ID_CRIADO, usuario.id());
        return usuario;
    }

    @PostMapping("/auth/login")
    public Map<String, String> login(
            @Valid @RequestBody LoginRequest dados, HttpServletRequest request) {

        String token = authService.login(dados);
        request.setAttribute(AuditoriaFiltro.USUARIO, jwtDecoder.decode(token).getSubject());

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
