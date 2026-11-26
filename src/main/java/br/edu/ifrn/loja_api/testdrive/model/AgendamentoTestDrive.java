package br.edu.ifrn.loja_api.testdrive.model;

import java.time.LocalDateTime;

import br.edu.ifrn.loja_api.usuario.model.Usuario;
import br.edu.ifrn.loja_api.veiculo.model.Veiculo;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "agendamentos_test_drive")
public class AgendamentoTestDrive {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "veiculo_id", nullable = false)
    private Veiculo veiculo;

    private LocalDateTime inicio;
    private LocalDateTime fim;

    protected AgendamentoTestDrive() {}

    public AgendamentoTestDrive(Usuario usuario, Veiculo veiculo, LocalDateTime inicio, LocalDateTime fim) {
        this.usuario = usuario;
        this.veiculo = veiculo;
        this.inicio = inicio;
        this.fim = fim;
    }

    public Long getId() { return id; }
    public Usuario getUsuario() { return usuario; }
    public Veiculo getVeiculo() { return veiculo; }
    public LocalDateTime getInicio() { return inicio; }
    public LocalDateTime getFim() { return fim; }
}
