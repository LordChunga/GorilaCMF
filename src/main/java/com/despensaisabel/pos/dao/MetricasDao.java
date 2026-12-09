package com.despensaisabel.pos.dao;

import com.despensaisabel.pos.model.CategoryValuePoint;
import com.despensaisabel.pos.model.DailySalesPoint;
import com.despensaisabel.pos.model.MetricasKpis;
import com.despensaisabel.pos.model.ProductProfitPoint;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface MetricasDao {

    MetricasKpis getKpis();

    BigDecimal getIngresosPorFecha(LocalDate fecha, boolean mensual);

    BigDecimal getGananciaNetaPorFecha(LocalDate fecha, boolean mensual);

    BigDecimal getGastosComprasPorFecha(LocalDate fecha, boolean mensual);

    List<DailySalesPoint> getDailySalesLastDays(int days);

    List<CategoryValuePoint> getSalesByPaymentMethod();

    List<CategoryValuePoint> getTopProducts(int limit);

    List<ProductProfitPoint> getTopProfitProducts(int limit);
}
