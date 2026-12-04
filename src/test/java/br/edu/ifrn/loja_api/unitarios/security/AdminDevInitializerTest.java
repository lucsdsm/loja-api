package br.edu.ifrn.loja_api.unitarios.security;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import br.edu.ifrn.loja_api.config.AdminDevInitializer;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AdminDevInitializerTest {
    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);

    @Test
    void criaAdministradorApenasQuandoAindaNaoExisteEArmazenaHash() throws Exception {
        when(jdbc.queryForObject(anyString(), eq(Integer.class), eq("admin@local.test"))).thenReturn(0);
        when(encoder.encode("senha-teste")).thenReturn("hash-protegido");
        var inicializador = new AdminDevInitializer(jdbc, encoder, "admin@local.test", "senha-teste");

        inicializador.run(null);

        verify(jdbc).update(anyString(), eq("Administrador de Desenvolvimento"), eq("admin@local.test"),
                eq("hash-protegido"), eq("ADMIN"), eq(true));
    }

    @Test
    void preservaAdministradorExistenteSemTrocarSuaSenha() throws Exception {
        when(jdbc.queryForObject(anyString(), eq(Integer.class), eq("admin@local.test"))).thenReturn(1);
        var inicializador = new AdminDevInitializer(jdbc, encoder, "admin@local.test", "senha-teste");

        inicializador.run(null);

        verifyNoInteractions(encoder);
        verify(jdbc, never()).update(anyString(), any(), any(), any(), any(), any());
    }
}
