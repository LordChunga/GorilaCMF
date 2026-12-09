package com.despensaisabel.pos.model;

public record ArcaPadronResult(
        String cuit,
        String razonSocial,
        String domicilioFiscal,
        int condicionIvaId,
        String condicionIvaLabel,
        boolean activo) {
}
