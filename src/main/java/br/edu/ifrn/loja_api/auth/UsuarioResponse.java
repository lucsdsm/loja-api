package br.edu.ifrn.loja_api.auth;

import br.edu.ifrn.loja_api.usuario.Perfil;
import br.edu.ifrn.loja_api.usuario.Usuario;

public record UsuarioResponse(
        Long id,
        String nome,
        String email,
        Perfil perfil
) {

    public static UsuarioResponse de(Usuario usuario) {
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                usuario.getPerfil()
        );
    }
}