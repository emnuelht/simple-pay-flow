package com.api.SimplePayFlow.Service;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class BrCodeServiceTest {

    private static final String CODIGO_EXEMPLO =
            "00020101021226370014br.gov.bcb.pix0115email@teste.com"
            + "520400005303986540525.905802BR5912LOJA EXEMPLO6008SAO LUIS"
            + "62070503***63048BB9";

    // Builder novo a cada teste, com os dados do exemplo
    private BrCodeService.Builder exemplo() {
        return BrCodeService.builder()
                .pixKey("email@teste.com")
                .merchantName("LOJA EXEMPLO")
                .merchantCity("SAO LUIS")
                .amount("25.90");
    }

    // ---------- crc16 ----------

    @Test
    void crc16_vetorDeReferencia() {
        assertEquals("29B1", BrCodeService.crc16("123456789"));
    }

    // ---------- field ----------

    @Test
    void field_montaIdTamanhoValor() {
        assertEquals("5912LOJA EXEMPLO", BrCodeService.field("59", "LOJA EXEMPLO"));
        assertEquals("000201", BrCodeService.field("00", "01"));
    }

    @Test
    void field_rejeitaTagInvalida() {
        assertThrows(IllegalArgumentException.class, () -> BrCodeService.field("5", "X"));
    }

    @Test
    void field_rejeitaValorMaiorQue99() {
        assertThrows(IllegalArgumentException.class,
                () -> BrCodeService.field("59", "A".repeat(100)));
    }

    // ---------- build ----------

    @Test
    void build_geraCodigoEsperado() {
        assertEquals(CODIGO_EXEMPLO, exemplo().build());
    }

    @Test
    void build_crcFinalConfereComORestante() {
        String codigo = exemplo().build();
        String semCrc = codigo.substring(0, codigo.length() - 4);
        String crc = codigo.substring(codigo.length() - 4);

        assertTrue(semCrc.endsWith("6304"));
        assertEquals(BrCodeService.crc16(semCrc), crc);
    }

    // ---------- nome e cidade (sanitize) ----------

    @Test
    void build_removeAcentosEspacosEConverteParaMaiusculas() {
        String codigo = exemplo()
                .merchantName("  Loja Exemplo  ")
                .merchantCity("São Luís")
                .build();

        assertEquals(CODIGO_EXEMPLO, codigo);
    }

    @Test
    void build_aceitaNomeNoLimiteDe25() {
        assertDoesNotThrow(() -> exemplo().merchantName("A".repeat(25)).build());
    }

    @Test
    void build_rejeitaNomeAcimaDe25() {
        assertThrows(IllegalArgumentException.class,
                () -> exemplo().merchantName("A".repeat(26)).build());
    }

    @Test
    void build_rejeitaCidadeAcimaDe15() {
        assertThrows(IllegalArgumentException.class,
                () -> exemplo().merchantCity("A".repeat(16)).build());
    }

    @Test
    void build_rejeitaNomeVazioOuNulo() {
        assertThrows(IllegalArgumentException.class, () -> exemplo().merchantName("   ").build());
        assertThrows(IllegalArgumentException.class, () -> exemplo().merchantName(null).build());
    }

    // ---------- txid ----------

    @Test
    void build_usaTxidPadraoQuandoNaoInformado() {
        assertTrue(exemplo().build().contains("62070503***"));
    }

    @Test
    void build_incluiTxidInformado() {
        String codigo = exemplo().txid("PEDIDO123").build();
        assertTrue(codigo.contains("62130509PEDIDO123"));
    }

    @Test
    void txid_aceitaNoLimiteDe25() {
        assertDoesNotThrow(() -> exemplo().txid("A".repeat(25)));
    }

    @Test
    void txid_rejeitaAcimaDe25() {
        assertThrows(IllegalArgumentException.class, () -> exemplo().txid("A".repeat(26)));
    }

    @ParameterizedTest
    @ValueSource(strings = { "", "pedido-123", "pedido 123", "pedidoçã" })
    void txid_rejeitaCaracteresInvalidos(String txid) {
        assertThrows(IllegalArgumentException.class, () -> exemplo().txid(txid));
    }
}
