package com.despensaisabel.pos.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

public class CartItem {

    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal MIN_DECIMAL_QTY = new BigDecimal("0.001");

    private int productId;
    private String code = "";
    private String name = "";
    private BigDecimal unitPrice = BigDecimal.ZERO;
    private BigDecimal costPrice = BigDecimal.ZERO;
    private String unitType = "Unidad";
    private BigDecimal quantity = BigDecimal.ONE;
    private BigDecimal stockAvailable = BigDecimal.ZERO;
    private boolean promo;

    public int getProductId() {
        return productId;
    }

    public void setProductId(int productId) {
        this.productId = productId;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code != null ? code : "";
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name != null ? name : "";
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice != null ? unitPrice : BigDecimal.ZERO;
    }

    public BigDecimal getCostPrice() {
        return costPrice;
    }

    public void setCostPrice(BigDecimal costPrice) {
        this.costPrice = costPrice != null ? costPrice : BigDecimal.ZERO;
    }

    public String getUnitType() {
        return unitType;
    }

    public void setUnitType(String unitType) {
        this.unitType = (unitType != null && !unitType.isBlank()) ? unitType : "Unidad";
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public void setQuantity(BigDecimal value) {
        if (value == null) {
            this.quantity = BigDecimal.ONE;
            return;
        }
        if ("Unidad".equals(unitType) && value.compareTo(BigDecimal.ONE) < 0) {
            this.quantity = BigDecimal.ONE;
        } else if (value.compareTo(BigDecimal.ZERO) <= 0) {
            this.quantity = MIN_DECIMAL_QTY;
        } else {
            this.quantity = value;
        }
    }

    public BigDecimal getStockAvailable() {
        return stockAvailable;
    }

    public void setStockAvailable(BigDecimal stockAvailable) {
        this.stockAvailable = stockAvailable != null ? stockAvailable : BigDecimal.ZERO;
    }

    public boolean isPromo() {
        return promo;
    }

    public void setPromo(boolean promo) {
        this.promo = promo;
    }

    public BigDecimal getLineTotal() {
        if ("Gramo".equals(unitType)) {
            return unitPrice.multiply(quantity.divide(HUNDRED, 6, RoundingMode.HALF_UP))
                    .setScale(2, RoundingMode.HALF_UP);
        }
        return unitPrice.multiply(quantity).setScale(2, RoundingMode.HALF_UP);
    }

    public boolean isUnitType() {
        return "Unidad".equals(unitType);
    }

    public boolean isOutOfStock() {
        return stockAvailable.compareTo(BigDecimal.ZERO) <= 0;
    }

    public String getStockDisplay() {
        return stockAvailable.stripTrailingZeros().scale() <= 0
                ? stockAvailable.toBigInteger().toString()
                : stockAvailable.stripTrailingZeros().toPlainString();
    }

    public String getQuantityDisplay() {
        return switch (unitType) {
            case "Kilo" -> String.format(Locale.US, "%.3f kg", quantity.doubleValue());
            case "Gramo" -> String.format(Locale.US, "%.0f g", quantity.doubleValue());
            case "Litro" -> String.format(Locale.US, "%.3f L", quantity.doubleValue());
            default -> String.valueOf(quantity.intValue());
        };
    }
}
