package com.despensaisabel.pos.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ArcaInvoiceRequest(
        String ventaId,
        LocalDate fecha,
        int cbteTipo,
        int ptoVta,
        int docTipo,
        long docNro,
        int condicionIvaReceptorId,
        BigDecimal importeTotal,
        boolean discriminarIva,
        BigDecimal alicuotaIva,
        Integer asocTipo,
        Integer asocPtoVta,
        Long asocNro) {
}
