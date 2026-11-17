package br.edu.ifrn.loja_api.veiculo.repository;

import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.edu.ifrn.loja_api.veiculo.model.Veiculo;

public interface VeiculoRepository
        extends JpaRepository<Veiculo, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from Veiculo v where v.id = :id")
    Optional<Veiculo> buscarParaAlteracao(@Param("id") Long id);
}