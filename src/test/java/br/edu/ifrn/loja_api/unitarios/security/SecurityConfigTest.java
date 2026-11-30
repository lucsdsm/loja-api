package br.edu.ifrn.loja_api.unitarios.security;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import br.edu.ifrn.loja_api.security.SecurityConfig;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SecurityConfigTest {
    @Test
    void convertePerfilAdminEmAutoridadeAdministrativa() {
        var autenticacao = new SecurityConfig().jwtAuthenticationConverter().convert(jwt("ADMIN"));
        assertTrue(autenticacao.getAuthorities().stream()
                .anyMatch(autoridade -> autoridade.getAuthority().equals("ROLE_ADMIN")));
    }

    @Test
    void clienteNaoRecebeAutoridadeAdministrativa() {
        var autenticacao = new SecurityConfig().jwtAuthenticationConverter().convert(jwt("CLIENTE"));
        assertFalse(autenticacao.getAuthorities().stream()
                .anyMatch(autoridade -> autoridade.getAuthority().equals("ROLE_ADMIN")));
    }

    private Jwt jwt(String perfil) {
        return new Jwt("token", Instant.now(), Instant.now().plusSeconds(3600),
                Map.of("alg", "HS256"), Map.of("sub", "1", "perfil", List.of(perfil)));
    }
}
