package com.despensaisabel.pos.model;

import java.math.BigDecimal;

public class ArcaConfig {

    private boolean habilitado;
    private ArcaEnvironment ambiente = ArcaEnvironment.HOMOLOGACION;
    private String cuitEmisor = "";
    private String razonSocial = "";
    private String domicilioComercial = "";
    private ArcaCondicionIvaEmisor condicionIvaEmisor = ArcaCondicionIvaEmisor.MONOTRIBUTISTA;
    private int puntoVenta = 1;
    private String certificadoPath = "";
    private String clavePrivadaPath = "";
    private String certificadoPassword = "";
    private BigDecimal topeConsumidorFinal = new BigDecimal("10000000");
    private boolean facturarPorDefecto = true;
    private BigDecimal alicuotaIvaDefault = new BigDecimal("21");

    public boolean isHabilitado() {
        return habilitado;
    }

    public void setHabilitado(boolean habilitado) {
        this.habilitado = habilitado;
    }

    public ArcaEnvironment getAmbiente() {
        return ambiente != null ? ambiente : ArcaEnvironment.HOMOLOGACION;
    }

    public void setAmbiente(ArcaEnvironment ambiente) {
        this.ambiente = ambiente != null ? ambiente : ArcaEnvironment.HOMOLOGACION;
    }

    public String getCuitEmisor() {
        return cuitEmisor;
    }

    public void setCuitEmisor(String cuitEmisor) {
        this.cuitEmisor = cuitEmisor != null ? cuitEmisor.trim() : "";
    }

    public String getRazonSocial() {
        return razonSocial;
    }

    public void setRazonSocial(String razonSocial) {
        this.razonSocial = razonSocial != null ? razonSocial.trim() : "";
    }

    public String getDomicilioComercial() {
        return domicilioComercial;
    }

    public void setDomicilioComercial(String domicilioComercial) {
        this.domicilioComercial = domicilioComercial != null ? domicilioComercial.trim() : "";
    }

    public ArcaCondicionIvaEmisor getCondicionIvaEmisor() {
        return condicionIvaEmisor != null ? condicionIvaEmisor : ArcaCondicionIvaEmisor.MONOTRIBUTISTA;
    }

    public void setCondicionIvaEmisor(ArcaCondicionIvaEmisor condicionIvaEmisor) {
        this.condicionIvaEmisor = condicionIvaEmisor != null
                ? condicionIvaEmisor
                : ArcaCondicionIvaEmisor.MONOTRIBUTISTA;
    }

    public int getPuntoVenta() {
        return puntoVenta;
    }

    public void setPuntoVenta(int puntoVenta) {
        this.puntoVenta = Math.max(1, puntoVenta);
    }

    public String getCertificadoPath() {
        return certificadoPath;
    }

    public void setCertificadoPath(String certificadoPath) {
        this.certificadoPath = certificadoPath != null ? certificadoPath.trim() : "";
    }

    public String getClavePrivadaPath() {
        return clavePrivadaPath;
    }

    public void setClavePrivadaPath(String clavePrivadaPath) {
        this.clavePrivadaPath = clavePrivadaPath != null ? clavePrivadaPath.trim() : "";
    }

    public String getCertificadoPassword() {
        return certificadoPassword;
    }

    public void setCertificadoPassword(String certificadoPassword) {
        this.certificadoPassword = certificadoPassword != null ? certificadoPassword : "";
    }

    public BigDecimal getTopeConsumidorFinal() {
        return topeConsumidorFinal != null ? topeConsumidorFinal : new BigDecimal("10000000");
    }

    public void setTopeConsumidorFinal(BigDecimal topeConsumidorFinal) {
        this.topeConsumidorFinal = topeConsumidorFinal != null ? topeConsumidorFinal : new BigDecimal("10000000");
    }

    public boolean isFacturarPorDefecto() {
        return facturarPorDefecto;
    }

    public void setFacturarPorDefecto(boolean facturarPorDefecto) {
        this.facturarPorDefecto = facturarPorDefecto;
    }

    public BigDecimal getAlicuotaIvaDefault() {
        return alicuotaIvaDefault != null ? alicuotaIvaDefault : new BigDecimal("21");
    }

    public void setAlicuotaIvaDefault(BigDecimal alicuotaIvaDefault) {
        this.alicuotaIvaDefault = alicuotaIvaDefault != null ? alicuotaIvaDefault : new BigDecimal("21");
    }

    public boolean isConfiguredForBilling() {
        return habilitado
                && cuitEmisor != null && !cuitEmisor.isBlank()
                && puntoVenta > 0
                && certificadoPath != null && !certificadoPath.isBlank();
    }
}
