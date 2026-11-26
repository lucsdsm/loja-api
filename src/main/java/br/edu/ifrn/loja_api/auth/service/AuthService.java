package br.edu.ifrn.loja_api.auth.service;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

import br.edu.ifrn.loja_api.auth.dto.CadastroRequest;
import br.edu.ifrn.loja_api.auth.dto.AtualizacaoUsuarioRequest;
import br.edu.ifrn.loja_api.auth.dto.LoginRequest;
import br.edu.ifrn.loja_api.auth.dto.UsuarioResponse;
import br.edu.ifrn.loja_api.usuario.model.Usuario;
import br.edu.ifrn.loja_api.usuario.repository.UsuarioRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    private final UsuarioRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    public AuthService(
            UsuarioRepository repository,
            PasswordEncoder passwordEncoder,
            TokenService tokenService) {

        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
    }

    public UsuarioResponse cadastrar(CadastroRequest dados) {
        String email = normalizarEmail(dados.email());

        validarTamanhoSenha(dados.senha());

        if (repository.existsByEmail(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "E-mail já cadastrado."
            );
        }

        String senhaHash = passwordEncoder.encode(dados.senha());

        Usuario usuario = Usuario.novoCliente(
                dados.nome(),
                email,
                senhaHash
        );

        try {
            usuario = repository.saveAndFlush(usuario);
        } catch (DataIntegrityViolationException e) {
            if (repository.existsByEmail(email)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "E-mail já cadastrado."
                );
            }

            throw e;
        }

        return UsuarioResponse.de(usuario);
    }

    public List<UsuarioResponse> listarUsuarios() {
        return repository.findAll(Sort.by("id").descending())
                .stream()
                .map(UsuarioResponse::de)
                .toList();
    }

    @Transactional
    public UsuarioResponse atualizarUsuario(
            Long id,
            Long usuarioLogadoId,
            AtualizacaoUsuarioRequest dados) {
        Usuario usuario = buscarUsuario(id);
        String email = normalizarEmail(dados.email());

        if (repository.existsByEmailAndIdNot(email, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "E-mail já cadastrado.");
        }

        if (id.equals(usuarioLogadoId)
                && (!dados.ativo() || dados.perfil() != usuario.getPerfil())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Você não pode alterar seu próprio perfil ou status."
            );
        }

        String novaSenha = dados.senha();
        String senhaHash = null;
        if (novaSenha != null && !novaSenha.isBlank()) {
            validarTamanhoSenha(novaSenha);
            senhaHash = passwordEncoder.encode(novaSenha);
        }

        usuario.atualizar(dados.nome(), email, dados.perfil(), dados.ativo(), senhaHash);
        return UsuarioResponse.de(repository.saveAndFlush(usuario));
    }

    @Transactional
    public void excluirUsuario(Long id, Long usuarioLogadoId) {
        if (id.equals(usuarioLogadoId)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Você não pode excluir sua própria conta."
            );
        }
        repository.delete(buscarUsuario(id));
    }

    public String login(LoginRequest dados) {
        validarTamanhoSenha(dados.senha());

        String email = normalizarEmail(dados.email());

        Usuario usuario = repository.findByEmail(email)
                .orElseThrow(this::credenciaisInvalidas);

        if (!usuario.isAtivo()) {
            throw credenciaisInvalidas();
        }

        if (!passwordEncoder.matches(
                dados.senha(),
                usuario.getSenhaHash())) {

            throw credenciaisInvalidas();
        }

        return tokenService.gerar(usuario);
    }

    public UsuarioResponse consultarUsuario(Long id) {
        Usuario usuario = repository.findById(id)
                .filter(Usuario::isAtivo)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Usuário indisponível."
                ));

        return UsuarioResponse.de(usuario);
    }

    private Usuario buscarUsuario(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Usuário não encontrado."
                ));
    }

    private String normalizarEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    private void validarTamanhoSenha(String senha) {
        int tamanho = senha.getBytes(StandardCharsets.UTF_8).length;

        if (tamanho > 72) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A senha deve ter no máximo 72 bytes em UTF-8."
            );
        }
    }

    private ResponseStatusException credenciaisInvalidas() {
        return new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "E-mail ou senha inválidos."
        );
    }
}
