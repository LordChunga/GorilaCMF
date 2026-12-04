package com.despensaisabel.pos.ui.view;

import com.despensaisabel.pos.model.CategoryValuePoint;
import com.despensaisabel.pos.model.DailySalesPoint;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;

public class MetricasChartsPane extends VBox {

    private final BarChart<String, Number> dailyChart;
    private final PieChart paymentPieChart;
    private final BarChart<String, Number> topProductsChart;

    public MetricasChartsPane() {
        setSpacing(14);
        setPadding(new Insets(4, 0, 0, 0));

        // 1. Daily sales BarChart (last 14 days)
        CategoryAxis dayX = new CategoryAxis();
        NumberAxis dayY = new NumberAxis();
        dayY.setLabel("Ingresos ($)");
        this.dailyChart = new BarChart<>(dayX, dayY);
        this.dailyChart.setTitle("Ingresos Diarios (Últimos 14 días)");
        this.dailyChart.setLegendVisible(false);
        this.dailyChart.setAnimated(false);
        this.dailyChart.setPrefHeight(220);

        VBox topCard = new VBox(dailyChart);
        topCard.getStyleClass().add("pos-inner-card");
        topCard.setPadding(new Insets(10));
        VBox.setVgrow(topCard, Priority.ALWAYS);

        // 2. Bottom row: PieChart payment methods + BarChart top products
        this.paymentPieChart = new PieChart();
        this.paymentPieChart.setTitle("Distribución por Método de Pago");
        this.paymentPieChart.setAnimated(false);
        this.paymentPieChart.setLabelsVisible(true);
        this.paymentPieChart.setPrefHeight(220);

        VBox pieCard = new VBox(paymentPieChart);
        pieCard.getStyleClass().add("pos-inner-card");
        pieCard.setPadding(new Insets(10));
        HBox.setHgrow(pieCard, Priority.ALWAYS);

        CategoryAxis prodX = new CategoryAxis();
        NumberAxis prodY = new NumberAxis();
        prodY.setLabel("Total vendido ($)");
        this.topProductsChart = new BarChart<>(prodX, prodY);
        this.topProductsChart.setTitle("Top 8 Productos Más Vendidos");
        this.topProductsChart.setLegendVisible(false);
        this.topProductsChart.setAnimated(false);
        this.topProductsChart.setPrefHeight(220);

        VBox prodCard = new VBox(topProductsChart);
        prodCard.getStyleClass().add("pos-inner-card");
        prodCard.setPadding(new Insets(10));
        HBox.setHgrow(prodCard, Priority.ALWAYS);

        HBox bottomRow = new HBox(14, pieCard, prodCard);
        VBox.setVgrow(bottomRow, Priority.ALWAYS);

        getChildren().addAll(topCard, bottomRow);
    }

    public void updateCharts(
            List<DailySalesPoint> dailyPoints,
            List<CategoryValuePoint> paymentPoints,
            List<CategoryValuePoint> topProducts) {
        XYChart.Series<String, Number> dailySeries = new XYChart.Series<>();
        for (DailySalesPoint p : dailyPoints) {
            dailySeries.getData().add(new XYChart.Data<>(p.label(), p.total().doubleValue()));
        }
        dailyChart.getData().setAll(List.of(dailySeries));

        ObservableList<PieChart.Data> pieData = FXCollections.observableArrayList();
        for (CategoryValuePoint p : paymentPoints) {
            if (p.value().signum() > 0) {
                pieData.add(new PieChart.Data(p.label(), p.value().doubleValue()));
            }
        }
        paymentPieChart.setData(pieData);

        XYChart.Series<String, Number> prodSeries = new XYChart.Series<>();
        for (CategoryValuePoint p : topProducts) {
            String shortName = p.label().length() > 14 ? p.label().substring(0, 13) + "…" : p.label();
            prodSeries.getData().add(new XYChart.Data<>(shortName, p.value().doubleValue()));
        }
        topProductsChart.getData().setAll(List.of(prodSeries));
    }
}
