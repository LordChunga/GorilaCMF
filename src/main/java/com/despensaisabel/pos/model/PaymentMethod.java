package com.despensaisabel.pos.model;

public enum PaymentMethod {
    EFECTIVO("Efectivo", "\uD83D\uDCB5 Efectivo"),
    DEBITO("Débito", "\uD83D\uDCB3 Débito"),
    CREDITO("Crédito", "\uD83D\uDCB3 Crédito"),
    TRANSFERENCIA("Transferencia", "\uD83C\uDFE6 Transfer."),
    QR("QR / Billetera digital", "\uD83D\uDCF1 QR"),
    CUENTA_CORRIENTE("Cuenta Corriente", "\uD83D\uDCD2 Cta. Cte.");

    private final String value;
    private final String buttonText;

    PaymentMethod(String value, String buttonText) {
        this.value = value;
        this.buttonText = buttonText;
    }

    public String getValue() {
        return value;
    }

    public String getButtonText() {
        return buttonText;
    }
}
