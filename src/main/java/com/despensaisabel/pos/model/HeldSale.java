package com.despensaisabel.pos.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class HeldSale {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final String id;
    private final LocalDateTime createdAt;
    private final String label;
    private final List<CartItem> items;
    private final Client client;
    private final String paymentMethod;
    private final String discountText;
    private final boolean discountIsPercent;
    private final String surchargeText;
    private final boolean surchargeIsPercent;

    public HeldSale(
            String id,
            LocalDateTime createdAt,
            String label,
            List<CartItem> items,
            Client client,
            String paymentMethod,
            String discountText,
            boolean discountIsPercent,
            String surchargeText,
            boolean surchargeIsPercent) {
        this.id = id;
        this.createdAt = createdAt;
        this.label = label;
        this.items = new ArrayList<>(items);
        this.client = client;
        this.paymentMethod = paymentMethod;
        this.discountText = discountText;
        this.discountIsPercent = discountIsPercent;
        this.surchargeText = surchargeText;
        this.surchargeIsPercent = surchargeIsPercent;
    }

    public String getId() {
        return id;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public String getTimeFormatted() {
        return createdAt != null ? createdAt.format(TIME_FMT) : "";
    }

    public String getLabel() {
        return label;
    }

    public List<CartItem> getItems() {
        return items;
    }

    public Client getClient() {
        return client;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public String getDiscountText() {
        return discountText;
    }

    public boolean isDiscountIsPercent() {
        return discountIsPercent;
    }

    public String getSurchargeText() {
        return surchargeText;
    }

    public boolean isSurchargeIsPercent() {
        return surchargeIsPercent;
    }

    public BigDecimal getSubtotal() {
        return items.stream()
                .map(CartItem::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public String getSummaryText() {
        int count = items.size();
        String clientName = client != null ? client.getNombre() : "Consumidor Final";
        return count + " ítem(s) — " + clientName;
    }
}
