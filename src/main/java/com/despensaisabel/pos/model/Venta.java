package com.despensaisabel.pos.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Venta {

    private static final DateTimeFormatter SHORT_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yy HH:mm");

    private String id = "";
    private LocalDateTime fecha;
    private String usuario = "Isabel";
    private String cliente = "Consumidor Final";
    private String metodoPago = "Efectivo";
    private BigDecimal subtotal = BigDecimal.ZERO;
    private BigDecimal descuento = BigDecimal.ZERO;
    private BigDecimal recargo = BigDecimal.ZERO;
    private BigDecimal total = BigDecimal.ZERO;
    private BigDecimal montoPagado = BigDecimal.ZERO;
    private boolean factura;
    private String estado = "Completada";
    private String invoiceNumber = "";
    private Integer clientId;
    private String productosResumen = "";

    // Campos fiscales ARCA
    private String estadoFiscal = "NO_FISCAL";
    private int cbteTipo;
    private int ptoVta;
    private long cbteNro;
    private String cae = "";
    private String caeVto = "";
    private int docTipoReceptor = 99;
    private String docNroReceptor = "0";
    private int condicionIvaReceptorId = 5;
    private int ncTipo;
    private long ncNro;
    private String ncCae = "";
    private String ncCaeVto = "";
    private String arcaError = "";

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id != null ? id : "";
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public void setFecha(LocalDateTime fecha) {
        this.fecha = fecha;
    }

    public String getFechaFormatted() {
        return fecha != null ? fecha.format(SHORT_FORMAT) : "";
    }

    public String getUsuario() {
        return usuario;
    }

    public void setUsuario(String usuario) {
        this.usuario = usuario != null ? usuario : "";
    }

    public String getCliente() {
        return cliente;
    }

    public void setCliente(String cliente) {
        this.cliente = cliente != null ? cliente : "";
    }

    public String getMetodoPago() {
        return metodoPago;
    }

    public void setMetodoPago(String metodoPago) {
        this.metodoPago = metodoPago != null ? metodoPago : "";
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(BigDecimal subtotal) {
        this.subtotal = subtotal != null ? subtotal : BigDecimal.ZERO;
    }

    public BigDecimal getDescuento() {
        return descuento;
    }

    public void setDescuento(BigDecimal descuento) {
        this.descuento = descuento != null ? descuento : BigDecimal.ZERO;
    }

    public BigDecimal getRecargo() {
        return recargo;
    }

    public void setRecargo(BigDecimal recargo) {
        this.recargo = recargo != null ? recargo : BigDecimal.ZERO;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total != null ? total : BigDecimal.ZERO;
    }

    public BigDecimal getMontoPagado() {
        return montoPagado;
    }

    public void setMontoPagado(BigDecimal montoPagado) {
        this.montoPagado = montoPagado != null ? montoPagado : BigDecimal.ZERO;
    }

    public BigDecimal getSaldoPendiente() {
        BigDecimal saldo = total.subtract(montoPagado);
        return saldo.compareTo(BigDecimal.ZERO) > 0 ? saldo : BigDecimal.ZERO;
    }

    public boolean isFactura() {
        return factura;
    }

    public void setFactura(boolean factura) {
        this.factura = factura;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado != null ? estado : "Completada";
    }

    public String getInvoiceNumber() {
        return invoiceNumber;
    }

    public void setInvoiceNumber(String invoiceNumber) {
        this.invoiceNumber = invoiceNumber != null ? invoiceNumber : "";
    }

    public Integer getClientId() {
        return clientId;
    }

    public void setClientId(Integer clientId) {
        this.clientId = clientId;
    }

    public String getProductosResumen() {
        return productosResumen;
    }

    public void setProductosResumen(String productosResumen) {
        this.productosResumen = productosResumen != null ? productosResumen : "";
    }

    public String getEstadoFiscal() {
        return estadoFiscal;
    }

    public void setEstadoFiscal(String estadoFiscal) {
        this.estadoFiscal = estadoFiscal != null && !estadoFiscal.isBlank() ? estadoFiscal : "NO_FISCAL";
    }

    public int getCbteTipo() {
        return cbteTipo;
    }

    public void setCbteTipo(int cbteTipo) {
        this.cbteTipo = cbteTipo;
    }

    public int getPtoVta() {
        return ptoVta;
    }

    public void setPtoVta(int ptoVta) {
        this.ptoVta = ptoVta;
    }

    public long getCbteNro() {
        return cbteNro;
    }

    public void setCbteNro(long cbteNro) {
        this.cbteNro = cbteNro;
    }

    public String getCae() {
        return cae;
    }

    public void setCae(String cae) {
        this.cae = cae != null ? cae : "";
    }

    public String getCaeVto() {
        return caeVto;
    }

    public void setCaeVto(String caeVto) {
        this.caeVto = caeVto != null ? caeVto : "";
    }

    public int getDocTipoReceptor() {
        return docTipoReceptor;
    }

    public void setDocTipoReceptor(int docTipoReceptor) {
        this.docTipoReceptor = docTipoReceptor;
    }

    public String getDocNroReceptor() {
        return docNroReceptor;
    }

    public void setDocNroReceptor(String docNroReceptor) {
        this.docNroReceptor = docNroReceptor != null ? docNroReceptor : "0";
    }

    public int getCondicionIvaReceptorId() {
        return condicionIvaReceptorId;
    }

    public void setCondicionIvaReceptorId(int condicionIvaReceptorId) {
        this.condicionIvaReceptorId = condicionIvaReceptorId > 0 ? condicionIvaReceptorId : 5;
    }

    public int getNcTipo() {
        return ncTipo;
    }

    public void setNcTipo(int ncTipo) {
        this.ncTipo = ncTipo;
    }

    public long getNcNro() {
        return ncNro;
    }

    public void setNcNro(long ncNro) {
        this.ncNro = ncNro;
    }

    public String getNcCae() {
        return ncCae;
    }

    public void setNcCae(String ncCae) {
        this.ncCae = ncCae != null ? ncCae : "";
    }

    public String getNcCaeVto() {
        return ncCaeVto;
    }

    public void setNcCaeVto(String ncCaeVto) {
        this.ncCaeVto = ncCaeVto != null ? ncCaeVto : "";
    }

    public String getArcaError() {
        return arcaError;
    }

    public void setArcaError(String arcaError) {
        this.arcaError = arcaError != null ? arcaError : "";
    }

    public boolean hasCae() {
        return cae != null && !cae.isBlank();
    }

    public boolean isPendingCae() {
        return "PENDIENTE_CAE".equals(estadoFiscal) || "ERROR_FISCAL".equals(estadoFiscal);
    }

    public boolean isAnuladaConNc() {
        return "ANULADA_NC".equals(estadoFiscal) || (ncCae != null && !ncCae.isBlank());
    }

    public String getComprobanteLetra() {
        return switch (cbteTipo) {
            case 1, 3 -> "A";
            case 6, 8 -> "B";
            case 11, 13 -> "C";
            default -> "";
        };
    }

    public String getComprobanteTipoLabel() {
        return switch (cbteTipo) {
            case 1 -> "Factura A";
            case 3 -> "Nota de Crédito A";
            case 6 -> "Factura B";
            case 8 -> "Nota de Crédito B";
            case 11 -> "Factura C";
            case 13 -> "Nota de Crédito C";
            default -> "No Fiscal";
        };
    }

    public String getComprobanteNumeroFormatted() {
        if (ptoVta <= 0 || cbteNro <= 0) {
            return invoiceNumber;
        }
        return String.format("%04d-%08d", ptoVta, cbteNro);
    }

    public String getFiscalDisplayLabel() {
        if (isAnuladaConNc()) {
            return "NC " + getComprobanteLetra() + " " + String.format("%04d-%08d", ptoVta, ncNro);
        }
        if (hasCae()) {
            return "Fact. " + getComprobanteLetra() + " " + getComprobanteNumeroFormatted();
        }
        if ("PENDIENTE_CAE".equals(estadoFiscal)) {
            return "Pendiente ARCA";
        }
        if ("ERROR_FISCAL".equals(estadoFiscal)) {
            return "Error ARCA";
        }
        return "No fiscal";
    }
}
