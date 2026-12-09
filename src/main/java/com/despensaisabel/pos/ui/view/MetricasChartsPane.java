package com.despensaisabel.pos.ui.view;

import com.despensaisabel.pos.model.CategoryValuePoint;
import com.despensaisabel.pos.model.DailySalesPoint;
import com.despensaisabel.pos.model.ProductProfitPoint;
import com.despensaisabel.pos.ui.cell.CurrencyTableCell;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.List;

public class MetricasChartsPane extends VBox {

    private final BarChart<String, Number> dailyChart;
    private final PieChart paymentPieChart;
    private final BarChart<String, Number> topProductsChart;
    private final BarChart<String, Number> topProfitChart;
    private final ObservableList<ProductProfitPoint> topProfitRows = FXCollections.observableArrayList();

    public MetricasChartsPane() {
        setSpacing(0);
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
        this.dailyChart.setMinHeight(210);

        VBox topCard = new VBox(dailyChart);
        topCard.getStyleClass().add("pos-inner-card");
        topCard.setPadding(new Insets(10));

        // 2. Middle row: PieChart payment methods + BarChart top products by revenue
        this.paymentPieChart = new PieChart();
        this.paymentPieChart.setTitle("Distribución por Método de Pago");
        this.paymentPieChart.setAnimated(false);
        this.paymentPieChart.setLabelsVisible(true);
        this.paymentPieChart.setPrefHeight(230);
        this.paymentPieChart.setMinHeight(220);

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
        this.topProductsChart.setPrefHeight(230);
        this.topProductsChart.setMinHeight(220);

        VBox prodCard = new VBox(topProductsChart);
        prodCard.getStyleClass().add("pos-inner-card");
        prodCard.setPadding(new Insets(10));
        HBox.setHgrow(prodCard, Priority.ALWAYS);

        HBox middleRow = new HBox(14, pieCard, prodCard);

        // 3. Scrollable bottom section: Top Products by Net Profit (chart + table)
        Label profitTitle = new Label("Productos con Más Ganancia Neta");
        profitTitle.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        Label profitSub = new Label("Ranking histórico de productos que mayor ganancia real dejan (Ingresos menos Costo en ventas completadas).");
        profitSub.getStyleClass().add("muted-text");
        profitSub.setStyle("-fx-font-size: 12px;");
        profitSub.setWrapText(true);

        CategoryAxis profitX = new CategoryAxis();
        NumberAxis profitY = new NumberAxis();
        profitY.setLabel("Ganancia Neta ($)");
        this.topProfitChart = new BarChart<>(profitX, profitY);
        this.topProfitChart.setTitle("Top 10 Productos Más Rentables ($)");
        this.topProfitChart.setLegendVisible(false);
        this.topProfitChart.setAnimated(false);
        this.topProfitChart.setPrefHeight(240);
        this.topProfitChart.setMinHeight(220);

        TableView<ProductProfitPoint> profitTable = new TableView<>(topProfitRows);
        profitTable.setPrefHeight(260);
        profitTable.setMinHeight(220);
        profitTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        profitTable.setPlaceholder(new Label("Aún no hay ventas completadas con costo registrado para calcular ganancias."));

        TableColumn<ProductProfitPoint, String> nameCol = new TableColumn<>("Producto");
        nameCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().productoNombre()));

        TableColumn<ProductProfitPoint, String> qtyCol = new TableColumn<>("Cant. Vendida");
        qtyCol.setPrefWidth(105);
        qtyCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCantidadDisplay()));

        TableColumn<ProductProfitPoint, BigDecimal> revCol = new TableColumn<>("Ingresos");
        revCol.setPrefWidth(115);
        revCol.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().ingresos()));
        revCol.setCellFactory(col -> new CurrencyTableCell<>());

        TableColumn<ProductProfitPoint, BigDecimal> costCol = new TableColumn<>("Costo Total");
        costCol.setPrefWidth(115);
        costCol.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().costoTotal()));
        costCol.setCellFactory(col -> new CurrencyTableCell<>());

        TableColumn<ProductProfitPoint, BigDecimal> profitCol = new TableColumn<>("Ganancia Neta");
        profitCol.setPrefWidth(125);
        profitCol.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().gananciaNeta()));
        profitCol.setCellFactory(col -> new CurrencyTableCell<>(true));

        TableColumn<ProductProfitPoint, String> marginCol = new TableColumn<>("Margen");
        marginCol.setPrefWidth(80);
        marginCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getMargenDisplay()));

        profitTable.getColumns().addAll(List.of(nameCol, qtyCol, revCol, costCol, profitCol, marginCol));

        VBox profitCard = new VBox(10, profitTitle, profitSub, topProfitChart, profitTable);
        profitCard.getStyleClass().add("pos-inner-card");
        profitCard.setPadding(new Insets(14));

        VBox scrollContent = new VBox(14, topCard, middleRow, profitCard);
        scrollContent.setPadding(new Insets(0, 6, 12, 0));

        ScrollPane scrollPane = new ScrollPane(scrollContent);
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        getChildren().add(scrollPane);
    }

    public void updateCharts(
            List<DailySalesPoint> dailyPoints,
            List<CategoryValuePoint> paymentPoints,
            List<CategoryValuePoint> topProducts,
            List<ProductProfitPoint> topProfitProducts) {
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

        XYChart.Series<String, Number> profitSeries = new XYChart.Series<>();
        if (topProfitProducts != null) {
            topProfitRows.setAll(topProfitProducts);
            for (ProductProfitPoint p : topProfitProducts) {
                String shortName = p.productoNombre().length() > 14
                        ? p.productoNombre().substring(0, 13) + "…"
                        : p.productoNombre();
                profitSeries.getData().add(new XYChart.Data<>(shortName, p.gananciaNeta().doubleValue()));
            }
        } else {
            topProfitRows.clear();
        }
        topProfitChart.getData().setAll(List.of(profitSeries));
    }
}
