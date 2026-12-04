package com.despensaisabel.pos.model;

import java.math.BigDecimal;

public class MetricasKpis {

    private int totalVentas;
    private BigDecimal ingresosTotales = BigDecimal.ZERO;
    private String metodoPagoMasUsado = "-";
    private String productoMasPopular = "-";

    public int getTotalVentas() {
        return totalVentas;
    }

    public void setTotalVentas(int totalVentas) {
        this.totalVentas = totalVentas;
    }

    public BigDecimal getIngresosTotales() {
        return ingresosTotales;
    }

    public void setIngresosTotales(BigDecimal ingresosTotales) {
        this.ingresosTotales = ingresosTotales != null ? ingresosTotales : BigDecimal.ZERO;
    }

    public String getMetodoPagoMasUsado() {
        return metodoPagoMasUsado;
    }

    public void setMetodoPagoMasUsado(String metodoPagoMasUsado) {
        this.metodoPagoMasUsado = (metodoPagoMasUsado != null && !metodoPagoMasUsado.isBlank()) ? metodoPagoMasUsado : "-";
    }

    public String getProductoMasPopular() {
        return productoMasPopular;
    }

    public void setProductoMasPopular(String productoMasPopular) {
        this.productoMasPopular = (productoMasPopular != null && !productoMasPopular.isBlank()) ? productoMasPopular : "-";
    }
}
