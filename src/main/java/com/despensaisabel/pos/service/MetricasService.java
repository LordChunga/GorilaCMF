package com.despensaisabel.pos.service;

import com.despensaisabel.pos.dao.MetricasDao;
import com.despensaisabel.pos.model.CategoryValuePoint;
import com.despensaisabel.pos.model.DailySalesPoint;
import com.despensaisabel.pos.model.MetricasKpis;
import com.despensaisabel.pos.model.ProductProfitPoint;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class MetricasService {

    private final MetricasDao metricasDao;

    public MetricasService(MetricasDao metricasDao) {
        this.metricasDao = metricasDao;
    }

    public MetricasKpis getKpis() {
        return metricasDao.getKpis();
    }

    public BigDecimal getIngresosPorFecha(LocalDate fecha, boolean mensual) {
        LocalDate target = fecha != null ? fecha : LocalDate.now();
        return metricasDao.getIngresosPorFecha(target, mensual);
    }

    public BigDecimal getGananciaNetaPorFecha(LocalDate fecha, boolean mensual) {
        LocalDate target = fecha != null ? fecha : LocalDate.now();
        return metricasDao.getGananciaNetaPorFecha(target, mensual);
    }

    public BigDecimal getGastosComprasPorFecha(LocalDate fecha, boolean mensual) {
        LocalDate target = fecha != null ? fecha : LocalDate.now();
        return metricasDao.getGastosComprasPorFecha(target, mensual);
    }

    public List<DailySalesPoint> getDailySalesLastDays(int days) {
        return metricasDao.getDailySalesLastDays(days);
    }

    public List<CategoryValuePoint> getSalesByPaymentMethod() {
        return metricasDao.getSalesByPaymentMethod();
    }

    public List<CategoryValuePoint> getTopProducts(int limit) {
        return metricasDao.getTopProducts(limit);
    }

    public List<ProductProfitPoint> getTopProfitProducts(int limit) {
        return metricasDao.getTopProfitProducts(limit);
    }
}
