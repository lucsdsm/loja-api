package br.edu.ifrn.loja_api.testdrive.dto;

import java.time.LocalDateTime;

import br.edu.ifrn.loja_api.testdrive.model.AgendamentoTestDrive;

public record AgendamentoResponse(
        Long id, Long usuarioId, String usuario, Long veiculoId, String veiculo,
        LocalDateTime inicio, LocalDateTime fim, LocalDateTime criadoEm
) {
    public static AgendamentoResponse de(AgendamentoTestDrive agendamento) {
        var veiculo = agendamento.getVeiculo();
        var usuario = agendamento.getUsuario();
        return new AgendamentoResponse(
                agendamento.getId(), usuario.getId(), usuario.getNome(), veiculo.getId(),
                veiculo.getMarca() + " " + veiculo.getModelo(),
                agendamento.getInicio(), agendamento.getFim(), agendamento.getCriadoEm());
    }
}
