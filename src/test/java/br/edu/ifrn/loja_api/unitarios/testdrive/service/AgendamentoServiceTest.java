package br.edu.ifrn.loja_api.unitarios.testdrive.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import br.edu.ifrn.loja_api.testdrive.dto.AgendamentoRequest;
import br.edu.ifrn.loja_api.testdrive.model.AgendamentoTestDrive;
import br.edu.ifrn.loja_api.testdrive.model.SituacaoAgendamento;
import br.edu.ifrn.loja_api.testdrive.repository.AgendamentoRepository;
import br.edu.ifrn.loja_api.testdrive.service.AgendamentoService;
import br.edu.ifrn.loja_api.usuario.model.Usuario;
import br.edu.ifrn.loja_api.usuario.repository.UsuarioRepository;
import br.edu.ifrn.loja_api.veiculo.model.SituacaoVeiculo;
import br.edu.ifrn.loja_api.veiculo.model.Veiculo;
import br.edu.ifrn.loja_api.veiculo.repository.VeiculoRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AgendamentoServiceTest {
    private final AgendamentoRepository agendamentos = mock(AgendamentoRepository.class);
    private final UsuarioRepository usuarios = mock(UsuarioRepository.class);
    private final VeiculoRepository veiculos = mock(VeiculoRepository.class);
    private final AgendamentoService service = new AgendamentoService(agendamentos, usuarios, veiculos);

    @Test
    void mostraHorarioLivreEEscondeHorarioOcupado() {
        LocalDate data = proximaSegunda();
        Veiculo veiculo = veiculo(SituacaoVeiculo.DISPONIVEL);
        when(veiculos.findById(2L)).thenReturn(Optional.of(veiculo));
        LocalDateTime ocupado = data.atTime(10, 0);
        when(agendamentos.existeConflito(2L, ocupado, ocupado.plusMinutes(30))).thenReturn(true);

        var horarios = service.horariosDisponiveis(2L, data);

        assertTrue(horarios.contains(LocalTime.of(9, 0)));
        assertFalse(horarios.contains(LocalTime.of(10, 0)));
        assertTrue(horarios.contains(LocalTime.of(16, 0)));
    }

    @Test
    void veiculoIndisponivelNaoTemHorariosLivres() {
        Veiculo veiculo = veiculo(SituacaoVeiculo.VENDIDO);
        when(veiculos.findById(2L)).thenReturn(Optional.of(veiculo));
        assertTrue(service.horariosDisponiveis(2L, proximaSegunda()).isEmpty());
        verify(agendamentos, never()).existeConflito(any(), any(), any());
    }

    @Test
    void rejeitaAgendamentoEmHorarioOcupado() {
        LocalDateTime inicio = proximaSegunda().atTime(10, 0);
        prepararClienteEVeiculo();
        when(agendamentos.existeConflito(2L, inicio, inicio.plusMinutes(30))).thenReturn(true);

        ResponseStatusException erro = assertThrows(ResponseStatusException.class,
                () -> service.agendar(1L, new AgendamentoRequest(null, 2L, inicio), false));

        assertEquals(HttpStatus.CONFLICT, erro.getStatusCode());
        verify(agendamentos, never()).saveAndFlush(any());
    }

    @Test
    void agendaHorarioLivrePorTrintaMinutos() {
        LocalDateTime inicio = proximaSegunda().atTime(10, 30);
        prepararClienteEVeiculo();
        when(agendamentos.saveAndFlush(any(AgendamentoTestDrive.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var resposta = service.agendar(1L, new AgendamentoRequest(null, 2L, inicio), false);

        assertEquals(1L, resposta.usuarioId());
        assertEquals(2L, resposta.veiculoId());
        assertEquals(inicio.plusMinutes(30), resposta.fim());
    }

    @Test
    void cancelaAgendamentoExistente() {
        Usuario usuario = mock(Usuario.class);
        when(usuario.getId()).thenReturn(1L);
        AgendamentoTestDrive agendamento = new AgendamentoTestDrive(usuario, mock(Veiculo.class), proximaSegunda().atTime(10, 0), proximaSegunda().atTime(10, 30));
        when(agendamentos.buscarParaCancelamento(3L)).thenReturn(Optional.of(agendamento));
        service.cancelar(3L, 1L, false);
        assertEquals(SituacaoAgendamento.CANCELADO, agendamento.getSituacao());
        verify(agendamentos, never()).delete(agendamento);
    }

    @Test
    void rejeitaCancelamentoDeAgendamentoInexistente() {
        ResponseStatusException erro = assertThrows(ResponseStatusException.class,
                () -> service.cancelar(3L, 1L, false));
        assertEquals(HttpStatus.NOT_FOUND, erro.getStatusCode());
        verify(agendamentos, never()).delete(any());
    }

    @Test
    void rejeitaCancelamentoPassadoOuDeOutroCliente() {
        Usuario usuario = mock(Usuario.class);
        when(usuario.getId()).thenReturn(1L);
        AgendamentoTestDrive passado = new AgendamentoTestDrive(usuario, mock(Veiculo.class),
                LocalDateTime.now().minusDays(1), LocalDateTime.now().minusDays(1).plusMinutes(30));
        when(agendamentos.buscarParaCancelamento(3L)).thenReturn(Optional.of(passado));
        assertEquals(HttpStatus.FORBIDDEN, assertThrows(ResponseStatusException.class,
                () -> service.cancelar(3L, 2L, false)).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class,
                () -> service.cancelar(3L, 1L, false)).getStatusCode());
        verify(agendamentos, never()).delete(any());
    }

    @Test
    void rejeitaHorarioPassadoEInicioAposExpediente() {
        prepararClienteEVeiculo();
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class,
                () -> service.agendar(1L, new AgendamentoRequest(null, 2L, LocalDateTime.now().minusDays(1)), false)).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class,
                () -> service.agendar(1L, new AgendamentoRequest(null, 2L, proximaSegunda().atTime(17, 0)), false)).getStatusCode());
        verify(agendamentos, never()).saveAndFlush(any());
    }

    @Test
    void rejeitaAgendamentoDeVeiculoVendido() {
        Veiculo veiculo = veiculo(SituacaoVeiculo.VENDIDO);
        when(veiculos.buscarParaAlteracao(2L)).thenReturn(Optional.of(veiculo));
        assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                () -> service.agendar(1L, new AgendamentoRequest(null, 2L, proximaSegunda().atTime(10, 0)), false)).getStatusCode());
        verify(agendamentos, never()).saveAndFlush(any());
    }

    private void prepararClienteEVeiculo() {
        Veiculo veiculo = veiculo(SituacaoVeiculo.DISPONIVEL);
        when(veiculos.buscarParaAlteracao(2L)).thenReturn(Optional.of(veiculo));
        Usuario usuario = mock(Usuario.class);
        when(usuario.getId()).thenReturn(1L);
        when(usuario.getNome()).thenReturn("Maria");
        when(usuario.isAtivo()).thenReturn(true);
        when(usuarios.buscarParaAlteracao(1L)).thenReturn(Optional.of(usuario));
    }

    private Veiculo veiculo(SituacaoVeiculo situacao) {
        Veiculo veiculo = mock(Veiculo.class);
        when(veiculo.getSituacao()).thenReturn(situacao);
        if (situacao == SituacaoVeiculo.DISPONIVEL) {
            when(veiculo.getId()).thenReturn(2L);
            when(veiculo.getMarca()).thenReturn("Toyota");
            when(veiculo.getModelo()).thenReturn("Corolla");
        }
        return veiculo;
    }

    private LocalDate proximaSegunda() {
        LocalDate data = LocalDate.now().plusDays(7);
        while (data.getDayOfWeek() != java.time.DayOfWeek.MONDAY) {
            data = data.plusDays(1);
        }
        return data;
    }
}
