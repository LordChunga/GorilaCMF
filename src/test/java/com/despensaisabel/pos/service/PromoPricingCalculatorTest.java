package com.despensaisabel.pos.service;

import com.despensaisabel.pos.model.PromoItem;
import com.despensaisabel.pos.model.PromoPriceSummary;
import com.despensaisabel.pos.model.PromoPricingMode;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PromoPricingCalculatorTest {

    @Test
    void calculatesFixedPricePromoCostSavingsProfitAndArmableStock() {
        PromoItem fernet = new PromoItem(
                1, "Fernet 750ml", "Unidad",
                new BigDecimal("8000"), new BigDecimal("11500"),
                new BigDecimal("5"), BigDecimal.ONE);
        PromoItem coca = new PromoItem(
                2, "Coca-Cola 2.25L", "Unidad",
                new BigDecimal("2200"), new BigDecimal("3500"),
                new BigDecimal("6"), new BigDecimal("2"));

        PromoPriceSummary summary = PromoPricingCalculator.calculate(
                List.of(fernet, coca),
                PromoPricingMode.FIXED,
                new BigDecimal("16000"),
                BigDecimal.ZERO,
                10);

        assertEquals(new BigDecimal("12400.00"), summary.costTotal());
        assertEquals(new BigDecimal("18500.00"), summary.regularPriceTotal());
        assertEquals(new BigDecimal("16000.00"), summary.finalSalePrice());
        assertEquals(new BigDecimal("2500.00"), summary.customerSavings());
        assertEquals(new BigDecimal("3600.00"), summary.netProfit());
        assertEquals(new BigDecimal("3"), summary.availableStock());
        assertFalse(summary.sellingBelowCost());
    }

    @Test
    void calculatesDiscountPercentModeWithRoundingAndReactsToPriceIncreases() {
        PromoItem alfajor = new PromoItem(
                3, "Alfajor", "Unidad",
                new BigDecimal("600"), new BigDecimal("1000"),
                new BigDecimal("20"), new BigDecimal("3"));

        PromoPriceSummary before = PromoPricingCalculator.calculate(
                List.of(alfajor),
                PromoPricingMode.DISCOUNT_PERCENT,
                BigDecimal.ZERO,
                new BigDecimal("15"),
                50);
        // 3000 * 0.85 = 2550 (redondeo a $50 -> 2550.00)
        assertEquals(new BigDecimal("2550.00"), before.finalSalePrice());
        assertEquals(new BigDecimal("1800.00"), before.costTotal());
        assertEquals(new BigDecimal("6"), before.availableStock());

        // Si sube el alfajor a $1200, el precio de la promo se actualiza solo: 3600 * 0.85 = 3060 -> redondeo $50 -> 3050.00
        alfajor.setComponentSalePrice(new BigDecimal("1200"));
        PromoPriceSummary after = PromoPricingCalculator.calculate(
                List.of(alfajor),
                PromoPricingMode.DISCOUNT_PERCENT,
                BigDecimal.ZERO,
                new BigDecimal("15"),
                50);
        assertEquals(new BigDecimal("3050.00"), after.finalSalePrice());
    }

    @Test
    void flagsPromoWhenSellingBelowCost() {
        PromoItem item = new PromoItem(
                4, "Gaseosa", "Unidad",
                new BigDecimal("2000"), new BigDecimal("3000"),
                new BigDecimal("10"), new BigDecimal("2"));

        PromoPriceSummary summary = PromoPricingCalculator.calculate(
                List.of(item),
                PromoPricingMode.FIXED,
                new BigDecimal("3500"),
                BigDecimal.ZERO,
                1);

        assertTrue(summary.sellingBelowCost());
        assertEquals(new BigDecimal("-500.00"), summary.netProfit());
    }
}
