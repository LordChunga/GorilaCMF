package com.despensaisabel.pos.model;

import java.math.BigDecimal;

public record ProductImportRow(
        int id,
        String barcode,
        String name,
        BigDecimal salePrice,
        BigDecimal costPrice,
        String categoryName) {
}
