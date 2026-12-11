package com.api.SimplePayFlow.Records;

import java.math.BigDecimal;

import com.api.SimplePayFlow.Entity.PaymentItem;

public record PaymentItemRes(
    String name,
    BigDecimal unitPrice,
    Integer quantity,
    BigDecimal subtotal
) {
    public static PaymentItemRes from(PaymentItem item) {
        return new PaymentItemRes(item.getName(), item.getUnitPrice(), item.getQuantity(), item.getSubtotal());
    }
}
