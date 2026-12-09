package com.despensaisabel.pos.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record ProductProfitPoint(
        String productoNombre,
        BigDecimal cantidadVendida,
        BigDecimal ingresos,
        BigDecimal costoTotal,
        BigDecimal gananciaNeta) {

    public BigDecimal margenPorcentaje() {
        if (ingresos == null || ingresos.compareTo(BigDecimal.ZERO) <= 0 || gananciaNeta == null) {
            return BigDecimal.ZERO;
        }
        return gananciaNeta.multiply(new BigDecimal("100"))
                .divide(ingresos, 1, RoundingMode.HALF_UP);
    }

    public String getCantidadDisplay() {
        if (cantidadVendida == null) {
            return "0";
        }
        return cantidadVendida.stripTrailingZeros().scale() <= 0
                ? cantidadVendida.toBigInteger().toString()
                : cantidadVendida.stripTrailingZeros().toPlainString();
    }

    public String getMargenDisplay() {
        return margenPorcentaje().toPlainString() + "%";
    }
}
