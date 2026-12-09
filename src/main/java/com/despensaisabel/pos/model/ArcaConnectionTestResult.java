package com.despensaisabel.pos.model;

public record ArcaConnectionTestResult(
        boolean wsaaOk,
        boolean wsfeOk,
        boolean padronOk,
        long ultimoComprobante,
        String detalle) {
}
