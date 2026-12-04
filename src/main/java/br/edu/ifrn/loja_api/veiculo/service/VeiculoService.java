package br.edu.ifrn.loja_api.veiculo.service;

import java.time.Year;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import br.edu.ifrn.loja_api.veiculo.dto.FotografiaResponse;
import br.edu.ifrn.loja_api.veiculo.dto.VeiculoRequest;
import br.edu.ifrn.loja_api.veiculo.dto.VeiculoResponse;
import br.edu.ifrn.loja_api.veiculo.model.FotografiaVeiculo;
import br.edu.ifrn.loja_api.veiculo.model.Veiculo;
import br.edu.ifrn.loja_api.veiculo.repository.FotografiaRepository;
import br.edu.ifrn.loja_api.veiculo.repository.VeiculoRepository;
import br.edu.ifrn.loja_api.veiculo.storage.ArmazenamentoFotos;

/** Mantém os dados do veículo e os arquivos de foto em sincronia. */
@Service
@Transactional(readOnly = true)
public class VeiculoService {

    private static final Logger log = LoggerFactory.getLogger(VeiculoService.class);

    private final VeiculoRepository veiculos;
    private final FotografiaRepository fotografias;
    private final ArmazenamentoFotos armazenamento;

    public VeiculoService(
            VeiculoRepository veiculos,
            FotografiaRepository fotografias,
            ArmazenamentoFotos armazenamento) {

        this.veiculos = veiculos;
        this.fotografias = fotografias;
        this.armazenamento = armazenamento;
    }

    public Page<VeiculoResponse> listar(int pagina, int tamanho, String busca,
            BigDecimal precoMin, BigDecimal precoMax, Integer anoMin, Integer anoMax) {
        if ((precoMin != null && precoMin.signum() < 0) || (precoMax != null && precoMax.signum() < 0)
                || (precoMin != null && precoMax != null && precoMin.compareTo(precoMax) > 0)
                || (anoMin != null && anoMin < 1886) || (anoMax != null && anoMax < 1886)
                || (anoMin != null && anoMax != null && anoMin > anoMax)) {
            throw erro(HttpStatus.BAD_REQUEST, "Faixa de preço ou ano inválida.");
        }
        String termo = busca == null || busca.isBlank() ? null : busca.trim().toLowerCase(Locale.ROOT);
        return veiculos.buscarDisponiveis(termo, precoMin, precoMax, anoMin, anoMax, paginacao(pagina, tamanho))
                .map(VeiculoResponse::de);
    }

    public Page<VeiculoResponse> listarTodos(int pagina, int tamanho) {
        return veiculos.findAll(paginacao(pagina, tamanho)).map(VeiculoResponse::de);
    }

    private PageRequest paginacao(int pagina, int tamanho) {
        if (pagina < 0 || tamanho < 1 || tamanho > 100) {
            throw erro(
                    HttpStatus.BAD_REQUEST,
                    "Use pagina >= 0 e tamanho entre 1 e 100."
            );
        }

        return PageRequest.of(
                pagina,
                tamanho,
                Sort.by("id").descending()
        );

    }

    public VeiculoResponse consultar(Long id) {
        return VeiculoResponse.de(buscar(id));
    }

    @Transactional
    public VeiculoResponse cadastrar(
            VeiculoRequest dados,
            List<MultipartFile> fotos) {
        validarAnos(dados);

        if (fotos.isEmpty() || fotos.stream().anyMatch(MultipartFile::isEmpty)) {
            throw erro(HttpStatus.BAD_REQUEST, "Informe ao menos uma foto válida.");
        }

        Veiculo veiculo = new Veiculo();
        veiculo.atualizar(dados);
        veiculo = veiculos.saveAndFlush(veiculo);

        boolean principal = true;
        for (MultipartFile arquivo : fotos) {
            salvarFoto(veiculo, arquivo, principal);
            principal = false;
        }

        return VeiculoResponse.de(veiculo);
    }

    @Transactional
    public VeiculoResponse atualizar(
            Long id,
            VeiculoRequest dados) {

        validarAnos(dados);

        Veiculo veiculo = bloquear(id);
        veiculo.atualizar(dados);

        veiculos.flush();

        return VeiculoResponse.de(veiculo);
    }

    @Transactional
    public void excluir(Long id) {
        Veiculo veiculo = bloquear(id);

        List<FotografiaVeiculo> fotos =
                fotografias
                        .findByVeiculo_IdOrderByPrincipalDescIdAsc(id);

        List<String> nomes = fotos.stream()
                .map(FotografiaVeiculo::getNomeArmazenado)
                .toList();

        fotografias.deleteAll(fotos);
        fotografias.flush();

        veiculos.delete(veiculo);
        veiculos.flush();

        excluirArquivosAposCommit(nomes);
    }

    public List<FotografiaResponse> listarFotos(Long veiculoId) {
        buscar(veiculoId);

        return fotografias
                .findByVeiculo_IdOrderByPrincipalDescIdAsc(veiculoId)
                .stream()
                .map(FotografiaResponse::de)
                .toList();
    }

    @Transactional
    public FotografiaResponse adicionarFoto(
            Long veiculoId,
            MultipartFile arquivo) {

        Veiculo veiculo = bloquear(veiculoId);

        boolean primeiraFoto = fotografias
                .findByVeiculo_IdOrderByPrincipalDescIdAsc(veiculoId)
                .isEmpty();

        return FotografiaResponse.de(salvarFoto(veiculo, arquivo, primeiraFoto));
    }

    private FotografiaVeiculo salvarFoto(
            Veiculo veiculo, MultipartFile arquivo, boolean principal) {
        ArmazenamentoFotos.ArquivoSalvo salvo =
                armazenamento.salvar(arquivo);

        limparUploadSeRollback(salvo.nome());

        FotografiaVeiculo foto = new FotografiaVeiculo();
        foto.setVeiculo(veiculo);
        foto.setNomeArmazenado(salvo.nome());
        foto.setTipoConteudo(salvo.tipo());
        foto.setTamanhoBytes(salvo.tamanho());
        foto.setPrincipal(principal);

        return fotografias.saveAndFlush(foto);
    }

    public ConteudoFoto consultarFoto(
            Long veiculoId,
            Long fotoId) {

        FotografiaVeiculo foto = buscarFoto(veiculoId, fotoId);

        return new ConteudoFoto(
                foto.getTipoConteudo(),
                armazenamento.carregar(foto.getNomeArmazenado())
        );
    }

    @Transactional
    public FotografiaResponse definirPrincipal(
            Long veiculoId,
            Long fotoId) {

        bloquear(veiculoId);

        FotografiaVeiculo escolhida =
                buscarFoto(veiculoId, fotoId);

        List<FotografiaVeiculo> fotos =
                fotografias
                        .findByVeiculo_IdOrderByPrincipalDescIdAsc(
                                veiculoId
                        );

        fotos.forEach(foto ->
                foto.setPrincipal(foto.getId().equals(escolhida.getId()))
        );

        fotografias.flush();

        return FotografiaResponse.de(escolhida);
    }

    @Transactional
    public void excluirFoto(Long veiculoId, Long fotoId) {
        bloquear(veiculoId);

        FotografiaVeiculo foto = buscarFoto(veiculoId, fotoId);
        String nome = foto.getNomeArmazenado();
        boolean eraPrincipal = foto.isPrincipal();

        fotografias.delete(foto);
        fotografias.flush();

        if (eraPrincipal) {
            List<FotografiaVeiculo> restantes =
                    fotografias
                            .findByVeiculo_IdOrderByPrincipalDescIdAsc(
                                    veiculoId
                            );

            if (!restantes.isEmpty()) {
                restantes.getFirst().setPrincipal(true);
            }
        }

        excluirArquivosAposCommit(List.of(nome));
    }

    private Veiculo buscar(Long id) {
        return veiculos.findById(id)
                .orElseThrow(() -> erro(
                        HttpStatus.NOT_FOUND,
                        "Veiculo nao encontrado."
                ));
    }

    private Veiculo bloquear(Long id) {
        return veiculos.buscarParaAlteracao(id)
                .orElseThrow(() -> erro(
                        HttpStatus.NOT_FOUND,
                        "Veiculo nao encontrado."
                ));
    }

    private FotografiaVeiculo buscarFoto(
            Long veiculoId,
            Long fotoId) {

        return fotografias
                .findByIdAndVeiculo_Id(fotoId, veiculoId)
                .orElseThrow(() -> erro(
                        HttpStatus.NOT_FOUND,
                        "Fotografia nao encontrada neste veiculo."
                ));
    }

    private void validarAnos(VeiculoRequest dados) {
        int limite = Year.now().getValue() + 1;

        if (dados.anoFabricacao() > limite
                || dados.anoModelo() > limite) {
            throw erro(
                    HttpStatus.BAD_REQUEST,
                    "Os anos nao podem ultrapassar o proximo ano civil."
            );
        }
    }

    private void limparUploadSeRollback(String nome) {
        // O upload ocorre antes do commit; remove o arquivo se a transação falhar.
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCompletion(int status) {
                        if (status != STATUS_COMMITTED) {
                            excluirArquivoComLog(nome);
                        }
                    }
                }
        );
    }

    private void excluirArquivosAposCommit(List<String> nomes) {
        // Evita apagar arquivos enquanto a transação ainda pode ser revertida.
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        nomes.forEach(
                                VeiculoService.this::excluirArquivoComLog
                        );
                    }
                }
        );
    }

    private void excluirArquivoComLog(String nome) {
        try {
            armazenamento.excluir(nome);
        } catch (RuntimeException exception) {
            log.error(
                    "Falha ao limpar arquivo de fotografia: {}",
                    nome,
                    exception
            );
        }
    }

    private ResponseStatusException erro(
            HttpStatus status,
            String mensagem) {

        return new ResponseStatusException(status, mensagem);
    }

    public record ConteudoFoto(
            String tipo,
            Resource recurso
    ) {
    }
}
