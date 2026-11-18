package br.edu.ifrn.loja_api.veiculo.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.edu.ifrn.loja_api.veiculo.model.Veiculo;

public interface VeiculoRepository
        extends JpaRepository<Veiculo, Long> {

    @Query(
            value = """
                    SELECT *
                    FROM veiculos
                    WHERE id = :id
                    FOR UPDATE
                    """,
            nativeQuery = true
    )
    Optional<Veiculo> buscarParaAlteracao(
            @Param("id") Long id
    );
}