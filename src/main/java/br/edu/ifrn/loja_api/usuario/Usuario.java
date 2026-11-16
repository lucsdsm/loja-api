package main.java.br.edu.ifrn.loja_api.usuario;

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
import java.util.Objects;

@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nome", nullable = false, length = 120)
    private String nome;

    @Column(
            name = "email",
            nullable = false,
            unique = true,
            length = 254
    )
    private String email;

    @Column(name = "senha_hash", nullable = false, length = 255)
    private String senhaHash;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "perfil", nullable = false, length = 20)
    private Perfil perfil;

    @Column(name = "ativo", nullable = false)
    private boolean ativo;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    protected Usuario() {
    }

    private Usuario(
            String nome,
            String email,
            String senhaHash,
            Perfil perfil
    ) {
        this.nome = Objects.requireNonNull(nome).strip();

        this.email = Objects.requireNonNull(email)
                .strip()
                .toLowerCase(Locale.ROOT);

        this.senhaHash = Objects.requireNonNull(senhaHash);
        this.perfil = Objects.requireNonNull(perfil);
        this.ativo = true;
    }

    public static Usuario novoCliente(
            String nome,
            String email,
            String senhaHash
    ) {
        return new Usuario(
                nome,
                email,
                senhaHash,
                Perfil.CLIENTE
        );
    }

    public static Usuario novoAdministrador(
            String nome,
            String email,
            String senhaHash
    ) {
        return new Usuario(
                nome,
                email,
                senhaHash,
                Perfil.ADMIN
        );
    }

    @PrePersist
    private void antesDePersistir() {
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