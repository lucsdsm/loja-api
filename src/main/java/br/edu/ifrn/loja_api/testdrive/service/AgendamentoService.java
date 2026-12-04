package br.edu.ifrn.loja_api.testdrive.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.ArrayList;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import br.edu.ifrn.loja_api.testdrive.dto.AgendamentoRequest;
import br.edu.ifrn.loja_api.testdrive.dto.AgendamentoResponse;
import br.edu.ifrn.loja_api.testdrive.model.AgendamentoTestDrive;
import br.edu.ifrn.loja_api.testdrive.model.SituacaoAgendamento;
import br.edu.ifrn.loja_api.testdrive.repository.AgendamentoRepository;
import br.edu.ifrn.loja_api.usuario.repository.UsuarioRepository;
import br.edu.ifrn.loja_api.veiculo.repository.VeiculoRepository;
import br.edu.ifrn.loja_api.veiculo.model.SituacaoVeiculo;

@Service
public class AgendamentoService {
    private static final int DURACAO_MINUTOS = 30;
    private final AgendamentoRepository agendamentos;
    private final UsuarioRepository usuarios;
    private final VeiculoRepository veiculos;

    public AgendamentoService(AgendamentoRepository agendamentos, UsuarioRepository usuarios,
                              VeiculoRepository veiculos) {
        this.agendamentos = agendamentos;
        this.usuarios = usuarios;
        this.veiculos = veiculos;
    }

    public List<AgendamentoResponse> listar(LocalDate data, Long veiculoId) {
        LocalDateTime inicio = data.atStartOfDay();
        return agendamentos.listarNoPeriodo(inicio, inicio.plusDays(1))
                .stream().filter(a -> veiculoId == null || a.getVeiculo().getId().equals(veiculoId))
                .map(AgendamentoResponse::de).toList();
    }

    public List<AgendamentoResponse> listarDoUsuario(Long usuarioId) {
        return agendamentos.listarDoUsuario(usuarioId).stream()
                .map(AgendamentoResponse::de).toList();
    }

    public List<LocalTime> horariosDisponiveis(Long veiculoId, LocalDate data) {
        var veiculo = veiculos.findById(veiculoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Veículo não encontrado."));
        if (veiculo.getSituacao() != SituacaoVeiculo.DISPONIVEL) {
            return List.of();
        }
        List<LocalTime> livres = new ArrayList<>();
        for (LocalTime hora = LocalTime.of(9, 0); !hora.isAfter(LocalTime.of(16, 30)); hora = hora.plusMinutes(30)) {
            LocalDateTime inicio = data.atTime(hora);
            if (data.getDayOfWeek() != DayOfWeek.SUNDAY && !inicio.isBefore(LocalDateTime.now())
                    && !agendamentos.existeConflito(veiculoId, inicio, inicio.plusMinutes(DURACAO_MINUTOS))) {
                livres.add(hora);
            }
        }
        return livres;
    }

    @Transactional
    public AgendamentoResponse agendar(Long usuarioLogadoId, AgendamentoRequest dados, boolean admin) {
        // Serializa agendamentos do mesmo veículo para evitar conflito entre pedidos simultâneos.
        var veiculo = veiculos.buscarParaAlteracao(dados.veiculoId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Veículo não encontrado."));
        if (veiculo.getSituacao() != SituacaoVeiculo.DISPONIVEL) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "O veículo não está disponível para test-drive.");
        }
        Long usuarioId = admin && dados.usuarioId() != null ? dados.usuarioId() : usuarioLogadoId;
        var usuario = usuarios.buscarParaAlteracao(usuarioId)
                .filter(u -> u.isAtivo())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuário indisponível."));

        LocalDateTime inicio = dados.inicio();
        LocalDateTime fim = inicio.plusMinutes(DURACAO_MINUTOS);
        if (inicio.isBefore(LocalDateTime.now()) || !horarioComercial(inicio) || !horarioComercial(fim)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Escolha um horário futuro entre 9h e 17h, de segunda a sábado.");
        }
        if (agendamentos.existeConflito(veiculo.getId(), inicio, fim)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Esse veículo já possui um test-drive nesse horário.");
        }
        if (agendamentos.existeConflitoUsuario(usuario.getId(), inicio, fim)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "O cliente já possui um test-drive nesse horário.");
        }

        return AgendamentoResponse.de(agendamentos.saveAndFlush(
                new AgendamentoTestDrive(usuario, veiculo, inicio, fim)));
    }

    @Transactional
    public void cancelar(Long id, Long usuarioId, boolean admin) {
        var agendamento = agendamentos.buscarParaCancelamento(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Agendamento não encontrado."));
        if (!admin && !agendamento.getUsuario().getId().equals(usuarioId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Você não pode cancelar este agendamento.");
        }
        if (agendamento.getSituacao() != SituacaoAgendamento.CONFIRMADO) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Somente agendamentos confirmados podem ser cancelados.");
        }
        if (!agendamento.getInicio().isAfter(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Somente agendamentos futuros podem ser cancelados.");
        }
        agendamento.cancelar();
    }

    @Transactional
    public AgendamentoResponse realizar(Long id) {
        var agendamento = agendamentos.buscarParaCancelamento(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Agendamento não encontrado."));
        if (agendamento.getSituacao() != SituacaoAgendamento.CONFIRMADO) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Somente agendamentos confirmados podem ser realizados.");
        }
        if (agendamento.getFim().isAfter(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O test-drive ainda não terminou.");
        }
        agendamento.realizar();
        return AgendamentoResponse.de(agendamento);
    }

    private boolean horarioComercial(LocalDateTime horario) {
        DayOfWeek dia = horario.getDayOfWeek();
        LocalTime hora = horario.toLocalTime();
        return dia != DayOfWeek.SUNDAY && !hora.isBefore(LocalTime.of(9, 0))
                && !hora.isAfter(LocalTime.of(17, 0))
                && horario.getMinute() % 30 == 0 && horario.getSecond() == 0
                && horario.getNano() == 0;
    }
}
