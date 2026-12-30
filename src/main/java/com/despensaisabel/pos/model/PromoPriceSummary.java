package com.despensaisabel.pos.model;

import java.math.BigDecimal;

public record PromoPriceSummary(
        BigDecimal costTotal,
        BigDecimal regularPriceTotal,
        BigDecimal finalSalePrice,
        BigDecimal customerSavings,
        BigDecimal customerSavingsPercent,
        BigDecimal netProfit,
        BigDecimal profitMarginPercent,
        BigDecimal availableStock,
        boolean sellingBelowCost) {
}
