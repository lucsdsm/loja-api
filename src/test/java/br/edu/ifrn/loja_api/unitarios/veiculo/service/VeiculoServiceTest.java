package br.edu.ifrn.loja_api.unitarios.veiculo.service;

import java.math.BigDecimal;
import java.time.Year;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import br.edu.ifrn.loja_api.veiculo.dto.VeiculoRequest;
import br.edu.ifrn.loja_api.veiculo.model.FotografiaVeiculo;
import br.edu.ifrn.loja_api.veiculo.model.SituacaoVeiculo;
import br.edu.ifrn.loja_api.veiculo.model.Veiculo;
import br.edu.ifrn.loja_api.veiculo.repository.FotografiaRepository;
import br.edu.ifrn.loja_api.veiculo.repository.VeiculoRepository;
import br.edu.ifrn.loja_api.veiculo.storage.ArmazenamentoFotos;
import br.edu.ifrn.loja_api.veiculo.service.VeiculoService;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class VeiculoServiceTest {
    private final VeiculoRepository veiculos = mock(VeiculoRepository.class);
    private final FotografiaRepository fotografias = mock(FotografiaRepository.class);
    private final ArmazenamentoFotos armazenamento = mock(ArmazenamentoFotos.class);
    private final VeiculoService service = new VeiculoService(veiculos, fotografias, armazenamento);

    @AfterEach
    void limparSincronizacao() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void cadastraVeiculoComFotoPrincipal() {
        TransactionSynchronizationManager.initSynchronization();
        MultipartFile arquivo = mock(MultipartFile.class);
        when(veiculos.saveAndFlush(any(Veiculo.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(armazenamento.salvar(arquivo)).thenReturn(
                new ArmazenamentoFotos.ArquivoSalvo("foto.png", "image/png", 123));
        when(fotografias.saveAndFlush(any(FotografiaVeiculo.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var resposta = service.cadastrar(dados(), List.of(arquivo));

        assertEquals("Toyota", resposta.marca());
        assertEquals(SituacaoVeiculo.DISPONIVEL, resposta.situacao());
        var captor = org.mockito.ArgumentCaptor.forClass(FotografiaVeiculo.class);
        verify(fotografias).saveAndFlush(captor.capture());
        assertTrue(captor.getValue().isPrincipal());
        assertEquals("foto.png", captor.getValue().getNomeArmazenado());
    }

    @Test
    void rejeitaCadastroSemFoto() {
        ResponseStatusException erro = assertThrows(ResponseStatusException.class,
                () -> service.cadastrar(dados(), List.of()));
        assertEquals(HttpStatus.BAD_REQUEST, erro.getStatusCode());
        verify(veiculos, never()).saveAndFlush(any());
    }

    @Test
    void atualizaVeiculoExistente() {
        Veiculo veiculo = new Veiculo();
        veiculo.atualizar(dados());
        when(veiculos.buscarParaAlteracao(7L)).thenReturn(Optional.of(veiculo));
        VeiculoRequest novosDados = new VeiculoRequest(" Honda ", "Civic", (short) 2022,
                (short) 2023, "Prata", 10000, "Flex", "Automatico",
                new BigDecimal("99000.00"), "Sedan", SituacaoVeiculo.VENDIDO);

        var resposta = service.atualizar(7L, novosDados);

        assertEquals("Honda", resposta.marca());
        assertEquals("Civic", veiculo.getModelo());
        assertEquals(SituacaoVeiculo.VENDIDO, resposta.situacao());
        verify(veiculos).flush();
    }

    @Test
    void desativaVeiculoSemApagarDadosOuArquivos() {
        Veiculo veiculo = new Veiculo();
        veiculo.atualizar(dados());
        when(veiculos.buscarParaAlteracao(7L)).thenReturn(Optional.of(veiculo));

        service.excluir(7L);

        assertEquals(SituacaoVeiculo.INATIVO, veiculo.getSituacao());
        verify(veiculos).flush();
        verify(veiculos, never()).delete(any());
        verify(fotografias, never()).deleteAll(any(Iterable.class));
        verify(armazenamento, never()).excluir(any());
    }

    @Test
    void rejeitaAnoAlemDoProximoAnoCivil() {
        VeiculoRequest invalido = new VeiculoRequest("Toyota", "Corolla",
                (short) (Year.now().getValue() + 2), (short) 2024, "Preto", 1000,
                "Flex", "Automatico", new BigDecimal("85000.00"), "Sedan",
                SituacaoVeiculo.DISPONIVEL);

        ResponseStatusException erro = assertThrows(ResponseStatusException.class,
                () -> service.atualizar(7L, invalido));
        assertEquals(HttpStatus.BAD_REQUEST, erro.getStatusCode());
        verify(veiculos, never()).buscarParaAlteracao(any());
    }

    @Test
    void removeArquivoEnviadoQuandoTransacaoDeCadastroFalha() {
        TransactionSynchronizationManager.initSynchronization();
        MultipartFile arquivo = mock(MultipartFile.class);
        when(veiculos.saveAndFlush(any(Veiculo.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(armazenamento.salvar(arquivo)).thenReturn(
                new ArmazenamentoFotos.ArquivoSalvo("foto.png", "image/png", 123));
        when(fotografias.saveAndFlush(any(FotografiaVeiculo.class))).thenAnswer(invocation -> invocation.getArgument(0));
        service.cadastrar(dados(), List.of(arquivo));

        verify(armazenamento, never()).excluir(any());
        TransactionSynchronizationManager.getSynchronizations().forEach(
                sincronizacao -> sincronizacao.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK));
        verify(armazenamento).excluir("foto.png");
    }

    @Test
    void excluirFotoPrincipalPromoveOutraEMantemArquivoAteCommit() {
        TransactionSynchronizationManager.initSynchronization();
        Veiculo veiculo = new Veiculo();
        FotografiaVeiculo principal = mock(FotografiaVeiculo.class);
        FotografiaVeiculo restante = mock(FotografiaVeiculo.class);
        when(veiculos.buscarParaAlteracao(7L)).thenReturn(Optional.of(veiculo));
        when(fotografias.findByIdAndVeiculo_Id(11L, 7L)).thenReturn(Optional.of(principal));
        when(principal.getNomeArmazenado()).thenReturn("foto.png");
        when(principal.isPrincipal()).thenReturn(true);
        when(fotografias.findByVeiculo_IdOrderByPrincipalDescIdAsc(7L)).thenReturn(List.of(restante));

        service.excluirFoto(7L, 11L);

        verify(fotografias).delete(principal);
        verify(restante).setPrincipal(true);
        verify(armazenamento, never()).excluir(any());
        TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);
        verify(armazenamento).excluir("foto.png");
    }

    private VeiculoRequest dados() {
        return new VeiculoRequest("Toyota", "Corolla", (short) 2023, (short) 2024,
                "Preto", 1000, "Flex", "Automatico", new BigDecimal("85000.00"),
                "Sedan", SituacaoVeiculo.DISPONIVEL);
    }
}
