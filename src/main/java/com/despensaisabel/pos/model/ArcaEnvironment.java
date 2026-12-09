package com.despensaisabel.pos.model;

public enum ArcaEnvironment {
    HOMOLOGACION(
            "HOMOLOGACION",
            "Homologación (Pruebas gratis)",
            "https://wsaahomo.afip.gov.ar/ws/services/LoginCms",
            "https://wswhomo.afip.gov.ar/wsfev1/service.asmx",
            "https://awshomo.afip.gov.ar/sr-padron/webservices/personaServiceA5"
    ),
    PRODUCCION(
            "PRODUCCION",
            "Producción (Facturas reales)",
            "https://wsaa.afip.gov.ar/ws/services/LoginCms",
            "https://servicios1.afip.gov.ar/wsfev1/service.asmx",
            "https://aws.afip.gov.ar/sr-padron/webservices/personaServiceA5"
    );

    private final String code;
    private final String displayName;
    private final String wsaaUrl;
    private final String wsfeUrl;
    private final String padronA5Url;

    ArcaEnvironment(String code, String displayName, String wsaaUrl, String wsfeUrl, String padronA5Url) {
        this.code = code;
        this.displayName = displayName;
        this.wsaaUrl = wsaaUrl;
        this.wsfeUrl = wsfeUrl;
        this.padronA5Url = padronA5Url;
    }

    public String getCode() {
        return code;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getWsaaUrl() {
        return wsaaUrl;
    }

    public String getWsfeUrl() {
        return wsfeUrl;
    }

    public String getPadronA5Url() {
        return padronA5Url;
    }

    public static ArcaEnvironment fromCode(String code) {
        if (code != null && "PRODUCCION".equalsIgnoreCase(code.trim())) {
            return PRODUCCION;
        }
        return HOMOLOGACION;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
