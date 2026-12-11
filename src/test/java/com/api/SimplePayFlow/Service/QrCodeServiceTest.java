package com.api.SimplePayFlow.Service;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.Base64;
import java.util.List;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;

class QrCodeServiceTest {

    private static final String PREFIXO = "data:image/png;base64,";

    private final QrCodeService qrCodeService = new QrCodeService();

    private String gerarBrCode(String chave) {
        return BrCodeService.builder()
                .pixKey(chave)
                .merchantName("Padaria do Zé")
                .merchantCity("São Luís")
                .amount("25.90")
                .txid("PEDIDO123")
                .build();
    }

    // Converte o data URI de volta em imagem
    private BufferedImage paraImagem(String dataUri) throws Exception {
        String base64 = dataUri.substring(PREFIXO.length());
        byte[] bytes = Base64.getDecoder().decode(base64);
        return ImageIO.read(new ByteArrayInputStream(bytes));
    }

    // Lê o texto que está dentro do QR code
    private String lerQrCode(BufferedImage imagem) throws Exception {
        BinaryBitmap bitmap = new BinaryBitmap(
                new HybridBinarizer(new BufferedImageLuminanceSource(imagem)));
        return new QRCodeReader().decode(bitmap).getText();
    }

    @Test
    void generate_retornaDataUriPng() throws Exception {
        String dataUri = qrCodeService.generate(gerarBrCode("email@teste.com"));
        assertTrue(dataUri.startsWith(PREFIXO));
    }

    @Test
    void generate_imagemTem300x300() throws Exception {
        BufferedImage imagem = paraImagem(qrCodeService.generate(gerarBrCode("email@teste.com")));

        assertEquals(300, imagem.getWidth());
        assertEquals(300, imagem.getHeight());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "email@teste.com",
            "12345678909",
            "+5598999999999",
            "123e4567-e89b-12d3-a456-426614174000"
    })
    void generate_qrContemExatamenteOCopiaECola(String chave) throws Exception {
        String codigo = gerarBrCode(chave);

        String lido = lerQrCode(paraImagem(qrCodeService.generate(codigo)));

        assertEquals(codigo, lido);
    }

    @Test
    void generate_qrLidoEUmBrCodeValido() throws Exception {
        String codigo = gerarBrCode("email@teste.com");

        String lido = lerQrCode(paraImagem(qrCodeService.generate(codigo)));
        List<String> erros = BrCodeParser.validate(lido);

        assertTrue(erros.isEmpty(), () -> "Erros: " + erros);
    }
}