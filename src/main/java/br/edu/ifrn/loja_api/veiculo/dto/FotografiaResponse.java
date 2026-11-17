package br.edu.ifrn.loja_api.veiculo.dto;

import java.time.LocalDateTime;

import br.edu.ifrn.loja_api.veiculo.model.FotografiaVeiculo;

public record FotografiaResponse(
        Long id,
        Long veiculoId,
        String tipoConteudo,
        Long tamanhoBytes,
        boolean principal,
        LocalDateTime criadoEm,
        String url
) {

    public static FotografiaResponse de(FotografiaVeiculo foto) {
        Long veiculoId = foto.getVeiculo().getId();

        return new FotografiaResponse(
                foto.getId(),
                veiculoId,
                foto.getTipoConteudo(),
                foto.getTamanhoBytes(),
                foto.isPrincipal(),
                foto.getCriadoEm(),
                "/api/veiculos/" + veiculoId
                        + "/fotos/" + foto.getId()
        );
    }
}