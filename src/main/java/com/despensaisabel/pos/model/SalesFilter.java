package com.despensaisabel.pos.model;

import java.time.LocalDate;

public record SalesFilter(
        String searchText,
        LocalDate fromDate,
        LocalDate toDate,
        String metodoPago,
        String estado) {

    public static SalesFilter empty() {
        return new SalesFilter("", null, null, "Todos", "Todos");
    }
}
