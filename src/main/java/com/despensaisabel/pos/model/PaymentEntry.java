package com.despensaisabel.pos.model;

import java.math.BigDecimal;

public record PaymentEntry(String metodoPago, BigDecimal monto) {
}
