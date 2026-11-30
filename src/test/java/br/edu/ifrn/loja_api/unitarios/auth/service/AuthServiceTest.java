package br.edu.ifrn.loja_api.unitarios.auth.service;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import br.edu.ifrn.loja_api.auth.dto.LoginRequest;
import br.edu.ifrn.loja_api.auth.service.AuthService;
import br.edu.ifrn.loja_api.auth.service.TokenService;
import br.edu.ifrn.loja_api.usuario.model.Usuario;
import br.edu.ifrn.loja_api.usuario.repository.UsuarioRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AuthServiceTest {
    private final UsuarioRepository usuarios = mock(UsuarioRepository.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final TokenService tokens = mock(TokenService.class);
    private final AuthService service = new AuthService(usuarios, encoder, tokens);

    @Test
    void autenticaCredenciaisValidasComEmailNormalizado() {
        Usuario usuario = Usuario.novoCliente("Maria", "maria@exemplo.com", "hash");
        when(usuarios.findByEmail("maria@exemplo.com")).thenReturn(Optional.of(usuario));
        when(encoder.matches("senha123", "hash")).thenReturn(true);
        when(tokens.gerar(usuario)).thenReturn("jwt-valido");

        assertEquals("jwt-valido", service.login(new LoginRequest(" MARIA@EXEMPLO.COM ", "senha123")));
        verify(tokens).gerar(usuario);
    }

    @Test
    void rejeitaSenhaIncorretaSemEmitirToken() {
        Usuario usuario = Usuario.novoCliente("Maria", "maria@exemplo.com", "hash");
        when(usuarios.findByEmail("maria@exemplo.com")).thenReturn(Optional.of(usuario));

        ResponseStatusException erro = assertThrows(ResponseStatusException.class,
                () -> service.login(new LoginRequest("maria@exemplo.com", "errada")));

        assertEquals(HttpStatus.UNAUTHORIZED, erro.getStatusCode());
        verifyNoInteractions(tokens);
    }
}
