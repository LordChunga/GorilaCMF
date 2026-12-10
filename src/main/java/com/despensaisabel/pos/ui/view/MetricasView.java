package com.despensaisabel.pos.ui.view;

import com.despensaisabel.pos.model.CategoryValuePoint;
import com.despensaisabel.pos.model.DailySalesPoint;
import com.despensaisabel.pos.model.PaymentEntry;
import com.despensaisabel.pos.model.ProductProfitPoint;
import com.despensaisabel.pos.model.SalesFilter;
import com.despensaisabel.pos.model.Venta;
import com.despensaisabel.pos.model.VentaDetalle;
import com.despensaisabel.pos.ui.AppStateController;
import com.despensaisabel.pos.ui.cell.CurrencyTableCell;
import com.despensaisabel.pos.ui.cell.SaleActionsMenuCell;
import com.despensaisabel.pos.ui.cell.SaleDetailButtonCell;
import com.despensaisabel.pos.ui.cell.SaleStatusBadgeCell;
import com.despensaisabel.pos.ui.dialog.SaleDetailsDialog;
import com.despensaisabel.pos.ui.util.AsyncRunner;
import com.despensaisabel.pos.ui.util.CurrencyFormatter;
import com.despensaisabel.pos.ui.util.GlyphFactory;
import com.despensaisabel.pos.ui.util.UiButtonHelper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.AreaChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.FileChooser;

import java.io.File;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class MetricasView extends VBox {

    private static final String[] PIE_PALETTE = {
            "#5E42A6", "#00E676", "#38BDF8", "#F97316", "#FBBF24", "#F87171", "#A78BFA"
    };

    private final AppStateController controller;
    private final ObservableList<Venta> ventas = FXCollections.observableArrayList();

    private final Label totalVentasVal = new Label("0");
    private final Label ingresosVal = new Label(CurrencyFormatter.format(BigDecimal.ZERO));
    private final Label gananciaVal = new Label(CurrencyFormatter.format(BigDecimal.ZERO));
    private final Label gastosComprasVal = new Label(CurrencyFormatter.format(BigDecimal.ZERO));
    private final Label popularVal = new Label("-");

    private final DatePicker ingresosDatePicker = new DatePicker(LocalDate.now());
    private final ComboBox<String> ingresosPeriodCombo = new ComboBox<>(FXCollections.observableArrayList("Día", "Mes"));

    private final DatePicker gananciaDatePicker = new DatePicker(LocalDate.now());
    private final ComboBox<String> gananciaPeriodCombo = new ComboBox<>(FXCollections.observableArrayList("Día", "Mes"));

    private final DatePicker comprasDatePicker = new DatePicker(LocalDate.now());
    private final ComboBox<String> comprasPeriodCombo = new ComboBox<>(FXCollections.observableArrayList("Día", "Mes"));

    private final Label sectionStatusLabel = new Label("Listo.");
    private final Label filteredTotalLabel = new Label("Total filtrado: $ 0,00");
    private final Label summaryTotalVal = new Label(CurrencyFormatter.format(BigDecimal.ZERO));
    private final Label summaryCountVal = new Label("0");
    private final Label summaryAvgVal = new Label(CurrencyFormatter.format(BigDecimal.ZERO));

    // Photo 1 primary overview charts (Donut + Daily Sales Line/Area)
    private final PieChart paymentDonutChart = new PieChart();
    private final Label donutCenterVal = new Label("0");
    private final VBox paymentLegendBox = new VBox(6);
    private final AreaChart<String, Number> dailySalesChart;

    // Advanced Filters
    private final TextField searchField = new TextField();
    private final DatePicker fromDatePicker = new DatePicker();
    private final DatePicker toDatePicker = new DatePicker();
    private final ComboBox<String> methodFilterCombo = new ComboBox<>(FXCollections.observableArrayList(
            "Todos", "Efectivo", "Débito", "Crédito", "Transferencia", "QR / Billetera digital", "Cuenta Corriente", "Mixto"));
    private final ComboBox<String> statusFilterCombo = new ComboBox<>(FXCollections.observableArrayList(
            "Todos", "Completada", "Pendiente", "En Deuda", "Cancelada"));

    // Sub-tabs (Resumen y Ventas [Foto 1] | Gráficos y Rentabilidad [Foto 2])
    private final Button salesTabBtn = new Button("Resumen y Ventas");
    private final Button chartsTabBtn = new Button("Gráficos y Rentabilidad");
    private final StackPane subTabContent = new StackPane();

    private final Node overviewPane;
    private final MetricasChartsPane chartsPane = new MetricasChartsPane();

    public MetricasView(AppStateController controller) {
        this.controller = controller;
        setSpacing(12);

        CategoryAxis dayX = new CategoryAxis();
        NumberAxis dayY = new NumberAxis();
        dayY.setLabel("Ingresos ($)");
        this.dailySalesChart = new AreaChart<>(dayX, dayY);
        this.dailySalesChart.setLegendVisible(false);
        this.dailySalesChart.setAnimated(false);
        this.dailySalesChart.setCreateSymbols(true);
        this.dailySalesChart.setPrefHeight(225);
        this.dailySalesChart.setMinHeight(210);

        // Header
        Label title = new Label("Métricas");
        title.getStyleClass().add("page-title");
        Label subtitle = new Label("Resumen de ventas, ingresos, gastos en compras y tendencias del negocio.");
        subtitle.getStyleClass().add("muted-text");
        subtitle.setWrapText(true);
        VBox titleBox = new VBox(4, title, subtitle);
        titleBox.setMinWidth(180);
        HBox.setHgrow(titleBox, Priority.ALWAYS);

        Button refreshBtn = new Button("\u21BB Actualizar");
        refreshBtn.getStyleClass().add("primary-button");
        UiButtonHelper.noTruncate(refreshBtn);
        refreshBtn.setOnAction(e -> refresh());

        HBox header = new HBox(10, titleBox, refreshBtn);
        header.setAlignment(Pos.CENTER_LEFT);

        // 5 KPI Cards (incluye Gastos en Compras)
        HBox kpiRow = new HBox(10,
                buildTotalVentasCard(),
                buildIngresosCard(),
                buildGananciaCard(),
                buildGastosComprasCard(),
                buildPopularCard());
        kpiRow.setFillHeight(true);

        // Sub-tabs panel
        VBox mainPanel = new VBox(12);
        mainPanel.getStyleClass().add("kpi-card");
        mainPanel.setPadding(new Insets(14));
        VBox.setVgrow(mainPanel, Priority.ALWAYS);

        this.overviewPane = buildOverviewSalesPane();

        salesTabBtn.getStyleClass().add("subtab-button");
        chartsTabBtn.getStyleClass().add("subtab-button");
        UiButtonHelper.preventTruncation(salesTabBtn, chartsTabBtn);

        salesTabBtn.setOnAction(e -> selectSubTab(0, overviewPane));
        chartsTabBtn.setOnAction(e -> {
            selectSubTab(1, chartsPane);
            refreshCharts();
        });

        Region tabSpacer = new Region();
        HBox.setHgrow(tabSpacer, Priority.ALWAYS);
        filteredTotalLabel.getStyleClass().add("total-text");
        filteredTotalLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: bold;");
        filteredTotalLabel.setMinWidth(Region.USE_PREF_SIZE);

        FlowPane tabButtons = UiButtonHelper.createActionBar(8, 6, salesTabBtn, chartsTabBtn);
        HBox subTabBar = new HBox(8, tabButtons, tabSpacer, filteredTotalLabel);
        subTabBar.setAlignment(Pos.CENTER_LEFT);

        VBox.setVgrow(subTabContent, Priority.ALWAYS);
        mainPanel.getChildren().addAll(subTabBar, subTabContent);

        getChildren().addAll(header, kpiRow, mainPanel);
        selectSubTab(0, overviewPane);
    }

    public void refresh() {
        AsyncRunner.run(
                () -> controller.getServices().getMetricasService().getKpis(),
                kpis -> {
                    totalVentasVal.setText(String.valueOf(kpis.getTotalVentas()));
                    popularVal.setText(kpis.getProductoMasPopular());
                },
                ex -> sectionStatusLabel.setText("Error al cargar KPIs: " + ex.getMessage())
        );

        refreshIngresos();
        refreshGanancia();
        refreshGastosCompras();
        refreshSalesTable();
        refreshCharts();
    }

    private void selectSubTab(int idx, Node content) {
        Button[] btns = {salesTabBtn, chartsTabBtn};
        for (int i = 0; i < btns.length; i++) {
            btns[i].getStyleClass().remove("subtab-button-active");
            if (i == idx) {
                btns[i].getStyleClass().add("subtab-button-active");
            }
        }
        subTabContent.getChildren().setAll(content);
    }

    /**
     * Vista 1 (estilo Foto 1):
     * - Fila superior: Gráfico de torta/dona (Métodos de Pago) + Gráfico de Venta Diaria (Area/Line)
     * - Sección inferior: Resumen + Filtros + Lista completa de lo vendido
     */
    private Node buildOverviewSalesPane() {
        // 1. Donut chart card (left ~40%)
        paymentDonutChart.setLegendVisible(false);
        paymentDonutChart.setLabelsVisible(false);
        paymentDonutChart.setAnimated(false);
        paymentDonutChart.setMinSize(168, 168);
        paymentDonutChart.setPrefSize(168, 168);
        paymentDonutChart.setMaxSize(168, 168);
        paymentDonutChart.setPadding(Insets.EMPTY);

        Circle donutHole = new Circle(42);
        donutHole.getStyleClass().add("donut-hole");
        donutCenterVal.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #FFFFFF;");
        Label donutCenterSub = new Label("medios");
        donutCenterSub.getStyleClass().add("muted-text");
        donutCenterSub.setStyle("-fx-font-size: 10px;");
        VBox donutCenter = new VBox(0, donutCenterVal, donutCenterSub);
        donutCenter.setAlignment(Pos.CENTER);

        StackPane donutStack = new StackPane(paymentDonutChart, donutHole, donutCenter);
        donutStack.setMinSize(168, 168);
        donutStack.setPrefSize(168, 168);
        donutStack.setMaxSize(168, 168);

        paymentLegendBox.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(paymentLegendBox, Priority.ALWAYS);

        HBox donutBody = new HBox(12, donutStack, paymentLegendBox);
        donutBody.setAlignment(Pos.CENTER_LEFT);
        VBox.setVgrow(donutBody, Priority.ALWAYS);

        VBox donutCard = new VBox(10,
                buildMetricsCardHeader("Ventas por Método de Pago", "Distribución porcentual", "#5E42A6"),
                donutBody);
        donutCard.getStyleClass().add("metrics-card");

        // 2. Daily sales trend card (right ~60%)
        VBox dailyCard = new VBox(8,
                buildMetricsCardHeader("Venta Diaria", "Evolución de ingresos — últimos 14 días", "#00E676"),
                dailySalesChart);
        dailyCard.getStyleClass().add("metrics-card");

        GridPane topChartsGrid = new GridPane();
        topChartsGrid.setHgap(14);
        topChartsGrid.setVgap(12);
        ColumnConstraints colLeft = new ColumnConstraints();
        colLeft.setPercentWidth(40);
        colLeft.setHgrow(Priority.ALWAYS);
        ColumnConstraints colRight = new ColumnConstraints();
        colRight.setPercentWidth(60);
        colRight.setHgrow(Priority.ALWAYS);
        topChartsGrid.getColumnConstraints().addAll(colLeft, colRight);
        topChartsGrid.add(donutCard, 0, 0);
        topChartsGrid.add(dailyCard, 1, 0);

        // 3. Bottom sold list card (like Photo 1 bottom table + summary strip)
        VBox salesCard = new VBox(10);
        salesCard.getStyleClass().add("metrics-card");

        HBox summaryStrip = new HBox(24,
                buildSummaryMetric("Total Filtrado", summaryTotalVal, "#00E676"),
                buildSummaryMetric("Ventas", summaryCountVal, "#FFFFFF"),
                buildSummaryMetric("Ticket Promedio", summaryAvgVal, "#38BDF8"));
        summaryStrip.setAlignment(Pos.CENTER_LEFT);
        summaryStrip.setPadding(new Insets(4, 0, 4, 0));

        fromDatePicker.setPromptText("Desde");
        fromDatePicker.setPrefWidth(120);
        toDatePicker.setPromptText("Hasta");
        toDatePicker.setPrefWidth(120);

        methodFilterCombo.setValue("Todos");
        methodFilterCombo.getStyleClass().add("compact-combo");
        methodFilterCombo.setPrefWidth(135);

        statusFilterCombo.setValue("Todos");
        statusFilterCombo.getStyleClass().add("compact-combo");
        statusFilterCombo.setPrefWidth(120);

        Button clearFiltersBtn = new Button("Limpiar");
        clearFiltersBtn.getStyleClass().add("pos-secondary-button");
        clearFiltersBtn.setStyle("-fx-padding: 5 10 5 10; -fx-min-height: 30; -fx-font-size: 12px;");
        clearFiltersBtn.setOnAction(e -> {
            searchField.clear();
            fromDatePicker.setValue(null);
            toDatePicker.setValue(null);
            methodFilterCombo.setValue("Todos");
            statusFilterCombo.setValue("Todos");
            refreshSalesTable();
        });

        Button exportCsvBtn = new Button("Exportar CSV");
        exportCsvBtn.getStyleClass().add("pos-secondary-button");
        exportCsvBtn.setStyle("-fx-padding: 5 10 5 10; -fx-min-height: 30; -fx-font-size: 12px;");
        exportCsvBtn.setOnAction(e -> exportFilteredSalesCsv());

        fromDatePicker.valueProperty().addListener((o, a, b) -> refreshSalesTable());
        toDatePicker.valueProperty().addListener((o, a, b) -> refreshSalesTable());
        methodFilterCombo.valueProperty().addListener((o, a, b) -> refreshSalesTable());
        statusFilterCombo.valueProperty().addListener((o, a, b) -> refreshSalesTable());

        HBox searchBar = new HBox(8);
        searchBar.getStyleClass().add("search-box-container-alt");
        Label searchIcon = GlyphFactory.create("\uE721", 14, "#B6B6C3");
        searchField.setPromptText("Buscar factura, cliente o método...");
        searchField.getStyleClass().add("transparent-input");
        HBox.setHgrow(searchField, Priority.ALWAYS);
        searchField.textProperty().addListener((o, a, b) -> refreshSalesTable());
        searchBar.getChildren().addAll(searchIcon, searchField);

        FlowPane filterControls = UiButtonHelper.createActionBar(
                8, 6, fromDatePicker, toDatePicker, methodFilterCombo, statusFilterCombo, clearFiltersBtn, exportCsvBtn);
        VBox filtersRow = new VBox(8, searchBar, filterControls);

        sectionStatusLabel.getStyleClass().add("muted-text");
        sectionStatusLabel.setStyle("-fx-font-size: 11px;");

        TableView<Venta> table = buildSalesTable();
        table.setMinHeight(290);
        table.setPrefHeight(340);

        salesCard.getChildren().addAll(
                buildMetricsCardHeader("Lista de Ventas Realizadas", "Historial detallado con comprobantes y acciones", "#38BDF8"),
                summaryStrip,
                filtersRow,
                sectionStatusLabel,
                table
        );

        VBox scrollContent = new VBox(14, topChartsGrid, salesCard);
        scrollContent.setPadding(new Insets(0, 6, 12, 0));

        ScrollPane scroll = new ScrollPane(scrollContent);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        return scroll;
    }

    private VBox buildSummaryMetric(String labelText, Label valueLabel, String valueColor) {
        Label lbl = new Label(labelText);
        lbl.getStyleClass().add("muted-text");
        lbl.setStyle("-fx-font-size: 11px;");
        valueLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: " + valueColor + ";");
        return new VBox(2, lbl, valueLabel);
    }

    private HBox buildMetricsCardHeader(String titleText, String subtitleText, String accentColor) {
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

    private void updatePrimaryCharts(List<DailySalesPoint> dailyPoints, List<CategoryValuePoint> paymentPoints) {
        XYChart.Series<String, Number> dailySeries = new XYChart.Series<>();
        if (dailyPoints != null) {
            for (DailySalesPoint p : dailyPoints) {
                dailySeries.getData().add(new XYChart.Data<>(p.label(), p.total().doubleValue()));
            }
        }
        dailySalesChart.getData().setAll(List.of(dailySeries));

        ObservableList<PieChart.Data> pieData = FXCollections.observableArrayList();
        paymentLegendBox.getChildren().clear();

        List<CategoryValuePoint> activePoints = paymentPoints == null ? List.of() : paymentPoints.stream()
                .filter(p -> p.value() != null && p.value().signum() > 0)
                .toList();

        BigDecimal totalPie = activePoints.stream()
                .map(CategoryValuePoint::value)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        donutCenterVal.setText(String.valueOf(activePoints.size()));

        if (activePoints.isEmpty()) {
            Label emptyLbl = new Label("Sin ventas registradas aún.");
            emptyLbl.getStyleClass().add("muted-text");
            emptyLbl.setStyle("-fx-font-size: 12px;");
            paymentLegendBox.getChildren().add(emptyLbl);
        } else {
            for (int i = 0; i < activePoints.size(); i++) {
                CategoryValuePoint p = activePoints.get(i);
                pieData.add(new PieChart.Data(p.label(), p.value().doubleValue()));

                String colorHex = PIE_PALETTE[i % PIE_PALETTE.length];
                Circle dot = new Circle(5, Color.web(colorHex));

                double pct = totalPie.signum() > 0
                        ? p.value().multiply(new BigDecimal("100")).divide(totalPie, 1, RoundingMode.HALF_UP).doubleValue()
                        : 0.0;

                Label nameLbl = new Label(p.label());
                nameLbl.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #E8EAED;");
                HBox.setHgrow(nameLbl, Priority.ALWAYS);

                Label pctLbl = new Label(String.format("%.1f%%", pct));
                pctLbl.setStyle("-fx-font-size: 11.5px; -fx-font-weight: bold; -fx-text-fill: " + colorHex + ";");
                pctLbl.setMinWidth(Region.USE_PREF_SIZE);

                HBox legendRow = new HBox(7, dot, nameLbl, pctLbl);
                legendRow.setAlignment(Pos.CENTER_LEFT);
                paymentLegendBox.getChildren().add(legendRow);
            }
        }
        paymentDonutChart.setData(pieData);
    }

    private VBox buildTotalVentasCard() {
        VBox card = createBaseKpiCard();
        StackPane iconBox = createIconBox("\uE8C3", "#2A2A40", "#818CF8");
        totalVentasVal.setStyle("-fx-font-size: 24px; -fx-font-weight: bold;");
        Label lbl = mutedLabel("Total de Ventas");
        card.getChildren().addAll(iconBox, totalVentasVal, lbl);
        return card;
    }

    private VBox buildIngresosCard() {
        VBox card = createBaseKpiCard();
        StackPane iconBox = createIconBox("\uE8D1", "#1A3020", "#00E676");
        ingresosVal.getStyleClass().add("total-text");
        ingresosVal.setStyle("-fx-font-size: 19px; -fx-font-weight: bold;");
        Label lbl = mutedLabel("Ingresos");

        ingresosPeriodCombo.setValue("Día");
        ingresosPeriodCombo.getStyleClass().add("compact-combo");
        ingresosPeriodCombo.setPrefWidth(62);
        ingresosDatePicker.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(ingresosDatePicker, Priority.ALWAYS);

        ingresosDatePicker.valueProperty().addListener((o, a, b) -> refreshIngresos());
        ingresosPeriodCombo.valueProperty().addListener((o, a, b) -> refreshIngresos());

        HBox filters = new HBox(5, ingresosDatePicker, ingresosPeriodCombo);
        filters.setAlignment(Pos.CENTER_LEFT);

        card.getChildren().addAll(iconBox, ingresosVal, lbl, filters);
        return card;
    }

    private VBox buildGananciaCard() {
        VBox card = createBaseKpiCard();
        StackPane iconBox = createIconBox("\uE129", "#1A2840", "#38BDF8");
        gananciaVal.getStyleClass().add("sky-text");
        gananciaVal.setStyle("-fx-font-size: 19px; -fx-font-weight: bold;");
        Label lbl = mutedLabel("Ganancia Neta");

        gananciaPeriodCombo.setValue("Día");
        gananciaPeriodCombo.getStyleClass().add("compact-combo");
        gananciaPeriodCombo.setPrefWidth(62);
        gananciaDatePicker.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(gananciaDatePicker, Priority.ALWAYS);

        gananciaDatePicker.valueProperty().addListener((o, a, b) -> refreshGanancia());
        gananciaPeriodCombo.valueProperty().addListener((o, a, b) -> refreshGanancia());

        HBox filters = new HBox(5, gananciaDatePicker, gananciaPeriodCombo);
        filters.setAlignment(Pos.CENTER_LEFT);

        card.getChildren().addAll(iconBox, gananciaVal, lbl, filters);
        return card;
    }

    private VBox buildGastosComprasCard() {
        VBox card = createBaseKpiCard();
        StackPane iconBox = createIconBox("\uE7BF", "#3A1C24", "#F87171");
        gastosComprasVal.setStyle("-fx-font-size: 19px; -fx-font-weight: bold; -fx-text-fill: #F87171;");
        Label lbl = mutedLabel("Gastos Compras");

        comprasPeriodCombo.setValue("Día");
        comprasPeriodCombo.getStyleClass().add("compact-combo");
        comprasPeriodCombo.setPrefWidth(62);
        comprasDatePicker.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(comprasDatePicker, Priority.ALWAYS);

        comprasDatePicker.valueProperty().addListener((o, a, b) -> refreshGastosCompras());
        comprasPeriodCombo.valueProperty().addListener((o, a, b) -> refreshGastosCompras());

        HBox filters = new HBox(5, comprasDatePicker, comprasPeriodCombo);
        filters.setAlignment(Pos.CENTER_LEFT);

        card.getChildren().addAll(iconBox, gastosComprasVal, lbl, filters);
        return card;
    }

    private VBox buildPopularCard() {
        VBox card = createBaseKpiCard();
        StackPane iconBox = createIconBox("\uE734", "#2A1A10", "#FB923C");
        popularVal.setStyle("-fx-font-size: 17px; -fx-font-weight: bold;");
        popularVal.setWrapText(false);
        Label lbl = mutedLabel("Más Popular");
        card.getChildren().addAll(iconBox, popularVal, lbl);
        return card;
    }

    private TableView<Venta> buildSalesTable() {
        TableView<Venta> table = new TableView<>(ventas);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("No hay ventas para los filtros seleccionados."));

        TableColumn<Venta, String> idCol = new TableColumn<>("ID");
        idCol.setPrefWidth(95);
        idCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getInvoiceNumber()));

        TableColumn<Venta, String> fechaCol = new TableColumn<>("Fecha");
        fechaCol.setPrefWidth(120);
        fechaCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getFechaFormatted()));

        TableColumn<Venta, String> clientCol = new TableColumn<>("Cliente");
        clientCol.setPrefWidth(135);
        clientCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCliente()));

        TableColumn<Venta, String> metodoCol = new TableColumn<>("Método Pago");
        metodoCol.setPrefWidth(145);
        metodoCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getMetodoPago()));

        TableColumn<Venta, BigDecimal> totalCol = new TableColumn<>("Total");
        totalCol.setPrefWidth(105);
        totalCol.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getTotal()));
        totalCol.setCellFactory(col -> new CurrencyTableCell<>(true));

        TableColumn<Venta, String> fiscalCol = new TableColumn<>("ARCA / Fiscal");
        fiscalCol.setPrefWidth(135);
        fiscalCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getFiscalDisplayLabel()));

        TableColumn<Venta, Void> detailCol = new TableColumn<>("Ticket");
        detailCol.setPrefWidth(68);
        detailCol.setMinWidth(58);
        detailCol.setCellFactory(col -> new SaleDetailButtonCell(this::showSaleDetails));

        TableColumn<Venta, String> estadoCol = new TableColumn<>("Estado");
        estadoCol.setPrefWidth(110);
        estadoCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getEstado()));
        estadoCol.setCellFactory(col -> new SaleStatusBadgeCell());

        TableColumn<Venta, Void> actionsCol = new TableColumn<>("");
        actionsCol.setPrefWidth(48);
        actionsCol.setMinWidth(44);
        actionsCol.setCellFactory(col -> new SaleActionsMenuCell(
                this::acceptTransfer,
                this::retryArcaInvoice,
                this::cancelSale,
                this::deleteSale
        ));

        table.getColumns().addAll(List.of(idCol, fechaCol, clientCol, metodoCol, totalCol, fiscalCol, detailCol, estadoCol, actionsCol));
        return table;
    }

    private void refreshIngresos() {
        LocalDate date = ingresosDatePicker.getValue();
        boolean mensual = "Mes".equals(ingresosPeriodCombo.getValue());
        AsyncRunner.run(
                () -> controller.getServices().getMetricasService().getIngresosPorFecha(date, mensual),
                val -> ingresosVal.setText(CurrencyFormatter.format(val)),
                ex -> sectionStatusLabel.setText("Error al cargar ingresos: " + ex.getMessage())
        );
    }

    private void refreshGanancia() {
        LocalDate date = gananciaDatePicker.getValue();
        boolean mensual = "Mes".equals(gananciaPeriodCombo.getValue());
        AsyncRunner.run(
                () -> controller.getServices().getMetricasService().getGananciaNetaPorFecha(date, mensual),
                val -> gananciaVal.setText(CurrencyFormatter.format(val)),
                ex -> sectionStatusLabel.setText("Error al cargar ganancia: " + ex.getMessage())
        );
    }

    private void refreshGastosCompras() {
        LocalDate date = comprasDatePicker.getValue();
        boolean mensual = "Mes".equals(comprasPeriodCombo.getValue());
        AsyncRunner.run(
                () -> controller.getServices().getMetricasService().getGastosComprasPorFecha(date, mensual),
                val -> gastosComprasVal.setText(CurrencyFormatter.format(val)),
                ex -> sectionStatusLabel.setText("Error al cargar gastos en compras: " + ex.getMessage())
        );
    }

    private void refreshSalesTable() {
        SalesFilter filter = new SalesFilter(
                searchField.getText(),
                fromDatePicker.getValue(),
                toDatePicker.getValue(),
                methodFilterCombo.getValue(),
                statusFilterCombo.getValue()
        );
        AsyncRunner.run(
                () -> controller.getServices().getVentaService().getVentas(filter),
                rows -> {
                    ventas.setAll(rows);
                    List<Venta> activeRows = rows.stream()
                            .filter(v -> !"Cancelada".equals(v.getEstado()))
                            .toList();
                    BigDecimal sum = activeRows.stream()
                            .map(Venta::getTotal)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    BigDecimal avg = activeRows.isEmpty()
                            ? BigDecimal.ZERO
                            : sum.divide(BigDecimal.valueOf(activeRows.size()), 2, RoundingMode.HALF_UP);

                    filteredTotalLabel.setText("Total filtrado: " + CurrencyFormatter.format(sum) + " (" + rows.size() + ")");
                    summaryTotalVal.setText(CurrencyFormatter.format(sum));
                    summaryCountVal.setText(String.valueOf(activeRows.size()));
                    summaryAvgVal.setText(CurrencyFormatter.format(avg));
                    sectionStatusLabel.setText("Mostrando " + rows.size() + " venta(s).");
                },
                ex -> sectionStatusLabel.setText("Error al cargar ventas: " + ex.getMessage())
        );
    }

    private void refreshCharts() {
        AsyncRunner.run(
                () -> {
                    List<DailySalesPoint> daily = controller.getServices().getMetricasService().getDailySalesLastDays(14);
                    List<CategoryValuePoint> byMethod = controller.getServices().getMetricasService().getSalesByPaymentMethod();
                    List<CategoryValuePoint> top = controller.getServices().getMetricasService().getTopProducts(8);
                    List<ProductProfitPoint> topProfit = controller.getServices().getMetricasService().getTopProfitProducts(10);
                    return List.of(daily, byMethod, top, topProfit);
                },
                bundle -> {
                    @SuppressWarnings("unchecked")
                    List<DailySalesPoint> daily = (List<DailySalesPoint>) bundle.get(0);
                    @SuppressWarnings("unchecked")
                    List<CategoryValuePoint> byMethod = (List<CategoryValuePoint>) bundle.get(1);
                    @SuppressWarnings("unchecked")
                    List<CategoryValuePoint> top = (List<CategoryValuePoint>) bundle.get(2);
                    @SuppressWarnings("unchecked")
                    List<ProductProfitPoint> topProfit = (List<ProductProfitPoint>) bundle.get(3);
                    updatePrimaryCharts(daily, byMethod);
                    chartsPane.updateSecondaryCharts(top, topProfit);
                },
                ex -> sectionStatusLabel.setText("Error al cargar gráficos: " + ex.getMessage())
        );
    }

    private void showSaleDetails(Venta venta) {
        AsyncRunner.run(
                () -> {
                    List<VentaDetalle> detalles = controller.getServices().getVentaService().getVentaDetalles(venta.getId());
                    List<PaymentEntry> pagos = controller.getServices().getVentaService().getPagosByVentaId(venta.getId());
                    return List.of(detalles, pagos);
                },
                result -> {
                    @SuppressWarnings("unchecked")
                    List<VentaDetalle> detalles = (List<VentaDetalle>) result.get(0);
                    @SuppressWarnings("unchecked")
                    List<PaymentEntry> pagos = (List<PaymentEntry>) result.get(1);
                    SaleDetailsDialog dialog = new SaleDetailsDialog(controller, venta, detalles, pagos, controller::closeModal);
                    controller.showModal(dialog, true);
                },
                ex -> sectionStatusLabel.setText("Error al cargar detalle: " + ex.getMessage())
        );
    }

    private void acceptTransfer(Venta venta) {
        try {
            controller.getServices().getVentaService().aceptarTransferencia(venta);
            controller.setStatus("Transferencia " + venta.getInvoiceNumber() + " aceptada.");
            refresh();
        } catch (Exception ex) {
            controller.setStatus(ex.getMessage());
        }
    }

    private void retryArcaInvoice(Venta venta) {
        sectionStatusLabel.setText("Reintentando facturación ARCA para " + venta.getInvoiceNumber() + "...");
        controller.setStatus("Conectando con ARCA para " + venta.getInvoiceNumber() + "...");
        AsyncRunner.run(
                () -> controller.getServices().getArcaBillingService().retrySingleSale(venta),
                outcome -> {
                    controller.getServices().getArcaRetryScheduler().notifyPendingCountNow();
                    if (outcome.isAutorizada()) {
                        controller.setStatus("Factura autorizada: CAE " + outcome.cae());
                    } else {
                        controller.setStatus("ARCA: " + outcome.mensaje());
                    }
                    refresh();
                },
                ex -> {
                    sectionStatusLabel.setText("Error ARCA: " + ex.getMessage());
                    controller.setStatus("Error ARCA: " + ex.getMessage());
                }
        );
    }

    private void cancelSale(Venta venta) {
        if (venta.hasCae()) {
            sectionStatusLabel.setText("Emitiendo Nota de Crédito en ARCA para anular " + venta.getComprobanteNumeroFormatted() + "...");
            controller.setStatus("Emitiendo Nota de Crédito en ARCA...");
        }
        AsyncRunner.run(
                () -> controller.getServices().getVentaService().cancelarVenta(venta),
                message -> {
                    controller.setStatus(message);
                    controller.refreshCajaTotal();
                    controller.notifyDataChanged();
                    refresh();
                },
                ex -> {
                    sectionStatusLabel.setText("Error al anular: " + ex.getMessage());
                    controller.setStatus("Error al anular: " + ex.getMessage());
                }
        );
    }

    private void deleteSale(Venta venta) {
        try {
            controller.getServices().getVentaService().eliminarVenta(venta);
            controller.setStatus("Venta " + venta.getInvoiceNumber() + " eliminada correctamente.");
            refresh();
        } catch (Exception ex) {
            controller.setStatus(ex.getMessage());
        }
    }

    private void exportFilteredSalesCsv() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Exportar historial de ventas");
        chooser.setInitialFileName("gorillacmf_ventas.csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Archivo CSV (*.csv)", "*.csv"));
        File file = chooser.showSaveDialog(getScene() != null ? getScene().getWindow() : null);
        if (file == null) {
            return;
        }
        List<Venta> snapshot = new ArrayList<>(ventas);
        AsyncRunner.runVoid(
                () -> controller.getServices().getCsvExportService().exportSales(snapshot, file.toPath()),
                () -> controller.setStatus("Ventas exportadas a: " + file.getName()),
                ex -> controller.setStatus("Error al exportar ventas: " + ex.getMessage())
        );
    }

    private VBox createBaseKpiCard() {
        VBox card = new VBox(5);
        card.getStyleClass().add("kpi-card");
        card.setPadding(new Insets(12, 14, 12, 14));
        card.setPrefWidth(165);
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private StackPane createIconBox(String glyph, String bgHex, String fgHex) {
        StackPane box = new StackPane(GlyphFactory.create(glyph, 15, fgHex));
        box.getStyleClass().add("kpi-icon-box");
        box.setStyle("-fx-background-color: " + bgHex + ";");
        return box;
    }

    private Label mutedLabel(String text) {
        Label lbl = new Label(text);
        lbl.getStyleClass().add("muted-text");
        lbl.setStyle("-fx-font-size: 11.5px;");
        return lbl;
    }
}
