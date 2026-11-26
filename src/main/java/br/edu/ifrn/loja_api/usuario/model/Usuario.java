package br.edu.ifrn.loja_api.usuario.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Locale;

@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @Column(name = "senha_hash", nullable = false, length = 255)
    private String senhaHash;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private Perfil perfil;

    @Column(nullable = false)
    private boolean ativo = true;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    protected Usuario() {
    }

    public static Usuario novoCliente(
            String nome, String email, String senhaHash) {

        Usuario usuario = new Usuario();

        usuario.nome = nome.strip();
        usuario.email = email.strip().toLowerCase(Locale.ROOT);
        usuario.senhaHash = senhaHash;
        usuario.perfil = Perfil.CLIENTE;

        return usuario;
    }

    public static Usuario novoAdministrador(
            String nome, String email, String senhaHash) {

        Usuario usuario = novoCliente(nome, email, senhaHash);
        usuario.perfil = Perfil.ADMIN;

        return usuario;
    }

    public void atualizar(
            String nome,
            String email,
            Perfil perfil,
            boolean ativo,
            String senhaHash) {
        this.nome = nome.strip();
        this.email = email.strip().toLowerCase(Locale.ROOT);
        this.perfil = perfil;
        this.ativo = ativo;

        if (senhaHash != null) {
            this.senhaHash = senhaHash;
        }
    }

    @PrePersist
    private void definirDataCriacao() {
        if (criadoEm == null) {
            criadoEm = LocalDateTime.now(ZoneOffset.UTC);
        }
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getEmail() {
        return email;
    }

    public String getSenhaHash() {
        return senhaHash;
    }

    public Perfil getPerfil() {
        return perfil;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }
}
