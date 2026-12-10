package com.despensaisabel.pos.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Estado independiente de un carrito paralelo (pestaña) en el Punto de Venta.
 */
public class PosCartTabSession {

    private final int tabNumber;
    private final List<CartItem> items = new ArrayList<>();
    private Client selectedClient = new Client(0, "Consumidor Final");
    private String paymentMethod = PaymentMethod.EFECTIVO.getValue();
    private String discountText = "";
    private String discountType = "%";
    private String surchargeText = "";
    private String surchargeType = "%";
    private String cashPaidText = "";
    private String buyerDocText = "";
    private boolean emitArca = true;

    public PosCartTabSession(int tabNumber, boolean defaultEmitArca) {
        this.tabNumber = tabNumber;
        this.emitArca = defaultEmitArca;
    }

    public int getTabNumber() {
        return tabNumber;
    }

    public String getTitle() {
        return "Venta " + tabNumber;
    }

    public List<CartItem> getItems() {
        return items;
    }

    public Client getSelectedClient() {
        return selectedClient;
    }

    public void setSelectedClient(Client selectedClient) {
        this.selectedClient = selectedClient != null ? selectedClient : new Client(0, "Consumidor Final");
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod != null ? paymentMethod : PaymentMethod.EFECTIVO.getValue();
    }

    public String getDiscountText() {
        return discountText;
    }

    public void setDiscountText(String discountText) {
        this.discountText = discountText != null ? discountText : "";
    }

    public String getDiscountType() {
        return discountType;
    }

    public void setDiscountType(String discountType) {
        this.discountType = discountType != null ? discountType : "%";
    }

    public String getSurchargeText() {
        return surchargeText;
    }

    public void setSurchargeText(String surchargeText) {
        this.surchargeText = surchargeText != null ? surchargeText : "";
    }

    public String getSurchargeType() {
        return surchargeType;
    }

    public void setSurchargeType(String surchargeType) {
        this.surchargeType = surchargeType != null ? surchargeType : "%";
    }

    public String getCashPaidText() {
        return cashPaidText;
    }

    public void setCashPaidText(String cashPaidText) {
        this.cashPaidText = cashPaidText != null ? cashPaidText : "";
    }

    public String getBuyerDocText() {
        return buyerDocText;
    }

    public void setBuyerDocText(String buyerDocText) {
        this.buyerDocText = buyerDocText != null ? buyerDocText : "";
    }

    public boolean isEmitArca() {
        return emitArca;
    }

    public void setEmitArca(boolean emitArca) {
        this.emitArca = emitArca;
    }
}
