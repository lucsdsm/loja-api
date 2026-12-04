package br.edu.ifrn.loja_api.auditoria;

import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import tools.jackson.databind.json.JsonMapper;

@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "app.auditoria.ativa", havingValue = "true", matchIfMissing = true)
public class PublicadorAuditoria {
    public static final String FILA = "loja.auditoria.v1";
    private static final Logger log = LoggerFactory.getLogger(PublicadorAuditoria.class);
    private final JdbcTemplate jdbc;
    private final RabbitTemplate rabbit;
    private final JsonMapper json = JsonMapper.builder().build();

    public PublicadorAuditoria(JdbcTemplate jdbc, RabbitTemplate rabbit) {
        this.jdbc = jdbc;
        this.rabbit = rabbit;
    }

    @Bean
    Queue filaAuditoria() { return new Queue(FILA, true); }

    @Scheduled(fixedDelayString = "${app.auditoria.intervalo-ms:5000}")
    public void publicarPendentes() {
        var eventos = jdbc.query("SELECT id, ocorrido_em, usuario, metodo, recurso, detalhes, status_http FROM auditoria_pendente ORDER BY ocorrido_em, id LIMIT 100",
                (rs, n) -> new EventoAuditoria(rs.getString("id"), rs.getString("ocorrido_em"), rs.getString("usuario"),
                        rs.getString("metodo"), rs.getString("recurso"), rs.getString("detalhes"), rs.getInt("status_http")));
        for (var evento : eventos) {
            try {
                var propriedades = new MessageProperties();
                propriedades.setContentType(MessageProperties.CONTENT_TYPE_JSON);
                propriedades.setContentEncoding("UTF-8");
                propriedades.setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                propriedades.setMessageId(evento.id());
                var confirmacao = new CorrelationData(evento.id());
                rabbit.send("", FILA, new Message(json.writeValueAsBytes(evento), propriedades), confirmacao);
                var resultado = confirmacao.getFuture().get(5, TimeUnit.SECONDS);
                if (!resultado.ack() || confirmacao.getReturned() != null) throw new IllegalStateException("Mensagem não confirmada ou não roteada");
                jdbc.update("DELETE FROM auditoria_pendente WHERE id = ?", evento.id());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (Exception e) {
                log.warn("Não foi possível enviar eventos de auditoria; serão reenviados.");
                return;
            }
        }
    }
}
