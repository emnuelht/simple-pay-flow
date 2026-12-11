package com.api.SimplePayFlow.Records;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

import com.api.SimplePayFlow.Entity.Payment;
import com.api.SimplePayFlow.Enum.Status;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record PaymentRes(
    String txid,
    Status status,
    BigDecimal amount,
    String description,
    String externalReference,
    CustomerRes customer,
    List<PaymentItemRes> items,
    String copyPaste,
    String qrCode,
    LocalDateTime createdAt,
    LocalDateTime expiresAt,
    LocalDateTime paidAt
) {
    public static PaymentRes from(Payment payment, String qrCode) {
        return new PaymentRes(
                payment.getTxid(),
                payment.getStatus(),
                payment.getAmount(),
                payment.getDescription(),
                payment.getExternalReference(),
                CustomerRes.from(payment.getCustomer()),
                payment.getItems().stream().map(PaymentItemRes::from).toList(),
                payment.getCopyPaste(),
                qrCode,
                payment.getCreatedAt(),
                payment.getExpiresAt(),
                payment.getPaidAt());
    }
}
