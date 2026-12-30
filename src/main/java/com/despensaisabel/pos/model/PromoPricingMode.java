package com.despensaisabel.pos.model;

public enum PromoPricingMode {
    FIXED("FIXED", "Precio fijo ($)"),
    DISCOUNT_PERCENT("DISCOUNT_PERCENT", "Descuento automático (% OFF sobre componentes)");

    private final String code;
    private final String displayName;

    PromoPricingMode(String code, String displayName) {
        this.code = code;
        this.displayName = displayName;
    }

    public String getCode() {
        return code;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static PromoPricingMode fromCode(String code) {
        if (code != null && "DISCOUNT_PERCENT".equalsIgnoreCase(code.trim())) {
            return DISCOUNT_PERCENT;
        }
        return FIXED;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
