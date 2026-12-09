package com.despensaisabel.pos.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ProductProfitPointTest {

    @Test
    void computesProfitMarginAndQuantityDisplayCleanly() {
        ProductProfitPoint point = new ProductProfitPoint(
                "Coca-Cola 2.25L",
                new BigDecimal("12.000"),
                new BigDecimal("36000.00"),
                new BigDecimal("24000.00"),
                new BigDecimal("12000.00")
        );

        assertEquals("12", point.getCantidadDisplay());
        assertEquals("33.3%", point.getMargenDisplay());
    }
}
