package br.edu.ifrn.loja_api.veiculo.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import br.edu.ifrn.loja_api.veiculo.model.SituacaoVeiculo;

public record VeiculoRequest(

        @NotBlank
        @Size(max = 80)
        String marca,

        @NotBlank
        @Size(max = 120)
        String modelo,

        @NotNull
        @Min(1886)
        Short anoFabricacao,

        @NotNull
        @Min(1886)
        Short anoModelo,

        @NotBlank
        @Size(max = 50)
        String cor,

        @NotNull
        @Min(0)
        Integer quilometragem,

        @NotBlank
        @Size(max = 30)
        String combustivel,

        @NotBlank
        @Size(max = 30)
        String transmissao,

        @NotNull
        @DecimalMin("0.01")
        @Digits(integer = 13, fraction = 2)
        BigDecimal preco,

        @NotBlank
        @Size(max = 10000)
        String descricao,

        @NotNull
        SituacaoVeiculo situacao

) {
}