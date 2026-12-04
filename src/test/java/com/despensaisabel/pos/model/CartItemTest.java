package com.despensaisabel.pos.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class CartItemTest {

    @Test
    void calculatesUnitLineTotal() {
        CartItem item = new CartItem();
        item.setUnitType("Unidad");
        item.setUnitPrice(new BigDecimal("1500.00"));
        item.setQuantity(new BigDecimal("3"));

        assertEquals(new BigDecimal("4500.00"), item.getLineTotal());
        assertEquals("3", item.getQuantityDisplay());
        assertTrue(item.isUnitType());
    }

    @Test
    void calculatesGramoLineTotalPer100Grams() {
        CartItem item = new CartItem();
        item.setUnitType("Gramo");
        item.setUnitPrice(new BigDecimal("1200.00"));
        item.setQuantity(new BigDecimal("250"));

        assertEquals(new BigDecimal("3000.00"), item.getLineTotal());
        assertEquals("250 g", item.getQuantityDisplay());
        assertFalse(item.isUnitType());
    }

    @Test
    void calculatesKiloLineTotal() {
        CartItem item = new CartItem();
        item.setUnitType("Kilo");
        item.setUnitPrice(new BigDecimal("2400.00"));
        item.setQuantity(new BigDecimal("0.5"));

        assertEquals(new BigDecimal("1200.00"), item.getLineTotal());
        assertEquals("0.500 kg", item.getQuantityDisplay());
    }
}
