package com.despensaisabel.pos.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class PurchaseCartItem {

    private int productId;
    private String name = "";
    private BigDecimal costPrice = BigDecimal.ZERO;
    private BigDecimal quantity = BigDecimal.ONE;
    private boolean modifySalePrice;
    private BigDecimal newSalePrice = BigDecimal.ZERO;

    public int getProductId() {
        return productId;
    }

    public void setProductId(int productId) {
        this.productId = productId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name != null ? name : "";
    }

    public BigDecimal getCostPrice() {
        return costPrice;
    }

    public void setCostPrice(BigDecimal costPrice) {
        this.costPrice = costPrice != null ? costPrice : BigDecimal.ZERO;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public void setQuantity(BigDecimal quantity) {
        this.quantity = quantity != null ? quantity : BigDecimal.ONE;
    }

    public String getQuantityDisplay() {
        return quantity.stripTrailingZeros().scale() <= 0
                ? quantity.toBigInteger().toString()
                : quantity.stripTrailingZeros().toPlainString();
    }

    public boolean isModifySalePrice() {
        return modifySalePrice;
    }

    public void setModifySalePrice(boolean modifySalePrice) {
        this.modifySalePrice = modifySalePrice;
    }

    public BigDecimal getNewSalePrice() {
        return newSalePrice;
    }

    public void setNewSalePrice(BigDecimal newSalePrice) {
        this.newSalePrice = newSalePrice != null ? newSalePrice : BigDecimal.ZERO;
    }

    public BigDecimal getLineTotal() {
        return costPrice.multiply(quantity).setScale(2, RoundingMode.HALF_UP);
    }
}
