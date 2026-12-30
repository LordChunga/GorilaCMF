package com.despensaisabel.pos.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class PromoItem {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private int componentProductId;
    private String componentName = "";
    private String componentUnitType = "Unidad";
    private BigDecimal componentCostPrice = BigDecimal.ZERO;
    private BigDecimal componentSalePrice = BigDecimal.ZERO;
    private BigDecimal componentStock = BigDecimal.ZERO;
    private BigDecimal quantity = BigDecimal.ONE;

    public PromoItem() {
    }

    public PromoItem(
            int componentProductId,
            String componentName,
            String componentUnitType,
            BigDecimal componentCostPrice,
            BigDecimal componentSalePrice,
            BigDecimal componentStock,
            BigDecimal quantity) {
        this.componentProductId = componentProductId;
        setComponentName(componentName);
        setComponentUnitType(componentUnitType);
        setComponentCostPrice(componentCostPrice);
        setComponentSalePrice(componentSalePrice);
        setComponentStock(componentStock);
        setQuantity(quantity);
    }

    public int getComponentProductId() {
        return componentProductId;
    }

    public void setComponentProductId(int componentProductId) {
        this.componentProductId = componentProductId;
    }

    public String getComponentName() {
        return componentName;
    }

    public void setComponentName(String componentName) {
        this.componentName = componentName != null ? componentName : "";
    }

    public String getComponentUnitType() {
        return componentUnitType;
    }

    public void setComponentUnitType(String componentUnitType) {
        this.componentUnitType = (componentUnitType != null && !componentUnitType.isBlank())
                ? componentUnitType
                : "Unidad";
    }

    public BigDecimal getComponentCostPrice() {
        return componentCostPrice;
    }

    public void setComponentCostPrice(BigDecimal componentCostPrice) {
        this.componentCostPrice = componentCostPrice != null ? componentCostPrice : BigDecimal.ZERO;
    }

    public BigDecimal getComponentSalePrice() {
        return componentSalePrice;
    }

    public void setComponentSalePrice(BigDecimal componentSalePrice) {
        this.componentSalePrice = componentSalePrice != null ? componentSalePrice : BigDecimal.ZERO;
    }

    public BigDecimal getComponentStock() {
        return componentStock;
    }

    public void setComponentStock(BigDecimal componentStock) {
        this.componentStock = componentStock != null ? componentStock : BigDecimal.ZERO;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public void setQuantity(BigDecimal quantity) {
        this.quantity = (quantity != null && quantity.compareTo(BigDecimal.ZERO) > 0)
                ? quantity
                : BigDecimal.ONE;
    }

    public BigDecimal getEffectiveMultiplier() {
        if ("Gramo".equals(componentUnitType)) {
            return quantity.divide(HUNDRED, 6, RoundingMode.HALF_UP);
        }
        return quantity;
    }

    public BigDecimal getLineCost() {
        return componentCostPrice.multiply(getEffectiveMultiplier()).setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal getLineRegularPrice() {
        return componentSalePrice.multiply(getEffectiveMultiplier()).setScale(2, RoundingMode.HALF_UP);
    }

    public String getQuantityDisplay() {
        String num = quantity.stripTrailingZeros().scale() <= 0
                ? quantity.toBigInteger().toString()
                : quantity.stripTrailingZeros().toPlainString();
        return switch (componentUnitType) {
            case "Kilo" -> num + " kg";
            case "Gramo" -> num + " g";
            case "Litro" -> num + " L";
            default -> num;
        };
    }
}
