package br.edu.ifrn.loja_api.veiculo.storage;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Iterator;
import java.util.UUID;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

/** Guarda as fotos fora do banco e valida o conteúdo antes de gravá-las. */
@Component
public class ArmazenamentoFotos {

    private static final long LIMITE_BYTES = 5L * 1024 * 1024;
    private static final long LIMITE_PIXELS = 20_000_000L;

    private final Path pasta;

    public ArmazenamentoFotos(
            @Value("${app.upload.dir:./uploads/veiculos}")
            String diretorio) {

        pasta = Path.of(diretorio).toAbsolutePath().normalize();

        try {
            Files.createDirectories(pasta);
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Nao foi possivel criar a pasta de fotografias.",
                    exception
            );
        }
    }

    public ArquivoSalvo salvar(MultipartFile arquivo) {
        if (arquivo.isEmpty()) {
            throw erro(
                    HttpStatus.BAD_REQUEST,
                    "Selecione uma fotografia."
            );
        }

        if (arquivo.getSize() > LIMITE_BYTES) {
            throw erro(
                    HttpStatus.PAYLOAD_TOO_LARGE,
                    "A fotografia deve ter no maximo 5 MB."
            );
        }

        byte[] bytes;

        try {
            bytes = arquivo.getBytes();
        } catch (IOException exception) {
            throw erro(
                    HttpStatus.BAD_REQUEST,
                    "Nao foi possivel ler o arquivo enviado."
            );
        }

        String tipo = validarImagem(bytes);
        String extensao = switch (tipo) {
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            default -> ".jpg";
        };

        String nome = UUID.randomUUID() + extensao;
        Path destino = resolver(nome);

        try {
            Files.write(
                    destino,
                    bytes,
                    StandardOpenOption.CREATE_NEW,
                    StandardOpenOption.WRITE
            );
        } catch (IOException exception) {
            try {
                Files.deleteIfExists(destino);
            } catch (IOException limpezaException) {
                exception.addSuppressed(limpezaException);
            }

            throw new IllegalStateException(
                    "Nao foi possivel armazenar a fotografia.",
                    exception
            );
        }

        return new ArquivoSalvo(nome, tipo, bytes.length);
    }

    public Resource carregar(String nome) {
        Path caminho = resolver(nome);

        if (!Files.isRegularFile(caminho) || !Files.isReadable(caminho)) {
            throw erro(
                    HttpStatus.NOT_FOUND,
                    "Arquivo da fotografia nao encontrado."
            );
        }

        try {
            return new UrlResource(caminho.toUri());
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Nao foi possivel carregar a fotografia.",
                    exception
            );
        }
    }

    public void excluir(String nome) {
        try {
            Files.deleteIfExists(resolver(nome));
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Nao foi possivel excluir o arquivo " + nome,
                    exception
            );
        }
    }

    private Path resolver(String nome) {
        if (nome == null
                || !nome.matches(
                        "[0-9a-fA-F-]{36}\\.(jpg|png|webp)"
                )) {
            throw new IllegalStateException(
                    "Nome de arquivo armazenado invalido."
            );
        }

        Path caminho = pasta.resolve(nome).normalize();

        // Confere o caminho final para impedir acesso a arquivos fora da pasta de fotos.
        if (!caminho.getParent().equals(pasta)) {
            throw new IllegalStateException(
                    "Caminho de arquivo invalido."
            );
        }

        return caminho;
    }

    private String validarImagem(byte[] bytes) {
        try (ImageInputStream entrada =
                     ImageIO.createImageInputStream(
                             new ByteArrayInputStream(bytes))) {

            if (entrada == null) {
                throw erro(HttpStatus.BAD_REQUEST, "Imagem invalida.");
            }

            Iterator<ImageReader> leitores =
                    ImageIO.getImageReaders(entrada);

            if (!leitores.hasNext()) {
                throw erro(
                        HttpStatus.BAD_REQUEST,
                        "Envie uma imagem JPEG, PNG ou WebP."
                );
            }

            ImageReader leitor = leitores.next();

            try {
                leitor.setInput(entrada);

                String formato = leitor.getFormatName();
                String tipo;

                if ("JPEG".equalsIgnoreCase(formato)
                        || "JPG".equalsIgnoreCase(formato)) {
                    tipo = "image/jpeg";
                } else if ("PNG".equalsIgnoreCase(formato)) {
                    tipo = "image/png";
                } else if ("WEBP".equalsIgnoreCase(formato)) {
                    tipo = "image/webp";
                } else {
                    throw erro(
                            HttpStatus.BAD_REQUEST,
                            "Somente JPEG, PNG e WebP sao permitidos."
                    );
                }

                int largura = leitor.getWidth(0);
                int altura = leitor.getHeight(0);

                // Evita decodificar imagens com dimensões excessivas.
                if (largura <= 0
                        || altura <= 0
                        || (long) largura * altura > LIMITE_PIXELS) {
                    throw erro(
                            HttpStatus.BAD_REQUEST,
                            "Imagem com dimensoes nao permitidas."
                    );
                }

                if (leitor.read(0) == null) {
                    throw erro(
                            HttpStatus.BAD_REQUEST,
                            "Imagem invalida."
                    );
                }

                return tipo;
            } finally {
                leitor.dispose();
            }

        } catch (IOException | IllegalArgumentException exception) {
            throw erro(
                    HttpStatus.BAD_REQUEST,
                    "Imagem invalida ou corrompida."
            );
        }
    }

    private ResponseStatusException erro(
            HttpStatus status,
            String mensagem) {

        return new ResponseStatusException(status, mensagem);
    }

    public record ArquivoSalvo(
            String nome,
            String tipo,
            long tamanho
    ) {
    }
}
