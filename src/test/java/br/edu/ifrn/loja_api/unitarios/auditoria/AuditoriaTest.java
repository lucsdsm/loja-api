package br.edu.ifrn.loja_api.unitarios.auditoria;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.servlet.HandlerMapping;
import br.edu.ifrn.loja_api.auditoria.AuditoriaFiltro;
import br.edu.ifrn.loja_api.auditoria.PublicadorAuditoria;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AuditoriaTest {
    private JdbcTemplate banco(String nome) {
        var ds = new DriverManagerDataSource("jdbc:h2:mem:" + nome + ";DB_CLOSE_DELAY=-1", "sa", "");
        var jdbc = new JdbcTemplate(ds);
        jdbc.execute("CREATE TABLE auditoria_pendente (id VARCHAR(36) PRIMARY KEY, ocorrido_em VARCHAR(40), usuario VARCHAR(80), metodo VARCHAR(10), recurso VARCHAR(255), detalhes VARCHAR(1000), status_http INT)");
        return jdbc;
    }

    @Test
    void registraRotaEIdentificadorSemDadosSensiveis() throws Exception {
        var jdbc = banco("auditoriaFiltro");
        var filtro = new AuditoriaFiltro(jdbc);
        var req = new MockHttpServletRequest("PUT", "/api/veiculos/42");
        req.setQueryString("senha=segredo");
        req.setContent("{\"senha\":\"segredo\"}".getBytes());
        var resp = new MockHttpServletResponse();
        filtro.doFilter(req, resp, (request, response) -> {
            request.setAttribute(AuditoriaFiltro.USUARIO, "9");
            request.setAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE, "/api/veiculos/{id}");
            request.setAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE, Map.of("id", "42"));
            ((MockHttpServletResponse) response).setStatus(204);
        });
        var evento = jdbc.queryForMap("SELECT * FROM auditoria_pendente");
        assertEquals("9", evento.get("USUARIO"));
        assertEquals("/api/veiculos/{id}", evento.get("RECURSO"));
        assertEquals("id=42", evento.get("DETALHES"));
        assertEquals(204, evento.get("STATUS_HTTP"));
        assertFalse(evento.toString().contains("segredo"));
    }

    @Test
    void mantemEventoAteConfirmacaoEExcluiDepoisDoAck() {
        var jdbc = banco("auditoriaPublicador");
        jdbc.update("INSERT INTO auditoria_pendente VALUES (?, ?, ?, ?, ?, ?, ?)", "evento-1", "2026-12-04T10:00:00Z", "9", "POST", "/api/veiculos", "", 201);
        RabbitTemplate rabbit = mock(RabbitTemplate.class);
        doThrow(new IllegalStateException("indisponível")).when(rabbit).send(anyString(), anyString(), any(Message.class), any(CorrelationData.class));
        var publicador = new PublicadorAuditoria(jdbc, rabbit);
        publicador.publicarPendentes();
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM auditoria_pendente", Integer.class));
        doAnswer(invocacao -> {
            CorrelationData correlacao = invocacao.getArgument(3);
            correlacao.getFuture().complete(new CorrelationData.Confirm(true, null));
            return null;
        }).when(rabbit).send(anyString(), anyString(), any(Message.class), any(CorrelationData.class));
        publicador.publicarPendentes();
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM auditoria_pendente", Integer.class));
    }
}
