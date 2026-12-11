package com.api.SimplePayFlow.Service;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BrCodeParserTest {

    private static final String CODIGO_VALIDO = BrCodeService.builder()
            .pixKey("email@teste.com")
            .merchantName("LOJA EXEMPLO")
            .merchantCity("SAO LUIS")
            .amount("25.90")
            .build();

    private String alterar(String de, String para) {
        String semCrc = CODIGO_VALIDO.substring(0, CODIGO_VALIDO.length() - 4).replace(de, para);
        return semCrc + BrCodeService.crc16(semCrc);
    }

    // ---------- parse ----------

    @Test
    void parse_separaOsCampos() {
        Map<String, String> campos = BrCodeParser.parse(CODIGO_VALIDO);

        assertEquals("01", campos.get("00"));
        assertEquals("25.90", campos.get("54"));
        assertEquals("LOJA EXEMPLO", campos.get("59"));
        assertEquals("8BB9", campos.get("63"));
    }

    @Test
    void parse_lerCamposDeDentro() {
        Map<String, String> campos = BrCodeParser.parse(CODIGO_VALIDO);

        Map<String, String> conta = BrCodeParser.parse(campos.get("26"));
        assertEquals("br.gov.bcb.pix", conta.get("00"));
        assertEquals("email@teste.com", conta.get("01"));

        Map<String, String> adicionais = BrCodeParser.parse(campos.get("62"));
        assertEquals("***", adicionais.get("05"));
    }

    @Test
    void parse_rejeitaCodigoCortado() {
        assertThrows(IllegalArgumentException.class,
                () -> BrCodeParser.parse(CODIGO_VALIDO.substring(0, 40)));
    }

    @Test
    void parse_rejeitaCampoIncompleto() {
        assertThrows(IllegalArgumentException.class, () -> BrCodeParser.parse("00020100"));
    }

    @Test
    void parse_rejeitaTamanhoQueNaoENumero() {
        assertThrows(IllegalArgumentException.class, () -> BrCodeParser.parse("00AB01"));
    }

    @Test
    void parse_rejeitaCampoRepetido() {
        assertThrows(IllegalArgumentException.class, () -> BrCodeParser.parse("000201000201"));
    }

    // ---------- validate: válidos ----------

    @Test
    void validate_aceitaCodigoGerado() {
        List<String> erros = BrCodeParser.validate(CODIGO_VALIDO);
        assertTrue(erros.isEmpty(), () -> "Erros: " + erros);
    }

    // ---------- validate: estrutura ----------

    @Test
    void validate_rejeitaCodigoVazioOuNulo() {
        assertEquals(List.of("Código vazio"), BrCodeParser.validate(""));
        assertEquals(List.of("Código vazio"), BrCodeParser.validate(null));
    }

    @Test
    void validate_detectaValorAlteradoPeloCrc() {
        List<String> erros = BrCodeParser.validate(CODIGO_VALIDO.replace("25.90", "95.90"));

        assertEquals(1, erros.size());
        assertTrue(erros.getFirst().startsWith("CRC inválido"));
    }

    @Test
    void validate_detectaFaltaDoCampo63() {
        String semCampo63 = CODIGO_VALIDO.substring(0, CODIGO_VALIDO.length() - 8);
        List<String> erros = BrCodeParser.validate(semCampo63);

        assertTrue(erros.contains("O último campo deve ser o 63"));
        assertTrue(erros.contains("Campo obrigatório ausente: 63"));
    }

    // ---------- validate: conteúdo (CRC correto, valor errado) ----------

    @Test
    void validate_rejeitaMoedaDiferenteDeReal() {
        assertEquals(List.of("Campo 53 deve ser 986"),
                BrCodeParser.validate(alterar("5303986", "5303840")));
    }

    @Test
    void validate_rejeitaValorComVirgula() {
        assertEquals(List.of("Campo 54 com formato inválido"),
                BrCodeParser.validate(alterar("540525.90", "540525,90")));
    }

    @Test
    void validate_rejeitaMetodoDeIniciacaoInvalido() {
        assertEquals(List.of("Campo 01 com formato inválido"),
                BrCodeParser.validate(alterar("010212", "010213")));
    }

    @Test
    void validate_rejeitaGuiDiferenteDePix() {
        assertEquals(List.of("Campo 26: GUI deve ser br.gov.bcb.pix"),
                BrCodeParser.validate(alterar("br.gov.bcb.pix", "br.gov.bcb.xyz")));
    }

    // ---------- ida e volta (item 3) ----------

    @ParameterizedTest
    @CsvSource({
            "LOJA EXEMPLO,        SAO LUIS, 25.90,   email@teste.com,                      LOJA EXEMPLO,        SAO LUIS",
            "Padaria do Zé,       Arari,    0.01,    12345678909,                          PADARIA DO ZE,       ARARI",
            "Mercadinho São João, Vitória,  1500.00, +5598999999999,                       MERCADINHO SAO JOAO, VITORIA",
            "Loja X,              Recife,   9.99,    123e4567-e89b-12d3-a456-426614174000, LOJA X,              RECIFE"
    })
    void idaEVolta_geraEleLeOMesmoConteudo(String nome, String cidade, String valor, String chave,
                                            String nomeEsperado, String cidadeEsperada) {
        String codigo = BrCodeService.builder()
                .pixKey(chave)
                .merchantName(nome)
                .merchantCity(cidade)
                .amount(valor)
                .txid("PEDIDO123")
                .build();

        List<String> erros = BrCodeParser.validate(codigo);
        assertTrue(erros.isEmpty(), () -> "Erros: " + erros);

        Map<String, String> campos = BrCodeParser.parse(codigo);
        assertEquals(nomeEsperado, campos.get("59"));
        assertEquals(cidadeEsperada, campos.get("60"));
        assertEquals(valor, campos.get("54"));
        assertEquals(chave, BrCodeParser.parse(campos.get("26")).get("01"));
        assertEquals("PEDIDO123", BrCodeParser.parse(campos.get("62")).get("05"));
    }
}