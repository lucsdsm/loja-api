package br.edu.ifrn.auditoria;

import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.json.JsonMapper;

@Configuration
public class ConsumidorAuditoria {
    private final JdbcTemplate jdbc;
    private final JsonMapper json = JsonMapper.builder().build();

    public ConsumidorAuditoria(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Bean
    Queue filaAuditoria() { return new Queue("loja.auditoria.v1", true); }

    @RabbitListener(queues = "loja.auditoria.v1")
    public void receber(byte[] mensagem) {
        EventoAuditoria evento = json.readValue(mensagem, EventoAuditoria.class);
        try {
            jdbc.update("INSERT INTO logs_auditoria (id, ocorrido_em, usuario, metodo, recurso, detalhes, status_http) VALUES (?, ?, ?, ?, ?, ?, ?)",
                    evento.id(), evento.ocorridoEm(), evento.usuario(), evento.metodo(), evento.recurso(), evento.detalhes(), evento.statusHttp());
        } catch (DuplicateKeyException duplicado) {
            // Uma confirmação perdida pode provocar reenvio; o evento já foi persistido.
        }
    }
}
