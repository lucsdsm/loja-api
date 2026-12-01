package br.edu.ifrn.loja_api.testdrive.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

import br.edu.ifrn.loja_api.testdrive.model.AgendamentoTestDrive;

public interface AgendamentoRepository extends JpaRepository<AgendamentoTestDrive, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from AgendamentoTestDrive a where a.id = :id")
    Optional<AgendamentoTestDrive> buscarParaCancelamento(@Param("id") Long id);

    @Query("""
            select count(a) > 0 from AgendamentoTestDrive a
            where a.veiculo.id = :veiculoId
              and a.inicio < :fim and a.fim > :inicio
            """)
    boolean existeConflito(@Param("veiculoId") Long veiculoId,
                           @Param("inicio") LocalDateTime inicio,
                           @Param("fim") LocalDateTime fim);

    @Query("""
            select count(a) > 0 from AgendamentoTestDrive a
            where a.usuario.id = :usuarioId
              and a.inicio < :fim and a.fim > :inicio
            """)
    boolean existeConflitoUsuario(@Param("usuarioId") Long usuarioId,
                                  @Param("inicio") LocalDateTime inicio,
                                  @Param("fim") LocalDateTime fim);

    @Query("""
            select a from AgendamentoTestDrive a join fetch a.veiculo join fetch a.usuario
            where a.inicio >= :inicio and a.inicio < :fim
            order by a.inicio
            """)
    List<AgendamentoTestDrive> listarNoPeriodo(@Param("inicio") LocalDateTime inicio,
                                                @Param("fim") LocalDateTime fim);

    @Query("""
            select a from AgendamentoTestDrive a join fetch a.veiculo join fetch a.usuario
            where a.usuario.id = :usuarioId order by a.inicio
            """)
    List<AgendamentoTestDrive> listarDoUsuario(@Param("usuarioId") Long usuarioId);
}
