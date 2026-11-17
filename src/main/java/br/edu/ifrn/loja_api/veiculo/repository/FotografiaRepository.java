package br.edu.ifrn.loja_api.veiculo.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import br.edu.ifrn.loja_api.veiculo.model.FotografiaVeiculo;

public interface FotografiaRepository
        extends JpaRepository<FotografiaVeiculo, Long> {

    List<FotografiaVeiculo>
    findByVeiculo_IdOrderByPrincipalDescIdAsc(Long veiculoId);

    Optional<FotografiaVeiculo> findByIdAndVeiculo_Id(
            Long id,
            Long veiculoId
    );
}