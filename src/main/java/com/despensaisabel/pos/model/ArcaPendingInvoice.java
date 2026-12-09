package com.despensaisabel.pos.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ArcaPendingInvoice {

    private int id;
    private String ventaId = "";
    private String cuitReceptor = "0";
    private int docTipoReceptor = 99;
    private int condicionIvaReceptorId = 5;
    private String clienteNombre = "Consumidor Final";
    private BigDecimal importeTotal = BigDecimal.ZERO;
    private int intentos;
    private String ultimoError = "";
    private String estado = "PENDIENTE";
    private LocalDateTime fechaCreacion;
    private LocalDateTime ultimoIntento;

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getVentaId() {
        return ventaId;
    }

    public void setVentaId(String ventaId) {
        this.ventaId = ventaId != null ? ventaId : "";
    }

    public String getCuitReceptor() {
        return cuitReceptor;
    }

    public void setCuitReceptor(String cuitReceptor) {
        this.cuitReceptor = cuitReceptor != null ? cuitReceptor : "0";
    }

    public int getDocTipoReceptor() {
        return docTipoReceptor;
    }

    public void setDocTipoReceptor(int docTipoReceptor) {
        this.docTipoReceptor = docTipoReceptor;
    }

    public int getCondicionIvaReceptorId() {
        return condicionIvaReceptorId;
    }

    public void setCondicionIvaReceptorId(int condicionIvaReceptorId) {
        this.condicionIvaReceptorId = condicionIvaReceptorId;
    }

    public String getClienteNombre() {
        return clienteNombre;
    }

    public void setClienteNombre(String clienteNombre) {
        this.clienteNombre = clienteNombre != null ? clienteNombre : "Consumidor Final";
    }

    public BigDecimal getImporteTotal() {
        return importeTotal;
    }

    public void setImporteTotal(BigDecimal importeTotal) {
        this.importeTotal = importeTotal != null ? importeTotal : BigDecimal.ZERO;
    }

    public int getIntentos() {
        return intentos;
    }

    public void setIntentos(int intentos) {
        this.intentos = intentos;
    }

    public String getUltimoError() {
        return ultimoError;
    }

    public void setUltimoError(String ultimoError) {
        this.ultimoError = ultimoError != null ? ultimoError : "";
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado != null ? estado : "PENDIENTE";
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public LocalDateTime getUltimoIntento() {
        return ultimoIntento;
    }

    public void setUltimoIntento(LocalDateTime ultimoIntento) {
        this.ultimoIntento = ultimoIntento;
    }
}
