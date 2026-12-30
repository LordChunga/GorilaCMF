package com.despensaisabel.pos.service;

import com.despensaisabel.pos.model.PromoItem;
import com.despensaisabel.pos.model.PromoPriceSummary;
import com.despensaisabel.pos.model.PromoPricingMode;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

public final class PromoPricingCalculator {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private PromoPricingCalculator() {
    }

    public static PromoPriceSummary calculate(
            List<PromoItem> items,
            PromoPricingMode mode,
            BigDecimal fixedSalePrice,
            BigDecimal discountPercent,
            int roundingStep) {
        BigDecimal costTotal = BigDecimal.ZERO;
        BigDecimal regularTotal = BigDecimal.ZERO;
        BigDecimal minAvailableCombos = null;

        if (items != null) {
            for (PromoItem item : items) {
                if (item == null || item.getQuantity().compareTo(BigDecimal.ZERO) <= 0) {
                    continue;
                }
                costTotal = costTotal.add(item.getLineCost());
                regularTotal = regularTotal.add(item.getLineRegularPrice());

                BigDecimal possible = item.getComponentStock()
                        .divide(item.getQuantity(), 0, RoundingMode.FLOOR);
                if (possible.compareTo(BigDecimal.ZERO) < 0) {
                    possible = BigDecimal.ZERO;
                }
                if (minAvailableCombos == null || possible.compareTo(minAvailableCombos) < 0) {
                    minAvailableCombos = possible;
                }
            }
        }

        costTotal = costTotal.setScale(2, RoundingMode.HALF_UP);
        regularTotal = regularTotal.setScale(2, RoundingMode.HALF_UP);
        BigDecimal availableStock = minAvailableCombos != null ? minAvailableCombos : BigDecimal.ZERO;

        PromoPricingMode safeMode = mode != null ? mode : PromoPricingMode.FIXED;
        BigDecimal finalPrice;
        if (safeMode == PromoPricingMode.DISCOUNT_PERCENT) {
            BigDecimal safePct = discountPercent != null ? discountPercent : BigDecimal.ZERO;
            BigDecimal factor = BigDecimal.ONE.subtract(safePct.divide(HUNDRED, 6, RoundingMode.HALF_UP));
            if (factor.compareTo(BigDecimal.ZERO) < 0) {
                factor = BigDecimal.ZERO;
            }
            BigDecimal rawPrice = regularTotal.multiply(factor);
            finalPrice = applyRounding(rawPrice, roundingStep);
        } else {
            finalPrice = fixedSalePrice != null && fixedSalePrice.compareTo(BigDecimal.ZERO) >= 0
                    ? fixedSalePrice.setScale(2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }

        BigDecimal savings = regularTotal.subtract(finalPrice).setScale(2, RoundingMode.HALF_UP);
        BigDecimal savingsPct = regularTotal.compareTo(BigDecimal.ZERO) > 0
                ? savings.multiply(HUNDRED).divide(regularTotal, 1, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        BigDecimal netProfit = finalPrice.subtract(costTotal).setScale(2, RoundingMode.HALF_UP);
        BigDecimal marginPct = finalPrice.compareTo(BigDecimal.ZERO) > 0
                ? netProfit.multiply(HUNDRED).divide(finalPrice, 1, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        boolean belowCost = costTotal.compareTo(BigDecimal.ZERO) > 0
                && finalPrice.compareTo(costTotal) < 0;

        return new PromoPriceSummary(
                costTotal,
                regularTotal,
                finalPrice,
                savings,
                savingsPct,
                netProfit,
                marginPct,
                availableStock,
                belowCost
        );
    }

    public static BigDecimal applyRounding(BigDecimal amount, int roundingStep) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        if (roundingStep <= 1) {
            return amount.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal step = BigDecimal.valueOf(roundingStep);
        return amount.divide(step, 0, RoundingMode.HALF_UP)
                .multiply(step)
                .setScale(2, RoundingMode.HALF_UP);
    }
}
