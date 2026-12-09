package com.despensaisabel.pos.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Client {

    private static final DateTimeFormatter DISPLAY_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private int id;
    private String nombre = "";
    private String telefono = "";
    private String cuit = "";
    private int condicionIvaId = 5;
    private String domicilioFiscal = "";
    private LocalDateTime fechaRegistro;
    private int totalCompras;
    private BigDecimal deudaTotal = BigDecimal.ZERO;

    public Client() {
    }

    public Client(int id, String nombre) {
        this.id = id;
        this.nombre = nombre != null ? nombre : "";
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre != null ? nombre : "";
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono != null ? telefono : "";
    }

    public String getCuit() {
        return cuit;
    }

    public void setCuit(String cuit) {
        this.cuit = cuit != null ? cuit.trim() : "";
    }

    public int getCondicionIvaId() {
        return condicionIvaId > 0 ? condicionIvaId : 5;
    }

    public void setCondicionIvaId(int condicionIvaId) {
        this.condicionIvaId = condicionIvaId > 0 ? condicionIvaId : 5;
    }

    public String getDomicilioFiscal() {
        return domicilioFiscal;
    }

    public void setDomicilioFiscal(String domicilioFiscal) {
        this.domicilioFiscal = domicilioFiscal != null ? domicilioFiscal.trim() : "";
    }

    public String getCondicionIvaLabel() {
        return ArcaCondicionIvaReceptor.fromId(getCondicionIvaId()).getDisplayName();
    }

    public LocalDateTime getFechaRegistro() {
        return fechaRegistro;
    }

    public void setFechaRegistro(LocalDateTime fechaRegistro) {
        this.fechaRegistro = fechaRegistro;
    }

    public String getFechaRegistroFormatted() {
        return fechaRegistro != null ? fechaRegistro.format(DISPLAY_FORMAT) : "";
    }

    public int getTotalCompras() {
        return totalCompras;
    }

    public void setTotalCompras(int totalCompras) {
        this.totalCompras = totalCompras;
    }

    public BigDecimal getDeudaTotal() {
        return deudaTotal;
    }

    public void setDeudaTotal(BigDecimal deudaTotal) {
        this.deudaTotal = deudaTotal != null ? deudaTotal : BigDecimal.ZERO;
    }

    @Override
    public String toString() {
        return nombre;
    }
}
