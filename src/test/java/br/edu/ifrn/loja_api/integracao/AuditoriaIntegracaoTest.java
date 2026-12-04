package br.edu.ifrn.loja_api.integracao;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import com.jayway.jsonpath.JsonPath;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "app.auditoria.ativa=true", "app.auditoria.intervalo-ms=3600000",
        "spring.sql.init.mode=always", "spring.sql.init.schema-locations=classpath:sql/auditoria-teste.sql"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuditoriaIntegracaoTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @MockitoBean RabbitTemplate rabbit;

    @Test
    void auditaCadastroLoginEAcessoAutenticadoSemSalvarSenhaOuToken() throws Exception {
        mvc.perform(post("/api/auth/cadastro").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Auditoria\",\"email\":\"auditoria@teste.com\",\"senha\":\"senha123\"}"))
                .andExpect(status().isCreated());
        String login = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"auditoria@teste.com\",\"senha\":\"senha123\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(login, "$.accessToken");
        mvc.perform(get("/api/usuarios/me").param("token", "segredo")
                        .header("Authorization", "Bearer " + token)).andExpect(status().isOk());
        assertEquals(3, jdbc.queryForObject("SELECT COUNT(*) FROM auditoria_pendente", Integer.class));
        var registros = jdbc.queryForList("SELECT usuario, recurso, detalhes FROM auditoria_pendente");
        assertTrue(registros.stream().allMatch(r -> !r.get("USUARIO").equals("anonimo")));
        assertTrue(registros.stream().anyMatch(r -> r.get("RECURSO").equals("/api/usuarios/me")));
        assertTrue(registros.stream().anyMatch(r -> r.get("DETALHES").toString().contains("idCriado=")));
        assertFalse(registros.toString().contains("senha123"));
        assertFalse(registros.toString().contains(token));
        assertFalse(registros.toString().contains("segredo"));
    }
}
