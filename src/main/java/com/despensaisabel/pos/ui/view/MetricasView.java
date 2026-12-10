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
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class MetricasView extends VBox {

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

    // Advanced Filters
    private final TextField searchField = new TextField();
    private final DatePicker fromDatePicker = new DatePicker();
    private final DatePicker toDatePicker = new DatePicker();
    private final ComboBox<String> methodFilterCombo = new ComboBox<>(FXCollections.observableArrayList(
            "Todos", "Efectivo", "Débito", "Crédito", "Transferencia", "QR / Billetera digital", "Cuenta Corriente", "Mixto"));
    private final ComboBox<String> statusFilterCombo = new ComboBox<>(FXCollections.observableArrayList(
            "Todos", "Completada", "Pendiente", "En Deuda", "Cancelada"));

    // Sub-tabs (Ventas Realizadas | Gráficos y Tendencias)
    private final Button salesTabBtn = new Button("Ventas Realizadas");
    private final Button chartsTabBtn = new Button("Gráficos y Tendencias");
    private final StackPane subTabContent = new StackPane();

    private final VBox salesPane;
    private final MetricasChartsPane chartsPane = new MetricasChartsPane();

    public MetricasView(AppStateController controller) {
        this.controller = controller;
        setSpacing(14);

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
        HBox kpiRow = new HBox(12,
                buildTotalVentasCard(),
                buildIngresosCard(),
                buildGananciaCard(),
                buildGastosComprasCard(),
                buildPopularCard());
        kpiRow.setFillHeight(true);

        // Sub-tabs panel
        VBox mainPanel = new VBox(12);
        mainPanel.getStyleClass().add("kpi-card");
        mainPanel.setPadding(new Insets(16));
        VBox.setVgrow(mainPanel, Priority.ALWAYS);

        this.salesPane = buildSalesPane();

        salesTabBtn.getStyleClass().add("subtab-button");
        chartsTabBtn.getStyleClass().add("subtab-button");
        UiButtonHelper.preventTruncation(salesTabBtn, chartsTabBtn);

        salesTabBtn.setOnAction(e -> selectSubTab(0, salesPane));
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
        selectSubTab(0, salesPane);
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

    private VBox buildSalesPane() {
        VBox box = new VBox(10);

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
        VBox.setVgrow(table, Priority.ALWAYS);

        box.getChildren().addAll(filtersRow, sectionStatusLabel, table);
        return box;
    }

    private VBox buildTotalVentasCard() {
        VBox card = createBaseKpiCard();
        StackPane iconBox = createIconBox("\uE8C3", "#2A2A40", "#818CF8");
        totalVentasVal.setStyle("-fx-font-size: 28px; -fx-font-weight: bold;");
        Label lbl = mutedLabel("Total de Ventas");
        card.getChildren().addAll(iconBox, totalVentasVal, lbl);
        return card;
    }

    private VBox buildIngresosCard() {
        VBox card = createBaseKpiCard();
        StackPane iconBox = createIconBox("\uE8D1", "#1A3020", "#00E676");
        ingresosVal.getStyleClass().add("total-text");
        ingresosVal.setStyle("-fx-font-size: 21px; -fx-font-weight: bold;");
        Label lbl = mutedLabel("Ingresos");

        ingresosPeriodCombo.setValue("Día");
        ingresosPeriodCombo.getStyleClass().add("compact-combo");
        ingresosPeriodCombo.setPrefWidth(64);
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
        gananciaVal.setStyle("-fx-font-size: 21px; -fx-font-weight: bold;");
        Label lbl = mutedLabel("Ganancia Neta");

        gananciaPeriodCombo.setValue("Día");
        gananciaPeriodCombo.getStyleClass().add("compact-combo");
        gananciaPeriodCombo.setPrefWidth(64);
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
        gastosComprasVal.setStyle("-fx-font-size: 21px; -fx-font-weight: bold; -fx-text-fill: #F87171;");
        Label lbl = mutedLabel("Gastos Compras");

        comprasPeriodCombo.setValue("Día");
        comprasPeriodCombo.getStyleClass().add("compact-combo");
        comprasPeriodCombo.setPrefWidth(64);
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
        popularVal.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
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
                    BigDecimal sum = rows.stream()
                            .filter(v -> !"Cancelada".equals(v.getEstado()))
                            .map(Venta::getTotal)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    filteredTotalLabel.setText("Total filtrado: " + CurrencyFormatter.format(sum) + " (" + rows.size() + ")");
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
                    chartsPane.updateCharts(daily, byMethod, top, topProfit);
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
        VBox card = new VBox(6);
        card.getStyleClass().add("kpi-card");
        card.setPrefWidth(175);
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private StackPane createIconBox(String glyph, String bgHex, String fgHex) {
        StackPane box = new StackPane(GlyphFactory.create(glyph, 16, fgHex));
        box.getStyleClass().add("kpi-icon-box");
        box.setStyle("-fx-background-color: " + bgHex + ";");
        return box;
    }

    private Label mutedLabel(String text) {
        Label lbl = new Label(text);
        lbl.getStyleClass().add("muted-text");
        lbl.setStyle("-fx-font-size: 12px;");
        return lbl;
    }
}
