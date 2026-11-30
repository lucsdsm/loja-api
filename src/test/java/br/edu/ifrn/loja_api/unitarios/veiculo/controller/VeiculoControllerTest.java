package br.edu.ifrn.loja_api.unitarios.veiculo.controller;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import br.edu.ifrn.loja_api.veiculo.dto.VeiculoRequest;
import br.edu.ifrn.loja_api.veiculo.controller.VeiculoController;
import br.edu.ifrn.loja_api.veiculo.dto.VeiculoResponse;
import br.edu.ifrn.loja_api.veiculo.service.VeiculoService;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class VeiculoControllerTest {

    private final VeiculoService service = mock(VeiculoService.class);
    private final MockMvc mvc =
            MockMvcBuilders.standaloneSetup(new VeiculoController(service)).build();

    @Test
    void rejeitaCadastroSemFotos() throws Exception {
        mvc.perform(multipart("/api/veiculos").file(dados()))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void recebeAsFotosNaOrdemEnviada() throws Exception {
        MockMultipartFile primeira = foto("primeira.png");
        MockMultipartFile segunda = foto("segunda.png");
        VeiculoResponse resposta = new VeiculoResponse(
                42L, "Marca", "Modelo", (short) 2020, (short) 2021,
                "Preto", 1000, "Flex", "Manual", null, "Descrição", null, null, null
        );
        when(service.cadastrar(any(VeiculoRequest.class), eq(List.of(primeira, segunda))))
                .thenReturn(resposta);

        mvc.perform(multipart("/api/veiculos").file(dados()).file(primeira).file(segunda))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/veiculos/42"));
        verify(service).cadastrar(any(VeiculoRequest.class), eq(List.of(primeira, segunda)));
    }

    private MockMultipartFile dados() {
        return new MockMultipartFile("dados", "dados.json", "application/json", """
                {
                  "marca": "Marca", "modelo": "Modelo", "anoFabricacao": 2020,
                  "anoModelo": 2021, "cor": "Preto", "quilometragem": 1000,
                  "combustivel": "Flex", "transmissao": "Manual", "preco": 45000,
                  "descricao": "Descrição", "situacao": "DISPONIVEL"
                }
                """.getBytes(StandardCharsets.UTF_8));
    }

    private MockMultipartFile foto(String nome) {
        return new MockMultipartFile("fotos", nome, "image/png", new byte[] {1});
    }
}
