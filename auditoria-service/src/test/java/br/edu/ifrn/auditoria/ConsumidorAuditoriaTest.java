package br.edu.ifrn.auditoria;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.json.JsonMapper;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class ConsumidorAuditoriaTest {
    @Autowired ConsumidorAuditoria consumidor;
    @Autowired JdbcTemplate jdbc;

    @Test
    void persisteEventoEIgnoraReenvioDuplicado() {
        var evento = new EventoAuditoria("3f295cd0-9391-4522-b51c-b7888c60f001", "2026-12-04T10:00:00Z",
                "12", "DELETE", "/api/veiculos/{id}", "id=42", 204);
        byte[] mensagem = JsonMapper.builder().build().writeValueAsBytes(evento);
        consumidor.receber(mensagem);
        consumidor.receber(mensagem);
        assertEquals(1, jdbc.queryForObject("SELECT count(*) FROM logs_auditoria WHERE id = ?", Integer.class, evento.id()));
        assertEquals("id=42", jdbc.queryForObject("SELECT detalhes FROM logs_auditoria WHERE id = ?", String.class, evento.id()));
    }
}
