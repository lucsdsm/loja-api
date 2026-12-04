package br.edu.ifrn.loja_api.unitarios.auth.service;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import br.edu.ifrn.loja_api.auth.dto.LoginRequest;
import br.edu.ifrn.loja_api.auth.dto.CadastroRequest;
import br.edu.ifrn.loja_api.auth.dto.AtualizacaoUsuarioRequest;
import br.edu.ifrn.loja_api.auth.service.AuthService;
import br.edu.ifrn.loja_api.auth.service.TokenService;
import br.edu.ifrn.loja_api.usuario.model.Usuario;
import br.edu.ifrn.loja_api.usuario.model.Perfil;
import br.edu.ifrn.loja_api.usuario.repository.UsuarioRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.never;
import static org.mockito.ArgumentMatchers.any;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

    @Test
    void cadastroRejeitaEmailDuplicadoSemSalvarOuCodificarSenha() {
        when(usuarios.existsByEmail("maria@exemplo.com")).thenReturn(true);
        var erro = assertThrows(ResponseStatusException.class,
                () -> service.cadastrar(new CadastroRequest("Maria", " MARIA@EXEMPLO.COM ", "senha123")));
        assertEquals(HttpStatus.CONFLICT, erro.getStatusCode());
        verify(usuarios, never()).saveAndFlush(any());
        verifyNoInteractions(encoder);
    }

    @Test
    void rejeitaSenhaAcimaDoLimiteDeBytesMesmoComPoucosCaracteres() {
        var erro = assertThrows(ResponseStatusException.class,
                () -> service.cadastrar(new CadastroRequest("Maria", "maria@exemplo.com", "á".repeat(37))));
        assertEquals(HttpStatus.BAD_REQUEST, erro.getStatusCode());
        verifyNoInteractions(usuarios, encoder);
    }

    @Test
    void loginRecusaUsuarioInativoOuInexistente() {
        Usuario inativo = Usuario.novoCliente("Maria", "maria@exemplo.com", "hash");
        inativo.atualizar("Maria", "maria@exemplo.com", Perfil.CLIENTE, false, null);
        when(usuarios.findByEmail("maria@exemplo.com")).thenReturn(Optional.of(inativo));
        assertEquals(HttpStatus.UNAUTHORIZED, assertThrows(ResponseStatusException.class,
                () -> service.login(new LoginRequest("maria@exemplo.com", "senha123"))).getStatusCode());
        assertEquals(HttpStatus.UNAUTHORIZED, assertThrows(ResponseStatusException.class,
                () -> service.login(new LoginRequest("ausente@exemplo.com", "senha123"))).getStatusCode());
        verifyNoInteractions(encoder, tokens);
    }

    @Test
    void administradorAtualizaOutroUsuarioComSenhaProtegida() {
        Usuario usuario = Usuario.novoCliente("Maria", "maria@exemplo.com", "hash-antigo");
        when(usuarios.findById(3L)).thenReturn(Optional.of(usuario));
        when(encoder.encode("novaSenha123")).thenReturn("hash-novo");
        when(usuarios.saveAndFlush(usuario)).thenReturn(usuario);
        var dados = new AtualizacaoUsuarioRequest(" Maria Nova ", " NOVO@EXEMPLO.COM ", "novaSenha123", Perfil.ADMIN, true);

        var resposta = service.atualizarUsuario(3L, 1L, dados);

        assertEquals("Maria Nova", resposta.nome());
        assertEquals("novo@exemplo.com", resposta.email());
        assertEquals(Perfil.ADMIN, resposta.perfil());
        assertEquals("hash-novo", usuario.getSenhaHash());
    }

    @Test
    void atualizacaoSemSenhaMantemHashExistente() {
        Usuario usuario = Usuario.novoCliente("Maria", "maria@exemplo.com", "hash-original");
        when(usuarios.findById(3L)).thenReturn(Optional.of(usuario));
        when(usuarios.saveAndFlush(usuario)).thenReturn(usuario);
        service.atualizarUsuario(3L, 1L,
                new AtualizacaoUsuarioRequest("Maria", "maria@exemplo.com", null, Perfil.CLIENTE, true));
        assertEquals("hash-original", usuario.getSenhaHash());
        verifyNoInteractions(encoder);
    }

    @Test
    void administradorNaoPodeRemoverProprioPerfilDesativarOuExcluirConta() {
        Usuario admin = Usuario.novoAdministrador("Admin", "admin@exemplo.com", "hash");
        when(usuarios.findById(1L)).thenReturn(Optional.of(admin));
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class,
                () -> service.atualizarUsuario(1L, 1L,
                        new AtualizacaoUsuarioRequest("Admin", "admin@exemplo.com", null, Perfil.CLIENTE, true))).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class,
                () -> service.atualizarUsuario(1L, 1L,
                        new AtualizacaoUsuarioRequest("Admin", "admin@exemplo.com", null, Perfil.ADMIN, false))).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class,
                () -> service.excluirUsuario(1L, 1L)).getStatusCode());
        verify(usuarios, never()).delete(any());
        verify(usuarios, never()).saveAndFlush(any());
    }

    @Test
    void atualizacaoRejeitaEmailEmUsoEUsuarioInexistente() {
        Usuario usuario = Usuario.novoCliente("Maria", "maria@exemplo.com", "hash");
        when(usuarios.findById(3L)).thenReturn(Optional.of(usuario));
        when(usuarios.existsByEmailAndIdNot("usado@exemplo.com", 3L)).thenReturn(true);
        var dados = new AtualizacaoUsuarioRequest("Maria", " USADO@EXEMPLO.COM ", null, Perfil.CLIENTE, true);
        assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                () -> service.atualizarUsuario(3L, 1L, dados)).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ResponseStatusException.class,
                () -> service.atualizarUsuario(99L, 1L, dados)).getStatusCode());
        verify(usuarios, never()).saveAndFlush(any());
    }

    @Test
    void excluiOutroUsuarioERecusaConsultaDeContaInativa() {
        Usuario usuario = Usuario.novoCliente("Maria", "maria@exemplo.com", "hash");
        when(usuarios.findById(3L)).thenReturn(Optional.of(usuario));
        assertTrue(service.consultarUsuario(3L).ativo());
        service.excluirUsuario(3L, 1L);
        verify(usuarios).delete(usuario);
        usuario.atualizar("Maria", "maria@exemplo.com", Perfil.CLIENTE, false, null);
        assertEquals(HttpStatus.UNAUTHORIZED, assertThrows(ResponseStatusException.class,
                () -> service.consultarUsuario(3L)).getStatusCode());
    }
}
