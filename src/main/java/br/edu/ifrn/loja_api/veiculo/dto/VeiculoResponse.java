package br.edu.ifrn.loja_api.veiculo.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import br.edu.ifrn.loja_api.veiculo.model.SituacaoVeiculo;
import br.edu.ifrn.loja_api.veiculo.model.Veiculo;

public record VeiculoResponse(
        Long id,
        String marca,
        String modelo,
        Short anoFabricacao,
        Short anoModelo,
        String cor,
        Integer quilometragem,
        String combustivel,
        String transmissao,
        BigDecimal preco,
        String descricao,
        SituacaoVeiculo situacao,
        LocalDateTime criadoEm,
        LocalDateTime atualizadoEm
) {

    public static VeiculoResponse de(Veiculo veiculo) {
        return new VeiculoResponse(
                veiculo.getId(),
                veiculo.getMarca(),
                veiculo.getModelo(),
                veiculo.getAnoFabricacao(),
                veiculo.getAnoModelo(),
                veiculo.getCor(),
                veiculo.getQuilometragem(),
                veiculo.getCombustivel(),
                veiculo.getTransmissao(),
                veiculo.getPreco(),
                veiculo.getDescricao(),
                veiculo.getSituacao(),
                veiculo.getCriadoEm(),
                veiculo.getAtualizadoEm()
        );
    }
}