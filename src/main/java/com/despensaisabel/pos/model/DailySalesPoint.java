package com.despensaisabel.pos.model;

import java.math.BigDecimal;

public record DailySalesPoint(String label, BigDecimal total, int count) {
}
