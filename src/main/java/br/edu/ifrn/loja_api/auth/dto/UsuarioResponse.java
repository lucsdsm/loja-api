package br.edu.ifrn.loja_api.auth.dto;

import br.edu.ifrn.loja_api.usuario.model.Perfil;
import br.edu.ifrn.loja_api.usuario.model.Usuario;

public record UsuarioResponse(
        Long id,
        String nome,
        String email,
        Perfil perfil,
        boolean ativo
) {

    public static UsuarioResponse de(Usuario usuario) {
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                usuario.getPerfil(),
                usuario.isAtivo()
        );
    }
}
