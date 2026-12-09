package com.despensaisabel.pos.model;

import java.math.BigDecimal;

public class Product {

    private int id;
    private String barcode = "";
    private String internalCode = "";
    private String name = "";
    private BigDecimal salePrice = BigDecimal.ZERO;
    private BigDecimal costPrice = BigDecimal.ZERO;
    private BigDecimal stock = BigDecimal.ZERO;
    private BigDecimal minStock = BigDecimal.ZERO;
    private int categoryId;
    private String categoryName = "";
    private Integer brandId;
    private String brandName = "";
    private String unitType = "Unidad";

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getBarcode() {
        return barcode;
    }

    public void setBarcode(String barcode) {
        this.barcode = barcode != null ? barcode : "";
    }

    public String getInternalCode() {
        return internalCode;
    }

    public void setInternalCode(String internalCode) {
        this.internalCode = internalCode != null ? internalCode : "";
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name != null ? name : "";
    }

    public BigDecimal getSalePrice() {
        return salePrice;
    }

    public void setSalePrice(BigDecimal salePrice) {
        this.salePrice = salePrice != null ? salePrice : BigDecimal.ZERO;
    }

    public BigDecimal getCostPrice() {
        return costPrice;
    }

    public void setCostPrice(BigDecimal costPrice) {
        this.costPrice = costPrice != null ? costPrice : BigDecimal.ZERO;
    }

    public BigDecimal getStock() {
        return stock;
    }

    public void setStock(BigDecimal stock) {
        this.stock = stock != null ? stock : BigDecimal.ZERO;
    }

    public BigDecimal getMinStock() {
        return minStock;
    }

    public void setMinStock(BigDecimal minStock) {
        this.minStock = minStock != null ? minStock : BigDecimal.ZERO;
    }

    public int getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(int categoryId) {
        this.categoryId = categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName != null ? categoryName : "";
    }

    public Integer getBrandId() {
        return brandId;
    }

    public void setBrandId(Integer brandId) {
        this.brandId = (brandId != null && brandId > 0) ? brandId : null;
    }

    public String getBrandName() {
        return brandName;
    }

    public void setBrandName(String brandName) {
        this.brandName = brandName != null ? brandName : "";
    }

    public String getUnitType() {
        return unitType;
    }

    public void setUnitType(String unitType) {
        this.unitType = (unitType != null && !unitType.isBlank()) ? unitType : "Unidad";
    }

    public boolean isLowStock() {
        return minStock.compareTo(BigDecimal.ZERO) > 0 && stock.compareTo(minStock) <= 0;
    }

    public boolean hasAlert() {
        return isLowStock();
    }

    public String getStockDisplay() {
        return formatDecimal(stock);
    }

    public String getMinStockDisplay() {
        return formatDecimal(minStock);
    }

    private String formatDecimal(BigDecimal value) {
        if (value == null) {
            return "0";
        }
        return value.stripTrailingZeros().scale() <= 0
                ? value.toBigInteger().toString()
                : value.stripTrailingZeros().toPlainString();
    }

    @Override
    public String toString() {
        return name;
    }
}
