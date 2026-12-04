package br.edu.ifrn.loja_api.unitarios.veiculo.storage;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import br.edu.ifrn.loja_api.veiculo.storage.ArmazenamentoFotos;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ArmazenamentoFotosTest {
    @TempDir Path pasta;

    @Test
    void armazenaImagemRealPeloConteudoERecuperaOsMesmosBytes() throws Exception {
        var armazenamento = new ArmazenamentoFotos(pasta.toString());
        var saida = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "png", saida);
        byte[] conteudo = saida.toByteArray();
        var arquivo = new MockMultipartFile("arquivo", "arquivo.jpg", "image/jpeg", conteudo);

        var salvo = armazenamento.salvar(arquivo);

        assertEquals("image/png", salvo.tipo());
        assertTrue(salvo.nome().endsWith(".png"));
        assertEquals(conteudo.length, salvo.tamanho());
        assertArrayEquals(conteudo, armazenamento.carregar(salvo.nome()).getContentAsByteArray());
        armazenamento.excluir(salvo.nome());
        assertFalse(Files.exists(pasta.resolve(salvo.nome())));
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ResponseStatusException.class,
                () -> armazenamento.carregar(salvo.nome())).getStatusCode());
    }

    @Test
    void rejeitaArquivosVaziosGrandesIncompativeisECorrompidos() throws Exception {
        var armazenamento = new ArmazenamentoFotos(pasta.toString());
        var vazio = new MockMultipartFile("arquivo", "vazio.png", "image/png", new byte[0]);
        var grande = new MockMultipartFile("arquivo", "grande.jpg", "image/jpeg", new byte[5 * 1024 * 1024 + 1]);
        var texto = new MockMultipartFile("arquivo", "falso.png", "image/png", "não é imagem".getBytes());
        var gifBytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "gif", gifBytes);
        var gif = new MockMultipartFile("arquivo", "foto.gif", "image/gif", gifBytes.toByteArray());
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class, () -> armazenamento.salvar(vazio)).getStatusCode());
        assertEquals(HttpStatus.PAYLOAD_TOO_LARGE, assertThrows(ResponseStatusException.class, () -> armazenamento.salvar(grande)).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class, () -> armazenamento.salvar(texto)).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class, () -> armazenamento.salvar(gif)).getStatusCode());
        try (var arquivos = Files.list(pasta)) { assertEquals(0, arquivos.count()); }
    }

    @Test
    void rejeitaCaminhoArbitrarioEFalhaDeLeituraDoUpload() throws Exception {
        var armazenamento = new ArmazenamentoFotos(pasta.toString());
        assertThrows(IllegalStateException.class, () -> armazenamento.carregar("../../segredo.png"));
        assertThrows(IllegalStateException.class, () -> armazenamento.excluir("../foto.jpg"));
        MultipartFile arquivo = mock(MultipartFile.class);
        when(arquivo.getBytes()).thenThrow(new IOException("falha"));
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class,
                () -> armazenamento.salvar(arquivo)).getStatusCode());
    }
}
