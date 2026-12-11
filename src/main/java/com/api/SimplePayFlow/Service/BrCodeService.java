package com.api.SimplePayFlow.Service;

import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.Locale;

public class BrCodeService {

    // Limites definidos pelo Manual do BR Code
    public static final int MERCHANT_NAME_MAX_LENGTH = 25;
    public static final int MERCHANT_CITY_MAX_LENGTH = 15;
    public static final int TXID_MAX_LENGTH = 25;

    // txid padrão quando nenhum identificador é informado
    public static final String TXID_DEFAULT = "***";

    // Payload Format Indicator
    public static final String PAYLOAD_FORMAT_INDICATOR = "00";

    // Point of Initiation Method
    public static final String POINT_OF_INITIATION_METHOD = "01";

    // Merchant Account Information
    public static final String MERCHANT_ACCOUNT_INFORMATION = "26";

    // Merchant Category Code
    public static final String MERCHANT_CATEGORY_CODE = "52";

    // Transaction Currency
    public static final String TRANSACTION_CURRENCY = "53";

    // Transaction Amount
    public static final String TRANSACTION_AMOUNT = "54";

    // Tip or Convenience Indicator
    public static final String TIP_OR_CONVENIENCE_INDICATOR = "55";

    // Country Code
    public static final String COUNTRY_CODE = "58";

    // Merchant Name
    public static final String MERCHANT_NAME = "59";

    // Merchant City
    public static final String MERCHANT_CITY = "60";

    // Postal Code
    public static final String POSTAL_CODE = "61";

    // Additional Data Field Template
    public static final String ADDITIONAL_DATA_FIELD_TEMPLATE = "62";

    // CRC16
    public static final String CRC16 = "63";

    // Merchant Account Information - subfields
    public static final String GUI = "00";
    public static final String PIX_KEY = "01";
    public static final String DESCRIPTION = "02";

    // Additional Data Field Template - subfields
    public static final String BILL_NUMBER = "01";
    public static final String MOBILE_NUMBER = "02";
    public static final String STORE_LABEL = "03";
    public static final String LOYALTY_NUMBER = "04";
    public static final String REFERENCE_LABEL = "05";
    public static final String CUSTOMER_LABEL = "06";
    public static final String TERMINAL_LABEL = "07";
    public static final String PURPOSE_OF_TRANSACTION = "08";
    public static final String ADDITIONAL_CONSUMER_DATA_REQUEST = "09";

    public static String crc16(String payload) {
        int crc = 0xFFFF;
        for (byte b : payload.getBytes(StandardCharsets.UTF_8)) {
            crc ^= (b & 0xFF) << 8;
            for (int i = 0; i < 8; i++) {
                if ((crc & 0x8000) != 0)
                    crc = (crc << 1) ^ 0x1021;
                else
                    crc = crc << 1;
                crc &= 0xFFFF;
            }
        }
        return String.format("%04X", crc);
    }

    private static String sanitize(String text, int maxLength, String fieldName) {
        if (text == null || text.isBlank())
            throw new IllegalArgumentException(fieldName + " é obrigatório");

        String clean = Normalizer.normalize(text, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .trim()
                .toUpperCase(Locale.ROOT);

        if (clean.length() > maxLength)
            throw new IllegalArgumentException(
                    fieldName + " deve ter no máximo " + maxLength + " caracteres");

        return clean;
    }

    public static String field(String tag, String valor) {
        if (tag == null || tag.length() != 2)
            throw new IllegalArgumentException("Tag inválida");
        if (valor == null || valor.length() > 99)
            throw new IllegalArgumentException("Valor inválido");

        String length = String.format("%02d", valor.length());
        return tag + length + valor;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private String pixKey;
        private String merchantName;
        private String merchantCity;
        private String amount;
        private String txid = TXID_DEFAULT;

        public Builder pixKey(String pixKey) {
            this.pixKey = pixKey;
            return this;
        }

        public Builder merchantName(String merchantName) {
            this.merchantName = merchantName;
            return this;
        }

        public Builder merchantCity(String merchantCity) {
            this.merchantCity = merchantCity;
            return this;
        }

        public Builder amount(String amount) {
            this.amount = amount;
            return this;
        }

        public Builder txid(String txid) {
            if (txid == null || !txid.matches("[A-Za-z0-9]{1," + TXID_MAX_LENGTH + "}"))
                throw new IllegalArgumentException("txid deve ter de 1 a 25 letras ou números");
            this.txid = txid;
            return this;
        }

        public String build() {
            String name = sanitize(merchantName, MERCHANT_NAME_MAX_LENGTH, "Nome");
            String city = sanitize(merchantCity, MERCHANT_CITY_MAX_LENGTH, "Cidade");

            String merchantAccount = field(GUI, "br.gov.bcb.pix")
                    + field(PIX_KEY, pixKey);

            String additionalData = field(REFERENCE_LABEL, txid);

            String payload = field(PAYLOAD_FORMAT_INDICATOR, "01")
                    + field(POINT_OF_INITIATION_METHOD, "12")
                    + field(MERCHANT_ACCOUNT_INFORMATION, merchantAccount)
                    + field(MERCHANT_CATEGORY_CODE, "0000")
                    + field(TRANSACTION_CURRENCY, "986")
                    + field(TRANSACTION_AMOUNT, amount)
                    + field(COUNTRY_CODE, "BR")
                    + field(MERCHANT_NAME, name)
                    + field(MERCHANT_CITY, city)
                    + field(ADDITIONAL_DATA_FIELD_TEMPLATE, additionalData)
                    + CRC16 + "04";

            return payload + crc16(payload);
        }

    }
}
