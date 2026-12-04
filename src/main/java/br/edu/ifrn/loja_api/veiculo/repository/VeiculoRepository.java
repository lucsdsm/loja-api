package br.edu.ifrn.loja_api.veiculo.repository;

import java.util.Optional;
import java.math.BigDecimal;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.edu.ifrn.loja_api.veiculo.model.Veiculo;

public interface VeiculoRepository
        extends JpaRepository<Veiculo, Long> {

    @Query("""
            SELECT v FROM Veiculo v
            WHERE v.situacao = br.edu.ifrn.loja_api.veiculo.model.SituacaoVeiculo.DISPONIVEL
              AND (:busca IS NULL OR LOWER(v.marca) LIKE CONCAT('%', :busca, '%')
                   OR LOWER(v.modelo) LIKE CONCAT('%', :busca, '%'))
              AND (:precoMin IS NULL OR v.preco >= :precoMin)
              AND (:precoMax IS NULL OR v.preco <= :precoMax)
              AND (:anoMin IS NULL OR v.anoModelo >= :anoMin)
              AND (:anoMax IS NULL OR v.anoModelo <= :anoMax)
            """)
    Page<Veiculo> buscarDisponiveis(@Param("busca") String busca,
            @Param("precoMin") BigDecimal precoMin, @Param("precoMax") BigDecimal precoMax,
            @Param("anoMin") Integer anoMin, @Param("anoMax") Integer anoMax, Pageable pageable);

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
