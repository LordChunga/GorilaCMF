package com.despensaisabel.pos.model;

public enum UnitType {
    UNIDAD("Unidad", "Precio de venta", "Stock actual (unidades)", "Cantidad"),
    KILO("Kilo", "Precio de venta por kilo", "Stock actual (en kilos)", "Cantidad en kilos (kg)"),
    GRAMO("Gramo", "Precio de venta por 100 gramos", "Stock actual (en gramos)", "Cantidad en gramos (g)"),
    LITRO("Litro", "Precio de venta por litro", "Stock actual (en litros)", "Cantidad en litros (L)");

    private final String label;
    private final String priceLabel;
    private final String stockLabel;
    private final String dialogQuantityLabel;

    UnitType(String label, String priceLabel, String stockLabel, String dialogQuantityLabel) {
        this.label = label;
        this.priceLabel = priceLabel;
        this.stockLabel = stockLabel;
        this.dialogQuantityLabel = dialogQuantityLabel;
    }

    public String getLabel() {
        return label;
    }

    public String getPriceLabel() {
        return priceLabel;
    }

    public String getStockLabel() {
        return stockLabel;
    }

    public String getDialogQuantityLabel() {
        return dialogQuantityLabel;
    }

    public static UnitType fromLabel(String value) {
        if (value == null) {
            return UNIDAD;
        }
        for (UnitType type : values()) {
            if (type.label.equalsIgnoreCase(value.trim())) {
                return type;
            }
        }
        return UNIDAD;
    }
}
