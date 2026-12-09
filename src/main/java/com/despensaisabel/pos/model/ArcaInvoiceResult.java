package com.despensaisabel.pos.model;

public record ArcaInvoiceResult(
        boolean aprobado,
        int cbteTipo,
        int ptoVta,
        long cbteNro,
        String cae,
        String caeVto,
        String fechaCbte,
        String mensaje,
        boolean errorRed) {
}
