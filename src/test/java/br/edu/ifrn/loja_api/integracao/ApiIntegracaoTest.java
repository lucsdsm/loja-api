package br.edu.ifrn.loja_api.integracao;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Base64;
import java.util.Arrays;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

import br.edu.ifrn.loja_api.usuario.model.Usuario;
import br.edu.ifrn.loja_api.usuario.repository.UsuarioRepository;
import br.edu.ifrn.loja_api.veiculo.dto.VeiculoRequest;
import br.edu.ifrn.loja_api.veiculo.model.SituacaoVeiculo;
import br.edu.ifrn.loja_api.veiculo.model.Veiculo;
import br.edu.ifrn.loja_api.veiculo.repository.VeiculoRepository;
import br.edu.ifrn.loja_api.testdrive.model.AgendamentoTestDrive;
import br.edu.ifrn.loja_api.testdrive.repository.AgendamentoRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ApiIntegracaoTest {
    @TempDir
    static Path pastaUploads;

    @DynamicPropertySource
    static void configurarUploads(DynamicPropertyRegistry registry) {
        registry.add("app.upload.dir", () -> pastaUploads.toString());
    }

    @Autowired MockMvc mvc;
    @Autowired UsuarioRepository usuarios;
    @Autowired VeiculoRepository veiculos;
    @Autowired AgendamentoRepository agendamentos;
    @Autowired PasswordEncoder encoder;

    private Usuario cliente;

    @BeforeEach
    void prepararUsuarios() {
        usuarios.saveAndFlush(Usuario.novoAdministrador("Admin", "admin@teste.com", encoder.encode("senha123")));
        cliente = usuarios.saveAndFlush(Usuario.novoCliente("Cliente", "cliente@teste.com", encoder.encode("senha123")));
    }

    @Test
    void cadastraVeiculoComFotografiaEConsultaDadosPersistidos() throws Exception {
        String token = login("admin@teste.com");
        var imagem = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
        var bytes = new ByteArrayOutputStream();
        ImageIO.write(imagem, "png", bytes);
        var foto = new MockMultipartFile("fotos", "foto.png", "image/png", bytes.toByteArray());
        var dados = new MockMultipartFile("dados", "dados.json", "application/json", """
                {"marca":"Toyota","modelo":"Corolla","anoFabricacao":2023,"anoModelo":2024,
                 "cor":"Preto","quilometragem":1000,"combustivel":"Flex","transmissao":"Automatica",
                 "preco":85000.00,"descricao":"Sedan","situacao":"DISPONIVEL"}
                """.getBytes(StandardCharsets.UTF_8));

        String resposta = mvc.perform(multipart("/api/veiculos").file(dados).file(foto)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.marca").value("Toyota"))
                .andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(resposta, "$.id");
        mvc.perform(get("/api/veiculos/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.modelo").value("Corolla"));
        mvc.perform(get("/api/veiculos/{id}/fotos", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].principal").value(true));
        assertEquals("Toyota", veiculos.findById((long) id).orElseThrow().getMarca());
    }

    @Test
    void exclusaoLogicaPreservaFotosEAgendamentosEPermiteReativacao() throws Exception {
        String admin = login("admin@teste.com");
        var imagem = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
        var bytes = new ByteArrayOutputStream();
        ImageIO.write(imagem, "png", bytes);
        String json = """
                {"marca":"Toyota","modelo":"Corolla","anoFabricacao":2023,"anoModelo":2024,
                 "cor":"Preto","quilometragem":1000,"combustivel":"Flex","transmissao":"Automatica",
                 "preco":85000.00,"descricao":"Sedan","situacao":"DISPONIVEL"}
                """;
        var foto = new MockMultipartFile("fotos", "foto.png", "image/png", bytes.toByteArray());
        var dados = new MockMultipartFile("dados", "dados.json", "application/json", json.getBytes(StandardCharsets.UTF_8));
        String resposta = mvc.perform(multipart("/api/veiculos").file(dados).file(foto)
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(resposta, "$.id");
        String fotos = mvc.perform(get("/api/veiculos/{id}/fotos", id)).andReturn().getResponse().getContentAsString();
        int fotoId = JsonPath.read(fotos, "$[0].id");
        LocalDateTime inicio = dataFutura().atTime(10, 0);
        String reserva = corpoAgendamento((long) id, inicio);
        mvc.perform(post("/api/test-drives").header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON).content(reserva)).andExpect(status().isOk());

        mvc.perform(delete("/api/veiculos/{id}", id).header("Authorization", "Bearer " + admin))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/veiculos")).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get("/api/admin/veiculos").header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].situacao").value("INATIVO"));
        mvc.perform(get("/api/veiculos/{id}/fotos/{fotoId}", id, fotoId))
                .andExpect(status().isOk()).andExpect(content().bytes(bytes.toByteArray()));
        mvc.perform(get("/api/test-drives").param("data", inicio.toLocalDate().toString())
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].situacao").value("CONFIRMADO"));
        mvc.perform(post("/api/test-drives").header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON).content(corpoAgendamento((long) id, inicio.plusHours(1))))
                .andExpect(status().isConflict());

        mvc.perform(put("/api/veiculos/{id}", id).header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isOk()).andExpect(jsonPath("$.situacao").value("DISPONIVEL"));
        mvc.perform(get("/api/veiculos")).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void armazenaERecuperaWebpERejeitaConteudoInvalido() throws Exception {
        String token = login("admin@teste.com");
        Veiculo veiculo = criarVeiculo();
        String[] imagens = {
                "UklGRjwAAABXRUJQVlA4IDAAAADQAQCdASoDAAIAAUAmJaACdLoB+AADsAD+8ut//NgVzXPv9//S4P0uD9Lg/9KQAAA=",
                "UklGRhwAAABXRUJQVlA4TA8AAAAvAkAAAAcQ/Y/+ByKi/wEA"
        };
        for (String imagem : imagens) {
            byte[] bytes = Base64.getDecoder().decode(imagem);
            var foto = new MockMultipartFile("arquivo", "foto.webp", "image/webp", bytes);
            String resposta = mvc.perform(multipart("/api/veiculos/{id}/fotos", veiculo.getId()).file(foto)
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
            int fotoId = JsonPath.read(resposta, "$.id");
            mvc.perform(get("/api/veiculos/{id}/fotos/{fotoId}", veiculo.getId(), fotoId))
                    .andExpect(status().isOk()).andExpect(content().contentType("image/webp"))
                    .andExpect(content().bytes(bytes));
        }
        byte[] truncado = Arrays.copyOf(Base64.getDecoder().decode(imagens[0]), 20);
        var invalida = new MockMultipartFile("arquivo", "foto.webp", "image/webp", truncado);
        mvc.perform(multipart("/api/veiculos/{id}/fotos", veiculo.getId()).file(invalida)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
        var grande = new MockMultipartFile("arquivo", "foto.webp", "image/webp", new byte[5 * 1024 * 1024 + 1]);
        mvc.perform(multipart("/api/veiculos/{id}/fotos", veiculo.getId()).file(grande)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isPayloadTooLarge());
    }

    @Test
    void loginGeraJwtAceitoEmEndpointProtegido() throws Exception {
        String token = login("admin@teste.com");
        mvc.perform(get("/api/usuarios/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.email").value("admin@teste.com"));
    }

    @Test
    void cadastroPublicoCriaClienteComSenhaProtegidaEPermiteLogin() throws Exception {
        String cadastro = """
                {"nome":"Nova Cliente","email":"NOVA@TESTE.COM","senha":"senha123"}
                """;
        mvc.perform(post("/api/auth/cadastro").contentType(MediaType.APPLICATION_JSON).content(cadastro))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.perfil").value("CLIENTE"))
                .andExpect(jsonPath("$.senha").doesNotExist())
                .andExpect(jsonPath("$.senhaHash").doesNotExist());
        Usuario criado = usuarios.findByEmail("nova@teste.com").orElseThrow();
        assertTrue(encoder.matches("senha123", criado.getSenhaHash()));
        assertFalse("senha123".equals(criado.getSenhaHash()));
        String token = login("nova@teste.com");
        mvc.perform(get("/api/admin/veiculos").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/auth/cadastro").contentType(MediaType.APPLICATION_JSON).content(cadastro))
                .andExpect(status().isConflict());
    }

    @Test
    void administradorGerenciaClienteEClienteNaoAcessaGestao() throws Exception {
        String admin = login("admin@teste.com");
        String clienteToken = login("cliente@teste.com");
        mvc.perform(get("/api/admin/usuarios").header("Authorization", "Bearer " + clienteToken))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/usuarios").header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
        String atualizacao = """
                {"nome":"Cliente Atualizado","email":"NOVO@TESTE.COM","senha":"novasenha123",
                 "perfil":"CLIENTE","ativo":true}
                """;
        mvc.perform(put("/api/admin/usuarios/{id}", cliente.getId()).header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON).content(atualizacao))
                .andExpect(status().isOk()).andExpect(jsonPath("$.email").value("novo@teste.com"));
        assertTrue(encoder.matches("novasenha123", usuarios.findById(cliente.getId()).orElseThrow().getSenhaHash()));
        mvc.perform(delete("/api/admin/usuarios/{id}", cliente.getId()).header("Authorization", "Bearer " + admin))
                .andExpect(status().isNoContent());
        assertFalse(usuarios.existsById(cliente.getId()));
    }

    @Test
    void administradorNaoPodeDesativarNemExcluirPropriaConta() throws Exception {
        String token = login("admin@teste.com");
        Long id = usuarios.findByEmail("admin@teste.com").orElseThrow().getId();
        String dados = """
                {"nome":"Admin","email":"admin@teste.com","senha":null,"perfil":"ADMIN","ativo":false}
                """;
        mvc.perform(put("/api/admin/usuarios/{id}", id).header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(dados)).andExpect(status().isBadRequest());
        mvc.perform(delete("/api/admin/usuarios/{id}", id).header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
        assertTrue(usuarios.findById(id).orElseThrow().isAtivo());
    }

    @Test
    void rejeitaAcessoProtegidoSemAutenticacao() throws Exception {
        mvc.perform(get("/api/usuarios/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void filtraCatalogoPublicoEPreservaListagemAdministrativa() throws Exception {
        criarVeiculo();
        Veiculo vendido = new Veiculo();
        vendido.atualizar(new VeiculoRequest("Toyota", "Yaris", (short) 2022, (short) 2023,
                "Preto", 1000, "Flex", "Automatica", new java.math.BigDecimal("70000"),
                "Sedan", SituacaoVeiculo.VENDIDO));
        veiculos.saveAndFlush(vendido);

        mvc.perform(get("/api/veiculos").param("busca", "cOrOlLa")
                        .param("precoMin", "85000").param("precoMax", "85000")
                        .param("anoMin", "2024").param("anoMax", "2024"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].modelo").value("Corolla"));
        mvc.perform(get("/api/veiculos").param("busca", "TOYOTA"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/api/veiculos").param("precoMax", "84000"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get("/api/veiculos").param("anoMax", "2023"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get("/api/veiculos").param("precoMin", "100").param("precoMax", "10"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/admin/veiculos")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/veiculos").header("Authorization", "Bearer " + login("cliente@teste.com")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/veiculos").header("Authorization", "Bearer " + login("admin@teste.com")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void rejeitaSegundoAgendamentoNoMesmoHorario() throws Exception {
        String token = login("admin@teste.com");
        Veiculo veiculo = criarVeiculo();
        LocalDateTime inicio = dataFutura().atTime(10, 0);
        String corpo = corpoAgendamento(veiculo.getId(), inicio);

        mvc.perform(post("/api/test-drives").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isOk()).andExpect(jsonPath("$.usuarioId").value(cliente.getId()));
        mvc.perform(post("/api/test-drives").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isConflict());
        assertFalse(horarios(token, veiculo.getId(), inicio.toLocalDate()).contains("10:00:00"));
    }

    @Test
    void cancelarAgendamentoLiberaHorario() throws Exception {
        String token = login("admin@teste.com");
        Veiculo veiculo = criarVeiculo();
        LocalDateTime inicio = dataFutura().atTime(10, 0);
        String resposta = mvc.perform(post("/api/test-drives").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(corpoAgendamento(veiculo.getId(), inicio)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(resposta, "$.id");
        assertFalse(horarios(token, veiculo.getId(), inicio.toLocalDate()).contains("10:00:00"));

        mvc.perform(post("/api/test-drives/{id}/realizar", id).header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());

        mvc.perform(delete("/api/test-drives/{id}", id).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        assertTrue(horarios(token, veiculo.getId(), inicio.toLocalDate()).contains("10:00:00"));
        mvc.perform(delete("/api/test-drives/{id}", id).header("Authorization", "Bearer " + token))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/test-drives/{id}/realizar", id).header("Authorization", "Bearer " + token))
                .andExpect(status().isConflict());
        mvc.perform(get("/api/test-drives").param("data", inicio.toLocalDate().toString())
                        .param("veiculoId", veiculo.getId().toString()).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].situacao").value("CANCELADO"));
        mvc.perform(post("/api/test-drives").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(corpoAgendamento(veiculo.getId(), inicio)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.situacao").value("CONFIRMADO"));
    }

    @Test
    void apenasAdminPodeMarcarTestDrivePassadoComoRealizadoEFiltrarVeiculo() throws Exception {
        Veiculo veiculo = criarVeiculo();
        Veiculo outro = criarVeiculo();
        LocalDateTime inicio = LocalDate.now().minusDays(2).atTime(10, 0);
        var registro = agendamentos.saveAndFlush(new AgendamentoTestDrive(cliente, veiculo, inicio, inicio.plusMinutes(30)));
        agendamentos.saveAndFlush(new AgendamentoTestDrive(cliente, outro, inicio, inicio.plusMinutes(30)));
        String admin = login("admin@teste.com");
        String clienteToken = login("cliente@teste.com");
        mvc.perform(post("/api/test-drives/{id}/realizar", registro.getId())
                        .header("Authorization", "Bearer " + clienteToken)).andExpect(status().isForbidden());
        mvc.perform(post("/api/test-drives/{id}/realizar", registro.getId())
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.situacao").value("REALIZADO"));
        mvc.perform(get("/api/test-drives").param("data", inicio.toLocalDate().toString())
                        .param("veiculoId", veiculo.getId().toString()).header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].situacao").value("REALIZADO"));
        mvc.perform(post("/api/test-drives/{id}/realizar", registro.getId())
                        .header("Authorization", "Bearer " + admin)).andExpect(status().isConflict());
    }

    @Test
    void clienteAgendaConsultaECancelaApenasSeuAgendamento() throws Exception {
        Usuario outro = usuarios.saveAndFlush(Usuario.novoCliente("Outro", "outro@teste.com", encoder.encode("senha123")));
        String token = login("cliente@teste.com");
        String tokenOutro = login("outro@teste.com");
        Veiculo veiculo = criarVeiculo();
        LocalDateTime inicio = dataFutura().atTime(14, 0);
        String corpo = "{\"usuarioId\":" + outro.getId() + ",\"veiculoId\":" + veiculo.getId()
                + ",\"inicio\":\"" + inicio + "\"}";
        String resposta = mvc.perform(post("/api/test-drives").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isOk()).andExpect(jsonPath("$.usuarioId").value(cliente.getId()))
                .andExpect(jsonPath("$.criadoEm").exists()).andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(resposta, "$.id");
        assertEquals(inicio.plusMinutes(30), LocalDateTime.parse(JsonPath.read(resposta, "$.fim")));
        mvc.perform(get("/api/test-drives/meus").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(id));
        mvc.perform(get("/api/test-drives").param("data", inicio.toLocalDate().toString())
                        .header("Authorization", "Bearer " + token)).andExpect(status().isForbidden());
        mvc.perform(delete("/api/test-drives/{id}", id).header("Authorization", "Bearer " + tokenOutro))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/test-drives/{id}", id).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        assertTrue(horarios(token, veiculo.getId(), inicio.toLocalDate()).contains("14:00:00"));
    }

    @Test
    void permiteHorarioSeguinteEOutroVeiculoMasRejeitaSobreposicao() throws Exception {
        String primeiro = login("cliente@teste.com");
        usuarios.saveAndFlush(Usuario.novoCliente("Outro", "outro@teste.com", encoder.encode("senha123")));
        String segundo = login("outro@teste.com");
        Veiculo carro = criarVeiculo();
        Veiculo outroCarro = criarVeiculo();
        LocalDateTime inicio = dataFutura().atTime(14, 0);
        mvc.perform(post("/api/test-drives").header("Authorization", "Bearer " + primeiro)
                .contentType(MediaType.APPLICATION_JSON).content(corpoAgendamento(carro.getId(), inicio)))
                .andExpect(status().isOk());
        mvc.perform(post("/api/test-drives").header("Authorization", "Bearer " + segundo)
                .contentType(MediaType.APPLICATION_JSON).content(corpoAgendamento(carro.getId(), inicio)))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/test-drives").header("Authorization", "Bearer " + segundo)
                .contentType(MediaType.APPLICATION_JSON).content(corpoAgendamento(carro.getId(), inicio.plusMinutes(15))))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/test-drives").header("Authorization", "Bearer " + segundo)
                .contentType(MediaType.APPLICATION_JSON).content(corpoAgendamento(outroCarro.getId(), inicio)))
                .andExpect(status().isOk());
        mvc.perform(post("/api/test-drives").header("Authorization", "Bearer " + segundo)
                .contentType(MediaType.APPLICATION_JSON).content(corpoAgendamento(carro.getId(), inicio.plusMinutes(30))))
                .andExpect(status().isOk());
    }

    private String login(String email) throws Exception {
        String resposta = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"senha\":\"senha123\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(resposta, "$.accessToken");
    }

    private Veiculo criarVeiculo() {
        Veiculo veiculo = new Veiculo();
        veiculo.atualizar(new VeiculoRequest("Toyota", "Corolla", (short) 2023, (short) 2024,
                "Preto", 1000, "Flex", "Automatica", new java.math.BigDecimal("85000.00"),
                "Sedan", SituacaoVeiculo.DISPONIVEL));
        return veiculos.saveAndFlush(veiculo);
    }

    private String corpoAgendamento(Long veiculoId, LocalDateTime inicio) {
        return "{\"usuarioId\":" + cliente.getId() + ",\"veiculoId\":" + veiculoId
                + ",\"inicio\":\"" + inicio + "\"}";
    }

    private List<String> horarios(String token, Long veiculoId, LocalDate data) throws Exception {
        String resposta = mvc.perform(get("/api/test-drives/disponibilidade")
                        .param("veiculoId", veiculoId.toString()).param("data", data.toString())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(resposta, "$");
    }

    private LocalDate dataFutura() {
        LocalDate data = LocalDate.now().plusDays(7);
        while (data.getDayOfWeek() != DayOfWeek.MONDAY) {
            data = data.plusDays(1);
        }
        return data;
    }
}
