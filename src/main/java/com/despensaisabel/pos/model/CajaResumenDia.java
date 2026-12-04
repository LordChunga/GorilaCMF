package com.despensaisabel.pos.model;

import java.math.BigDecimal;

public record CajaResumenDia(
        BigDecimal montoInicial,
        BigDecimal ventasEfectivo,
        BigDecimal ventasOtrosMedios,
        BigDecimal totalIngresos,
        BigDecimal totalEgresos) {

    public BigDecimal getEfectivoEsperado() {
        return montoInicial
                .add(ventasEfectivo)
                .add(totalIngresos)
                .subtract(totalEgresos);
    }
}
