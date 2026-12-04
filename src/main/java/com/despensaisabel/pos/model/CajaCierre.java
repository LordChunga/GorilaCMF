package com.despensaisabel.pos.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class CajaCierre {

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd/MM/yy HH:mm");

    private int id;
    private LocalDate fecha;
    private LocalDateTime fechaCierre;
    private BigDecimal montoInicial = BigDecimal.ZERO;
    private BigDecimal ventasEfectivo = BigDecimal.ZERO;
    private BigDecimal ventasOtrosMedios = BigDecimal.ZERO;
    private BigDecimal totalIngresos = BigDecimal.ZERO;
    private BigDecimal totalEgresos = BigDecimal.ZERO;
    private BigDecimal efectivoEsperado = BigDecimal.ZERO;
    private BigDecimal efectivoContado = BigDecimal.ZERO;
    private BigDecimal diferencia = BigDecimal.ZERO;
    private String observaciones = "";

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public void setFecha(LocalDate fecha) {
        this.fecha = fecha;
    }

    public LocalDateTime getFechaCierre() {
        return fechaCierre;
    }

    public void setFechaCierre(LocalDateTime fechaCierre) {
        this.fechaCierre = fechaCierre;
    }

    public String getFechaCierreFormatted() {
        return fechaCierre != null ? fechaCierre.format(DT_FMT) : "";
    }

    public BigDecimal getMontoInicial() {
        return montoInicial;
    }

    public void setMontoInicial(BigDecimal montoInicial) {
        this.montoInicial = montoInicial != null ? montoInicial : BigDecimal.ZERO;
    }

    public BigDecimal getVentasEfectivo() {
        return ventasEfectivo;
    }

    public void setVentasEfectivo(BigDecimal ventasEfectivo) {
        this.ventasEfectivo = ventasEfectivo != null ? ventasEfectivo : BigDecimal.ZERO;
    }

    public BigDecimal getVentasOtrosMedios() {
        return ventasOtrosMedios;
    }

    public void setVentasOtrosMedios(BigDecimal ventasOtrosMedios) {
        this.ventasOtrosMedios = ventasOtrosMedios != null ? ventasOtrosMedios : BigDecimal.ZERO;
    }

    public BigDecimal getTotalIngresos() {
        return totalIngresos;
    }

    public void setTotalIngresos(BigDecimal totalIngresos) {
        this.totalIngresos = totalIngresos != null ? totalIngresos : BigDecimal.ZERO;
    }

    public BigDecimal getTotalEgresos() {
        return totalEgresos;
    }

    public void setTotalEgresos(BigDecimal totalEgresos) {
        this.totalEgresos = totalEgresos != null ? totalEgresos : BigDecimal.ZERO;
    }

    public BigDecimal getEfectivoEsperado() {
        return efectivoEsperado;
    }

    public void setEfectivoEsperado(BigDecimal efectivoEsperado) {
        this.efectivoEsperado = efectivoEsperado != null ? efectivoEsperado : BigDecimal.ZERO;
    }

    public BigDecimal getEfectivoContado() {
        return efectivoContado;
    }

    public void setEfectivoContado(BigDecimal efectivoContado) {
        this.efectivoContado = efectivoContado != null ? efectivoContado : BigDecimal.ZERO;
    }

    public BigDecimal getDiferencia() {
        return diferencia;
    }

    public void setDiferencia(BigDecimal diferencia) {
        this.diferencia = diferencia != null ? diferencia : BigDecimal.ZERO;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones != null ? observaciones : "";
    }
}
