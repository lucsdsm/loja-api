package br.edu.ifrn.loja_api.testdrive.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotNull;

public record AgendamentoRequest(
        Long usuarioId,
        @NotNull Long veiculoId,
        @NotNull LocalDateTime inicio
) {}
