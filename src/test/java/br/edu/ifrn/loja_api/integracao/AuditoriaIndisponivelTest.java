package br.edu.ifrn.loja_api.integracao;

import br.edu.ifrn.loja_api.auditoria.PublicadorAuditoria;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "app.auditoria.ativa=true",
        "app.auditoria.intervalo-ms=3600000",
        "spring.datasource.url=jdbc:h2:mem:auditoria_indisponivel;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.sql.init.mode=always",
        "spring.sql.init.schema-locations=classpath:sql/auditoria-teste.sql",
        "spring.rabbitmq.host=127.0.0.1",
        "spring.rabbitmq.port=1",
        "spring.rabbitmq.password=",
        "spring.rabbitmq.connection-timeout=250ms"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuditoriaIndisponivelTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired PublicadorAuditoria publicador;

    @Test
    void atendeRequisicoesEConservaEventosQuandoRabbitMqEstaIndisponivel() throws Exception {
        mvc.perform(get("/api/veiculos")).andExpect(status().isOk());
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM auditoria_pendente", Integer.class));

        publicador.publicarPendentes();

        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM auditoria_pendente", Integer.class));
        mvc.perform(get("/api/veiculos")).andExpect(status().isOk());
        assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM auditoria_pendente", Integer.class));
    }
}
