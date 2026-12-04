package com.despensaisabel.pos.model;

import java.math.BigDecimal;

public class CompraHistorialDetalle {

    private int id;
    private String compraId = "";
    private String productoNombre = "";
    private BigDecimal cantidad = BigDecimal.ZERO;
    private BigDecimal costoUnitario = BigDecimal.ZERO;
    private BigDecimal subtotal = BigDecimal.ZERO;

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getCompraId() {
        return compraId;
    }

    public void setCompraId(String compraId) {
        this.compraId = compraId != null ? compraId : "";
    }

    public String getProductoNombre() {
        return productoNombre;
    }

    public void setProductoNombre(String productoNombre) {
        this.productoNombre = productoNombre != null ? productoNombre : "";
    }

    public BigDecimal getCantidad() {
        return cantidad;
    }

    public void setCantidad(BigDecimal cantidad) {
        this.cantidad = cantidad != null ? cantidad : BigDecimal.ZERO;
    }

    public String getCantidadDisplay() {
        if (cantidad == null) {
            return "0";
        }
        return cantidad.stripTrailingZeros().scale() <= 0
                ? cantidad.toBigInteger().toString()
                : cantidad.stripTrailingZeros().toPlainString();
    }

    public BigDecimal getCostoUnitario() {
        return costoUnitario;
    }

    public void setCostoUnitario(BigDecimal costoUnitario) {
        this.costoUnitario = costoUnitario != null ? costoUnitario : BigDecimal.ZERO;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(BigDecimal subtotal) {
        this.subtotal = subtotal != null ? subtotal : BigDecimal.ZERO;
    }
}
