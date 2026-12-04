package br.edu.ifrn.loja_api.unitarios.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import br.edu.ifrn.loja_api.veiculo.controller.VeiculoController;
import br.edu.ifrn.loja_api.security.SecurityConfig;
import br.edu.ifrn.loja_api.veiculo.service.VeiculoService;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(VeiculoController.class)
@TestPropertySource(properties = "app.auditoria.ativa=false")
@Import(SecurityConfig.class)
class PermissoesVeiculoTest {
    @Autowired MockMvc mvc;
    @MockitoBean VeiculoService service;

    @Test
    @WithMockUser(roles = "CLIENTE")
    void clienteNaoPodeExcluirVeiculo() throws Exception {
        mvc.perform(delete("/api/veiculos/7"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void administradorPodeExcluirVeiculo() throws Exception {
        mvc.perform(delete("/api/veiculos/7"))
                .andExpect(status().isNoContent());
        verify(service).excluir(7L);
    }
}
