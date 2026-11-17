package br.edu.ifrn.loja_api.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("dev")
public class AdminDevInitializer implements ApplicationRunner {

    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String senha;

    public AdminDevInitializer(
            JdbcTemplate jdbc,
            PasswordEncoder passwordEncoder,
            @Value("${app.dev.admin.email:admin@loja.local}")
            String email,
            @Value("${app.dev.admin.senha:admin}")
            String senha) {

        this.jdbc = jdbc;
        this.passwordEncoder = passwordEncoder;
        this.email = email;
        this.senha = senha;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Integer quantidade = jdbc.queryForObject(
                "SELECT COUNT(*) FROM usuarios WHERE email = ?",
                Integer.class,
                email
        );

        if (quantidade != null && quantidade > 0) {
            return;
        }

        jdbc.update(
                """
                INSERT INTO usuarios
                    (nome, email, senha_hash, perfil, ativo)
                VALUES (?, ?, ?, ?, ?)
                """,
                "Administrador de Desenvolvimento",
                email,
                passwordEncoder.encode(senha),
                "ADMIN",
                true
        );
    }
}