package com.despensaisabel.pos.model;

public enum ArcaCondicionIvaEmisor {
    MONOTRIBUTISTA("MONOTRIBUTISTA", "Responsable Monotributo (emite Factura C)"),
    RESPONSABLE_INSCRIPTO("RESPONSABLE_INSCRIPTO", "IVA Responsable Inscripto (emite Factura A y B)");

    private final String code;
    private final String displayName;

    ArcaCondicionIvaEmisor(String code, String displayName) {
        this.code = code;
        this.displayName = displayName;
    }

    public String getCode() {
        return code;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static ArcaCondicionIvaEmisor fromCode(String code) {
        if (code != null && "RESPONSABLE_INSCRIPTO".equalsIgnoreCase(code.trim())) {
            return RESPONSABLE_INSCRIPTO;
        }
        return MONOTRIBUTISTA;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
