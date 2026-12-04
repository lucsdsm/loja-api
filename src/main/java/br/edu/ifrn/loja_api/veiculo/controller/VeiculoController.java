package br.edu.ifrn.loja_api.veiculo.controller;

import java.net.URI;
import java.math.BigDecimal;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import br.edu.ifrn.loja_api.auditoria.AuditoriaFiltro;

import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import br.edu.ifrn.loja_api.veiculo.dto.FotografiaResponse;
import br.edu.ifrn.loja_api.veiculo.dto.VeiculoRequest;
import br.edu.ifrn.loja_api.veiculo.dto.VeiculoResponse;
import br.edu.ifrn.loja_api.veiculo.service.VeiculoService;

@RestController
@RequestMapping("/api/veiculos")
public class VeiculoController {

    private final VeiculoService service;

    public VeiculoController(VeiculoService service) {
        this.service = service;
    }

    @GetMapping
    public Page<VeiculoResponse> listar(
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "10") int tamanho,
            @RequestParam(required = false) String busca,
            @RequestParam(required = false) BigDecimal precoMin,
            @RequestParam(required = false) BigDecimal precoMax,
            @RequestParam(required = false) Integer anoMin,
            @RequestParam(required = false) Integer anoMax) {

        return service.listar(pagina, tamanho, busca, precoMin, precoMax, anoMin, anoMax);
    }

    @GetMapping("/{id}")
    public VeiculoResponse consultar(
            @PathVariable Long id) {

        return service.consultar(id);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<VeiculoResponse> cadastrar(
            @Valid @RequestPart("dados") VeiculoRequest dados,
            @RequestPart("fotos") List<MultipartFile> fotos, HttpServletRequest request) {

        VeiculoResponse resposta = service.cadastrar(dados, fotos);
        request.setAttribute(AuditoriaFiltro.ID_CRIADO, resposta.id());

        return ResponseEntity
                .created(URI.create(
                        "/api/veiculos/" + resposta.id()
                ))
                .body(resposta);
    }

    @PutMapping("/{id}")
    public VeiculoResponse atualizar(
            @PathVariable Long id,
            @Valid @RequestBody VeiculoRequest dados) {

        return service.atualizar(id, dados);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(
            @PathVariable Long id) {

        service.excluir(id);

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{veiculoId}/fotos")
    public List<FotografiaResponse> listarFotos(
            @PathVariable Long veiculoId) {

        return service.listarFotos(veiculoId);
    }

    @PostMapping(
            value = "/{veiculoId}/fotos",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<FotografiaResponse> adicionarFoto(
            @PathVariable Long veiculoId,
            @RequestParam("arquivo") MultipartFile arquivo) {

        FotografiaResponse resposta =
                service.adicionarFoto(veiculoId, arquivo);

        return ResponseEntity
                .created(URI.create(resposta.url()))
                .body(resposta);
    }

    @GetMapping("/{veiculoId}/fotos/{fotoId}")
    public ResponseEntity<Resource> consultarFoto(
            @PathVariable Long veiculoId,
            @PathVariable Long fotoId) {

        VeiculoService.ConteudoFoto foto =
                service.consultarFoto(veiculoId, fotoId);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(foto.tipo()))
                .header("X-Content-Type-Options", "nosniff")
                .body(foto.recurso());
    }

    @PutMapping("/{veiculoId}/fotos/{fotoId}/principal")
    public FotografiaResponse definirPrincipal(
            @PathVariable Long veiculoId,
            @PathVariable Long fotoId) {

        return service.definirPrincipal(veiculoId, fotoId);
    }

    @DeleteMapping("/{veiculoId}/fotos/{fotoId}")
    public ResponseEntity<Void> excluirFoto(
            @PathVariable Long veiculoId,
            @PathVariable Long fotoId) {

        service.excluirFoto(veiculoId, fotoId);

        return ResponseEntity.noContent().build();
    }
}
