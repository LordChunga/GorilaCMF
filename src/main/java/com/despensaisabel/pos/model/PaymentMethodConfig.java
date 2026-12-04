package com.despensaisabel.pos.model;

import java.math.BigDecimal;

public record PaymentMethodConfig(String metodoPago, BigDecimal recargoPorcentaje) {
}
