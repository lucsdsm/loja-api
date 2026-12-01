package br.edu.ifrn.loja_api.integracao;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import br.edu.ifrn.loja_api.testdrive.dto.AgendamentoRequest;
import br.edu.ifrn.loja_api.testdrive.repository.AgendamentoRepository;
import br.edu.ifrn.loja_api.testdrive.service.AgendamentoService;
import br.edu.ifrn.loja_api.usuario.model.Usuario;
import br.edu.ifrn.loja_api.usuario.repository.UsuarioRepository;
import br.edu.ifrn.loja_api.veiculo.dto.VeiculoRequest;
import br.edu.ifrn.loja_api.veiculo.model.SituacaoVeiculo;
import br.edu.ifrn.loja_api.veiculo.model.Veiculo;
import br.edu.ifrn.loja_api.veiculo.repository.VeiculoRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class ConcorrenciaAgendamentoTest {
    @Autowired AgendamentoService service;
    @Autowired AgendamentoRepository agendamentos;
    @Autowired UsuarioRepository usuarios;
    @Autowired VeiculoRepository veiculos;
    @Autowired TransactionTemplate transacoes;

    @Test
    void pedidosSimultaneosParaOMesmoVeiculoGeramUmaReserva() throws Exception {
        long[] ids = transacoes.execute(status -> {
            var primeiro = usuarios.save(Usuario.novoCliente("Primeiro", "concorrencia1@teste.com", "hash"));
            var segundo = usuarios.save(Usuario.novoCliente("Segundo", "concorrencia2@teste.com", "hash"));
            var veiculo = new Veiculo();
            veiculo.atualizar(new VeiculoRequest("Toyota", "Corolla", (short) 2023, (short) 2024,
                    "Preto", 0, "Flex", "Manual", new BigDecimal("50000.00"), "Carro", SituacaoVeiculo.DISPONIVEL));
            veiculos.saveAndFlush(veiculo);
            return new long[] {primeiro.getId(), segundo.getId(), veiculo.getId()};
        });
        LocalDate data = LocalDate.now().plusDays(7);
        while (data.getDayOfWeek() != DayOfWeek.MONDAY) data = data.plusDays(1);
        LocalDateTime inicio = data.atTime(14, 0);
        var prontos = new CountDownLatch(2);
        var iniciar = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var tarefas = java.util.stream.LongStream.of(ids[0], ids[1]).mapToObj(id -> executor.submit(() -> {
                prontos.countDown();
                if (!iniciar.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("Tempo de espera esgotado");
                try {
                    service.agendar(id, new AgendamentoRequest(null, ids[2], inicio), false);
                    return HttpStatus.OK;
                } catch (ResponseStatusException e) {
                    return e.getStatusCode();
                }
            })).toList();
            assertTrue(prontos.await(10, TimeUnit.SECONDS));
            iniciar.countDown();
            var resultados = java.util.List.of(tarefas.get(0).get(20, TimeUnit.SECONDS), tarefas.get(1).get(20, TimeUnit.SECONDS));
            assertEquals(1, resultados.stream().filter(HttpStatus.OK::equals).count());
            assertEquals(1, resultados.stream().filter(HttpStatus.CONFLICT::equals).count());
        } finally {
            iniciar.countDown();
            transacoes.executeWithoutResult(status -> {
                agendamentos.listarNoPeriodo(inicio, inicio.plusMinutes(30)).forEach(agendamentos::delete);
                agendamentos.flush();
                veiculos.deleteById(ids[2]);
                usuarios.deleteById(ids[0]);
                usuarios.deleteById(ids[1]);
            });
        }
    }
}
