package com.despensaisabel.pos.model;

public record ArcaFiscalOutcome(
        String estadoFiscal,
        int cbteTipo,
        int ptoVta,
        long cbteNro,
        String cae,
        String caeVto,
        String mensaje) {

    public boolean isAutorizada() {
        return "AUTORIZADA".equals(estadoFiscal) && cae != null && !cae.isBlank();
    }

    public boolean isPendiente() {
        return "PENDIENTE_CAE".equals(estadoFiscal);
    }
}
