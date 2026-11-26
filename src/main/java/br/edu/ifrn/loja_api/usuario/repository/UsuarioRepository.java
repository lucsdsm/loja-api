package br.edu.ifrn.loja_api.usuario.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import br.edu.ifrn.loja_api.usuario.model.Usuario;

import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);
}
