package br.edu.ifrn.loja_api.unitarios.veiculo.dto;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import br.edu.ifrn.loja_api.veiculo.model.SituacaoVeiculo;
import br.edu.ifrn.loja_api.veiculo.dto.VeiculoRequest;
import jakarta.validation.Validation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VeiculoRequestTest {
    @Test
    void rejeitaCamposObrigatoriosAusentes() {
        VeiculoRequest dados = new VeiculoRequest(" ", null, null, (short) 2024,
                "Preto", 1000, "Flex", "Manual", new BigDecimal("45000.00"),
                "Sedan", SituacaoVeiculo.DISPONIVEL);

        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var campos = factory.getValidator().validate(dados).stream()
                    .map(violacao -> violacao.getPropertyPath().toString())
                    .collect(java.util.stream.Collectors.toSet());
            assertEquals(3, campos.size());
            assertTrue(campos.containsAll(java.util.Set.of("marca", "modelo", "anoFabricacao")));
        }
    }
}
