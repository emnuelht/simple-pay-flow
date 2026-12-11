package com.api.SimplePayFlow.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.api.SimplePayFlow.Service.BrCodeService.*;

public class BrCodeParser {
    private static final List<String> REQUIRED_FIELDS = List.of(
            PAYLOAD_FORMAT_INDICATOR,
            MERCHANT_ACCOUNT_INFORMATION,
            MERCHANT_CATEGORY_CODE,
            TRANSACTION_CURRENCY,
            COUNTRY_CODE,
            MERCHANT_NAME,
            MERCHANT_CITY,
            ADDITIONAL_DATA_FIELD_TEMPLATE,
            CRC16);

    public static Map<String, String> parse(String payload) {
        Map<String, String> fields = new LinkedHashMap<>();
        int i = 0;

        while (i < payload.length()) {
            if (i + 4 > payload.length())
                throw new IllegalArgumentException("Campo incompleto na posição " + i);

            String id = payload.substring(i, i + 2);
            String lengthText = payload.substring(i + 2, i + 4);

            if (!lengthText.matches("\\d{2}"))
                throw new IllegalArgumentException("Tamanho inválido no campo " + id);

            int start = i + 4;
            int end = start + Integer.parseInt(lengthText);

            if (end > payload.length())
                throw new IllegalArgumentException("Campo " + id + " ultrapassa o fim do código");
            if (fields.containsKey(id))
                throw new IllegalArgumentException("Campo " + id + " repetido");

            fields.put(id, payload.substring(start, end));
            i = end;
        }

        return fields;
    }

    public static List<String> validate(String code) {
        List<String> errors = new ArrayList<>();

        if (code == null || code.isBlank()) {
            errors.add("Código vazio");
            return errors;
        }

        Map<String, String> fields;
        try {
            fields = parse(code);
        } catch (IllegalArgumentException e) {
            errors.add(e.getMessage());
            return errors;
        }

        validateOrder(fields, errors);
        validateRequired(fields, errors);
        validateCrc(code, fields, errors);
        validateValues(fields, errors);
        validateMerchantAccount(fields.get(MERCHANT_ACCOUNT_INFORMATION), errors);
        validateAdditionalData(fields.get(ADDITIONAL_DATA_FIELD_TEMPLATE), errors);

        return errors;
    }

    private static void validateOrder(Map<String, String> fields, List<String> errors) {
        List<String> ids = new ArrayList<>(fields.keySet());

        if (!ids.getFirst().equals(PAYLOAD_FORMAT_INDICATOR))
            errors.add("O primeiro campo deve ser o 00");
        if (!ids.getLast().equals(CRC16))
            errors.add("O último campo deve ser o 63");
    }

    private static void validateRequired(Map<String, String> fields, List<String> errors) {
        for (String id : REQUIRED_FIELDS)
            if (!fields.containsKey(id))
                errors.add("Campo obrigatório ausente: " + id);
    }

    private static void validateCrc(String code, Map<String, String> fields, List<String> errors) {
        String crc = fields.get(CRC16);
        if (crc == null || !code.endsWith(CRC16 + "04" + crc))
            return; // já reportado pela ordem/obrigatórios

        String withoutCrc = code.substring(0, code.length() - 4);
        String expected = BrCodeService.crc16(withoutCrc);

        if (!crc.equals(expected))
            errors.add("CRC inválido: esperado " + expected + ", recebido " + crc);
    }

    private static void validateValues(Map<String, String> fields, List<String> errors) {
        checkEquals(fields, PAYLOAD_FORMAT_INDICATOR, "01", errors);
        checkEquals(fields, TRANSACTION_CURRENCY, "986", errors);
        checkEquals(fields, COUNTRY_CODE, "BR", errors);
        checkMatches(fields, POINT_OF_INITIATION_METHOD, "11|12", errors);
        checkMatches(fields, MERCHANT_CATEGORY_CODE, "\\d{4}", errors);
        checkMatches(fields, TRANSACTION_AMOUNT, "\\d{1,10}\\.\\d{2}", errors);
        checkMaxLength(fields, MERCHANT_NAME, MERCHANT_NAME_MAX_LENGTH, errors);
        checkMaxLength(fields, MERCHANT_CITY, MERCHANT_CITY_MAX_LENGTH, errors);
    }

    private static void validateMerchantAccount(String value, List<String> errors) {
        if (value == null)
            return;

        Map<String, String> sub;
        try {
            sub = parse(value);
        } catch (IllegalArgumentException e) {
            errors.add("Campo 26: " + e.getMessage());
            return;
        }

        if (!"br.gov.bcb.pix".equals(sub.get(GUI)))
            errors.add("Campo 26: GUI deve ser br.gov.bcb.pix");
        if (!sub.containsKey(PIX_KEY))
            errors.add("Campo 26: chave Pix ausente");
    }

    private static void validateAdditionalData(String value, List<String> errors) {
        if (value == null)
            return;

        Map<String, String> sub;
        try {
            sub = parse(value);
        } catch (IllegalArgumentException e) {
            errors.add("Campo 62: " + e.getMessage());
            return;
        }

        String txid = sub.get(REFERENCE_LABEL);
        if (txid == null)
            errors.add("Campo 62: txid ausente");
        else if (!txid.equals(TXID_DEFAULT) && !txid.matches("[A-Za-z0-9]{1," + TXID_MAX_LENGTH + "}"))
            errors.add("Campo 62: txid inválido");
    }

    private static void checkEquals(Map<String, String> fields, String id, String expected, List<String> errors) {
        String value = fields.get(id);
        if (value != null && !value.equals(expected))
            errors.add("Campo " + id + " deve ser " + expected);
    }

    private static void checkMatches(Map<String, String> fields, String id, String regex, List<String> errors) {
        String value = fields.get(id);
        if (value != null && !value.matches(regex))
            errors.add("Campo " + id + " com formato inválido");
    }

    private static void checkMaxLength(Map<String, String> fields, String id, int max, List<String> errors) {
        String value = fields.get(id);
        if (value != null && value.length() > max)
            errors.add("Campo " + id + " excede " + max + " caracteres");
    }
}
