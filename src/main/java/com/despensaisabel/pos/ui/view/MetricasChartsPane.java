package com.despensaisabel.pos.ui.view;

import com.despensaisabel.pos.model.CategoryValuePoint;
import com.despensaisabel.pos.model.ProductProfitPoint;
import com.despensaisabel.pos.ui.cell.CurrencyTableCell;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.List;

/**
 * Segunda vista de Métricas (estilo dashboard de análisis — Foto 2):
 * dos gráficos comparativos (Top Productos Más Vendidos y Top Rentabilidad) + tabla de detalle.
 */
public class MetricasChartsPane extends VBox {

    private final BarChart<String, Number> topProductsChart;
    private final BarChart<String, Number> topProfitChart;
    private final ObservableList<ProductProfitPoint> topProfitRows = FXCollections.observableArrayList();

    public MetricasChartsPane() {
        setSpacing(0);
        setPadding(new Insets(4, 0, 0, 0));

        // 1. Top 8 Productos Más Vendidos
        CategoryAxis prodX = new CategoryAxis();
        NumberAxis prodY = new NumberAxis();
        prodY.setLabel("Total vendido ($)");
        this.topProductsChart = new BarChart<>(prodX, prodY);
        this.topProductsChart.setLegendVisible(false);
        this.topProductsChart.setAnimated(false);
        this.topProductsChart.setPrefHeight(260);
        this.topProductsChart.setMinHeight(230);

        VBox topProductsCard = new VBox(8,
                buildCardHeader("Top 8 Productos Más Vendidos", "Ranking por facturación acumulada", "#5E42A6"),
                topProductsChart);
        topProductsCard.getStyleClass().add("metrics-card");

        // 2. Top 10 Productos Más Rentables ($)
        CategoryAxis profitX = new CategoryAxis();
        NumberAxis profitY = new NumberAxis();
        profitY.setLabel("Ganancia Neta ($)");
        this.topProfitChart = new BarChart<>(profitX, profitY);
        this.topProfitChart.setLegendVisible(false);
        this.topProfitChart.setAnimated(false);
        this.topProfitChart.setPrefHeight(260);
        this.topProfitChart.setMinHeight(230);

        VBox topProfitCard = new VBox(8,
                buildCardHeader("Top 10 Productos Más Rentables", "Ganancia neta real (Ingresos - Costo)", "#00E676"),
                topProfitChart);
        topProfitCard.getStyleClass().add("metrics-card");

        // Two-column dashboard grid (like Photo 2)
        GridPane chartsGrid = new GridPane();
        chartsGrid.setHgap(14);
        chartsGrid.setVgap(14);
        ColumnConstraints colLeft = new ColumnConstraints();
        colLeft.setPercentWidth(50);
        colLeft.setHgrow(Priority.ALWAYS);
        ColumnConstraints colRight = new ColumnConstraints();
        colRight.setPercentWidth(50);
        colRight.setHgrow(Priority.ALWAYS);
        chartsGrid.getColumnConstraints().addAll(colLeft, colRight);
        chartsGrid.add(topProductsCard, 0, 0);
        chartsGrid.add(topProfitCard, 1, 0);

        // 3. Profitability detail table
        TableView<ProductProfitPoint> profitTable = new TableView<>(topProfitRows);
        profitTable.setPrefHeight(280);
        profitTable.setMinHeight(230);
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

        VBox tableCard = new VBox(10,
                buildCardHeader("Detalle de Ganancia Neta por Producto",
                        "Desglose histórico de ingresos, costos y margen real en ventas completadas", "#38BDF8"),
                profitTable);
        tableCard.getStyleClass().add("metrics-card");

        VBox scrollContent = new VBox(14, chartsGrid, tableCard);
        scrollContent.setPadding(new Insets(0, 6, 12, 0));

        ScrollPane scrollPane = new ScrollPane(scrollContent);
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        getChildren().add(scrollPane);
    }

    public void updateSecondaryCharts(
            List<CategoryValuePoint> topProducts,
            List<ProductProfitPoint> topProfitProducts) {
        XYChart.Series<String, Number> prodSeries = new XYChart.Series<>();
        if (topProducts != null) {
            for (CategoryValuePoint p : topProducts) {
                String shortName = p.label().length() > 14 ? p.label().substring(0, 13) + "…" : p.label();
                prodSeries.getData().add(new XYChart.Data<>(shortName, p.value().doubleValue()));
            }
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

    private HBox buildCardHeader(String titleText, String subtitleText, String accentColor) {
        Region bar = new Region();
        bar.setMinSize(4, 18);
        bar.setPrefSize(4, 18);
        bar.setMaxSize(4, 18);
        bar.setStyle("-fx-background-color: " + accentColor + "; -fx-background-radius: 2;");

        Label title = new Label(titleText);
        title.setStyle("-fx-font-size: 14.5px; -fx-font-weight: bold;");

        Label sub = new Label(subtitleText);
        sub.getStyleClass().add("muted-text");
        sub.setStyle("-fx-font-size: 11px;");
        sub.setWrapText(true);

        VBox texts = new VBox(1, title, sub);
        HBox row = new HBox(10, bar, texts);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }
}
