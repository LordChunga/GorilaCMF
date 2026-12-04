package com.despensaisabel.pos.model;

import java.math.BigDecimal;
import java.util.List;

public record SaleConfirmationRequest(
        List<CartItem> cartItems,
        List<PaymentEntry> payments,
        String metodoPagoLabel,
        BigDecimal subtotal,
        BigDecimal descuento,
        BigDecimal recargo,
        BigDecimal total,
        Client client,
        String usuario) {
}
