package br.edu.ifrn.loja_api.veiculo.controller;

import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.edu.ifrn.loja_api.veiculo.dto.VeiculoResponse;
import br.edu.ifrn.loja_api.veiculo.service.VeiculoService;

@RestController
@RequestMapping("/api/admin/veiculos")
public class AdminVeiculoController {
    private final VeiculoService service;

    public AdminVeiculoController(VeiculoService service) {
        this.service = service;
    }

    @GetMapping
    public Page<VeiculoResponse> listar(@RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "10") int tamanho) {
        return service.listarTodos(pagina, tamanho);
    }
}
