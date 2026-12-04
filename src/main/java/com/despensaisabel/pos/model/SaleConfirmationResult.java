package com.despensaisabel.pos.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record SaleConfirmationResult(
        String ventaId,
        String invoiceNumber,
        LocalDateTime fecha,
        BigDecimal total) {
}
