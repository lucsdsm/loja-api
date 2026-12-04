package br.edu.ifrn.loja_api.veiculo.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import br.edu.ifrn.loja_api.veiculo.dto.VeiculoRequest;

@Entity
@Table(name = "veiculos")
public class Veiculo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(nullable = false, length = 80)
    String marca;

    @Column(nullable = false, length = 120)
    String modelo;

    @Column(name = "ano_fabricacao", nullable = false)
    Short anoFabricacao;

    @Column(name = "ano_modelo", nullable = false)
    Short anoModelo;

    @Column(nullable = false, length = 50)
    String cor;

    @Column(nullable = false)
    Integer quilometragem;

    @Column(nullable = false, length = 30)
    String combustivel;

    @Column(nullable = false, length = 30)
    String transmissao;

    @Column(nullable = false, precision = 15, scale = 2)
    BigDecimal preco;

    @Column(nullable = false, columnDefinition = "TEXT")
    String descricao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    SituacaoVeiculo situacao;

    @Column(name = "criado_em", nullable = false, updatable = false)
    LocalDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    LocalDateTime atualizadoEm;

    public Veiculo() {
    }

    public void atualizar(VeiculoRequest dados) {
        marca = dados.marca().trim();
        modelo = dados.modelo().trim();
        anoFabricacao = dados.anoFabricacao();
        anoModelo = dados.anoModelo();
        cor = dados.cor().trim();
        quilometragem = dados.quilometragem();
        combustivel = dados.combustivel().trim();
        transmissao = dados.transmissao().trim();
        preco = dados.preco();
        descricao = dados.descricao().trim();
        situacao = dados.situacao();
    }

    public Long getId() {
        return id;
    }

    public String getMarca() {
        return marca;
    }

    public String getModelo() {
        return modelo;
    }

    public Short getAnoFabricacao() {
        return anoFabricacao;
    }

    public Short getAnoModelo() {
        return anoModelo;
    }

    public String getCor() {
        return cor;
    }

    public Integer getQuilometragem() {
        return quilometragem;
    }

    public String getCombustivel() {
        return combustivel;
    }

    public String getTransmissao() {
        return transmissao;
    }

    public BigDecimal getPreco() {
        return preco;
    }

    public String getDescricao() {
        return descricao;
    }

    public SituacaoVeiculo getSituacao() {
        return situacao;
    }

    public void desativar() {
        situacao = SituacaoVeiculo.INATIVO;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public LocalDateTime getAtualizadoEm() {
        return atualizadoEm;
    }

    @PrePersist
    void antesDeInserir() {
        LocalDateTime agora = LocalDateTime.now();
        criadoEm = agora;
        atualizadoEm = agora;
    }

    @PreUpdate
    void antesDeAtualizar() {
        atualizadoEm = LocalDateTime.now();
    }
}
