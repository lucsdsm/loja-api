package br.edu.ifrn.loja_api.veiculo.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "fotografias_veiculo")
public class FotografiaVeiculo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "veiculo_id", nullable = false)
    Veiculo veiculo;

    @Column(
            name = "nome_armazenado",
            nullable = false,
            unique = true,
            length = 255
    )
    String nomeArmazenado;

    @Column(name = "tipo_conteudo", nullable = false, length = 100)
    String tipoConteudo;

    @Column(name = "tamanho_bytes", nullable = false)
    Long tamanhoBytes;

    @Column(nullable = false)
    boolean principal;

    @Column(name = "criado_em", nullable = false, updatable = false)
    LocalDateTime criadoEm;

    public FotografiaVeiculo() {
    }

    @PrePersist
    void antesDeInserir() {
        criadoEm = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Veiculo getVeiculo() {
        return veiculo;
    }

    public void setVeiculo(Veiculo veiculo) {
        this.veiculo = veiculo;
    }

    public String getNomeArmazenado() {
        return nomeArmazenado;
    }

    public void setNomeArmazenado(String nomeArmazenado) {
        this.nomeArmazenado = nomeArmazenado;
    }

    public String getTipoConteudo() {
        return tipoConteudo;
    }

    public void setTipoConteudo(String tipoConteudo) {
        this.tipoConteudo = tipoConteudo;
    }

    public Long getTamanhoBytes() {
        return tamanhoBytes;
    }

    public void setTamanhoBytes(Long tamanhoBytes) {
        this.tamanhoBytes = tamanhoBytes;
    }

    public boolean isPrincipal() {
        return principal;
    }

    public void setPrincipal(boolean principal) {
        this.principal = principal;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }
}