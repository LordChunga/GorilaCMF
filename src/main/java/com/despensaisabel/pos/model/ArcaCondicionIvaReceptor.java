package com.despensaisabel.pos.model;

public enum ArcaCondicionIvaReceptor {
    CONSUMIDOR_FINAL(5, "Consumidor Final"),
    RESPONSABLE_INSCRIPTO(1, "IVA Responsable Inscripto"),
    MONOTRIBUTISTA(6, "Responsable Monotributo"),
    EXENTO(4, "IVA Sujeto Exento"),
    SUJETO_NO_CATEGORIZADO(7, "Sujeto No Categorizado");

    private final int arcaId;
    private final String displayName;

    ArcaCondicionIvaReceptor(int arcaId, String displayName) {
        this.arcaId = arcaId;
        this.displayName = displayName;
    }

    public int getArcaId() {
        return arcaId;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static ArcaCondicionIvaReceptor fromId(int id) {
        for (ArcaCondicionIvaReceptor item : values()) {
            if (item.arcaId == id) {
                return item;
            }
        }
        return CONSUMIDOR_FINAL;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
