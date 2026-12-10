package com.despensaisabel.pos.ui.dialog;

import com.despensaisabel.pos.model.CajaCierre;
import com.despensaisabel.pos.model.CajaMovimiento;
import com.despensaisabel.pos.model.CajaResumenDia;
import com.despensaisabel.pos.ui.AppStateController;
import com.despensaisabel.pos.ui.cell.CajaDiferenciaCell;
import com.despensaisabel.pos.ui.cell.CajaMovimientoTipoCell;
import com.despensaisabel.pos.ui.cell.CurrencyTableCell;
import com.despensaisabel.pos.ui.util.CurrencyFormatter;
import com.despensaisabel.pos.ui.util.GlyphFactory;
import com.despensaisabel.pos.ui.util.NumericFieldHelper;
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
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.List;

public class CajaManagementDialog extends VBox {

    private final AppStateController controller;
    private final ObservableList<CajaMovimiento> movimientos = FXCollections.observableArrayList();
    private final ObservableList<CajaCierre> cierres = FXCollections.observableArrayList();

    private final Button movTabBtn = new Button("Movimientos del Día");
    private final Button arqueoTabBtn = new Button("Arqueo / Cierre Z");
    private final Button histTabBtn = new Button("Historial de Cierres");
    private final StackPane tabBody = new StackPane();

    private final Label inicialVal = new Label("$ 0,00");
    private final Label efectivoVentasVal = new Label("$ 0,00");
    private final Label otrosMediosVal = new Label("$ 0,00");
    private final Label ingresosVal = new Label("$ 0,00");
    private final Label egresosVal = new Label("$ 0,00");
    private final Label esperadoVal = new Label("$ 0,00");
    private final TextField contadoField = new TextField();
    private final Label diferenciaVal = new Label("$ 0,00");
    private final TextField obsField = new TextField();

    private BigDecimal currentEsperado = BigDecimal.ZERO;

    public CajaManagementDialog(AppStateController controller) {
        this.controller = controller;

        getStyleClass().add("modal-card");
        setPrefWidth(780);
        setMaxWidth(780);
        setMaxHeight(610);
        setSpacing(14);
        setPadding(new Insets(22));

        Label icon = GlyphFactory.create("\uE72E", 18, "#5E42A6");
        Label title = new Label("Control de Caja Diaria y Arqueo Z");
        title.getStyleClass().add("modal-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button closeIcon = new Button();
        closeIcon.setGraphic(GlyphFactory.create("\uE711", 13, "#FFFFFF"));
        closeIcon.getStyleClass().add("small-icon-button");
        closeIcon.setOnAction(e -> controller.closeModal());
        HBox header = new HBox(10, icon, title, spacer, closeIcon);
        header.setAlignment(Pos.CENTER_LEFT);

        Node movPane = buildMovimientosPane();
        Node arqueoPane = buildArqueoPane();
        Node histPane = buildHistorialPane();

        movTabBtn.getStyleClass().add("subtab-button");
        arqueoTabBtn.getStyleClass().add("subtab-button");
        histTabBtn.getStyleClass().add("subtab-button");

        movTabBtn.setOnAction(e -> selectTab(0, movPane));
        arqueoTabBtn.setOnAction(e -> selectTab(1, arqueoPane));
        histTabBtn.setOnAction(e -> selectTab(2, histPane));

        javafx.scene.layout.FlowPane tabs = UiButtonHelper.createActionBar(8, 8, movTabBtn, arqueoTabBtn, histTabBtn);
        VBox.setVgrow(tabBody, Priority.ALWAYS);

        getChildren().addAll(header, tabs, tabBody);
        refreshAll();
        selectTab(0, movPane);
    }

    private void selectTab(int idx, Node content) {
        Button[] btns = {movTabBtn, arqueoTabBtn, histTabBtn};
        for (int i = 0; i < btns.length; i++) {
            btns[i].getStyleClass().remove("subtab-button-active");
            if (i == idx) {
                btns[i].getStyleClass().add("subtab-button-active");
            }
        }
        tabBody.getChildren().setAll(content);
    }

    private Node buildMovimientosPane() {
        VBox box = new VBox(12);

        ComboBox<String> tipoCombo = new ComboBox<>(FXCollections.observableArrayList("Egreso", "Ingreso"));
        tipoCombo.setValue("Egreso");
        tipoCombo.setPrefWidth(120);

        TextField conceptoField = new TextField();
        conceptoField.setPromptText("Concepto (ej. Pago proveedor, Retiro efectivo, Cambio...)");
        HBox.setHgrow(conceptoField, Priority.ALWAYS);

        TextField montoField = new TextField();
        montoField.setPromptText("Monto ($)");
        montoField.setPrefWidth(120);
        NumericFieldHelper.enableAutoSelect(montoField);
        NumericFieldHelper.enableAutoSelect(contadoField);

        Button addBtn = new Button("+ Registrar");
        addBtn.getStyleClass().add("primary-button");
        UiButtonHelper.noTruncate(addBtn);
        addBtn.setOnAction(e -> {
            BigDecimal monto = CurrencyFormatter.parseDecimal(montoField.getText());
            try {
                controller.getServices().getCajaDiariaService()
                        .addMovimiento(tipoCombo.getValue(), conceptoField.getText(), monto);
                conceptoField.clear();
                montoField.clear();
                refreshAll();
                controller.refreshCajaTotal();
                controller.setStatus("Movimiento de caja registrado.");
            } catch (Exception ex) {
                controller.setStatus(ex.getMessage());
            }
        });

        HBox form = new HBox(8, tipoCombo, conceptoField, montoField, addBtn);
        form.setAlignment(Pos.CENTER_LEFT);

        TableView<CajaMovimiento> table = new TableView<>(movimientos);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("No hay ingresos ni egresos manuales hoy."));
        VBox.setVgrow(table, Priority.ALWAYS);

        TableColumn<CajaMovimiento, String> fechaCol = new TableColumn<>("Fecha");
        fechaCol.setPrefWidth(125);
        fechaCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getFechaFormatted()));

        TableColumn<CajaMovimiento, String> tipoCol = new TableColumn<>("Tipo");
        tipoCol.setPrefWidth(100);
        tipoCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTipo()));
        tipoCol.setCellFactory(col -> new CajaMovimientoTipoCell());

        TableColumn<CajaMovimiento, String> conceptoCol = new TableColumn<>("Concepto");
        conceptoCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getConcepto()));

        TableColumn<CajaMovimiento, BigDecimal> montoCol = new TableColumn<>("Monto");
        montoCol.setPrefWidth(120);
        montoCol.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getMonto()));
        montoCol.setCellFactory(col -> new CurrencyTableCell<>());

        table.getColumns().addAll(List.of(fechaCol, tipoCol, conceptoCol, montoCol));
        box.getChildren().addAll(form, table);
        return box;
    }

    private Node buildArqueoPane() {
        VBox box = new VBox(14);
        box.setPadding(new Insets(6, 0, 0, 0));

        GridPane summary = new GridPane();
        summary.setHgap(20);
        summary.setVgap(10);
        summary.getStyleClass().add("pos-inner-card");
        summary.setPadding(new Insets(16));

        summary.add(mutedLabel("Monto Inicial:"), 0, 0);
        summary.add(inicialVal, 1, 0);
        summary.add(mutedLabel("Ventas Efectivo Hoy:"), 2, 0);
        summary.add(efectivoVentasVal, 3, 0);

        summary.add(mutedLabel("Ingresos Manuales:"), 0, 1);
        summary.add(ingresosVal, 1, 1);
        summary.add(mutedLabel("Egresos / Retiros:"), 2, 1);
        summary.add(egresosVal, 3, 1);

        summary.add(mutedLabel("Otros Medios (No Efectivo):"), 0, 2);
        summary.add(otrosMediosVal, 1, 2);
        summary.add(mutedLabel("Efectivo Esperado en Caja:"), 2, 2);
        esperadoVal.getStyleClass().add("total-text");
        esperadoVal.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        summary.add(esperadoVal, 3, 2);

        contadoField.setPromptText("Ingresá el dinero físico contado en caja ($)");
        contadoField.textProperty().addListener((o, a, b) -> updateDiferencia());

        diferenciaVal.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        HBox diffRow = new HBox(10, mutedLabel("Diferencia (Sobrante / Faltante):"), diferenciaVal);
        diffRow.setAlignment(Pos.CENTER_LEFT);

        obsField.setPromptText("Observaciones del cierre (opcional)");

        Button closeShiftBtn = new Button("Registrar Cierre de Caja (Arqueo Z)");
        closeShiftBtn.getStyleClass().add("primary-button");
        closeShiftBtn.setMaxWidth(Double.MAX_VALUE);
        closeShiftBtn.setPrefHeight(44);
        closeShiftBtn.setOnAction(e -> {
            BigDecimal contado = CurrencyFormatter.parseDecimal(contadoField.getText());
            try {
                CajaCierre cierre = controller.getServices().getCajaDiariaService()
                        .registrarCierreHoy(contado, obsField.getText());
                contadoField.clear();
                obsField.clear();
                refreshAll();
                controller.setStatus("Cierre Z registrado. Diferencia: " + CurrencyFormatter.format(cierre.getDiferencia()));
            } catch (Exception ex) {
                controller.setStatus(ex.getMessage());
            }
        });

        box.getChildren().addAll(
                summary,
                mutedLabel("Efectivo Físico Contado ($)"), contadoField,
                diffRow,
                mutedLabel("Observaciones"), obsField,
                closeShiftBtn
        );
        return box;
    }

    private Node buildHistorialPane() {
        TableView<CajaCierre> table = new TableView<>(cierres);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("Aún no se registraron cierres de caja."));

        TableColumn<CajaCierre, String> fechaCol = new TableColumn<>("Cierre");
        fechaCol.setPrefWidth(120);
        fechaCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getFechaCierreFormatted()));

        TableColumn<CajaCierre, BigDecimal> espCol = new TableColumn<>("Esperado");
        espCol.setPrefWidth(110);
        espCol.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getEfectivoEsperado()));
        espCol.setCellFactory(col -> new CurrencyTableCell<>());

        TableColumn<CajaCierre, BigDecimal> contCol = new TableColumn<>("Contado");
        contCol.setPrefWidth(110);
        contCol.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getEfectivoContado()));
        contCol.setCellFactory(col -> new CurrencyTableCell<>());

        TableColumn<CajaCierre, BigDecimal> diffCol = new TableColumn<>("Diferencia");
        diffCol.setPrefWidth(110);
        diffCol.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getDiferencia()));
        diffCol.setCellFactory(col -> new CajaDiferenciaCell());

        TableColumn<CajaCierre, BigDecimal> otrosCol = new TableColumn<>("Otros Medios");
        otrosCol.setPrefWidth(115);
        otrosCol.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getVentasOtrosMedios()));
        otrosCol.setCellFactory(col -> new CurrencyTableCell<>());

        TableColumn<CajaCierre, String> obsCol = new TableColumn<>("Observaciones");
        obsCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getObservaciones()));

        table.getColumns().addAll(List.of(fechaCol, espCol, contCol, diffCol, otrosCol, obsCol));
        return table;
    }

    private void refreshAll() {
        try {
            CajaResumenDia res = controller.getServices().getCajaDiariaService().getResumenHoy();
            inicialVal.setText(CurrencyFormatter.format(res.montoInicial()));
            efectivoVentasVal.setText(CurrencyFormatter.format(res.ventasEfectivo()));
            otrosMediosVal.setText(CurrencyFormatter.format(res.ventasOtrosMedios()));
            ingresosVal.setText(CurrencyFormatter.format(res.totalIngresos()));
            egresosVal.setText(CurrencyFormatter.format(res.totalEgresos()));
            currentEsperado = res.getEfectivoEsperado();
            esperadoVal.setText(CurrencyFormatter.format(currentEsperado));
            updateDiferencia();

            movimientos.setAll(controller.getServices().getCajaDiariaService().getMovimientosHoy());
            cierres.setAll(controller.getServices().getCajaDiariaService().getHistorialCierres());
        } catch (Exception ex) {
            controller.setStatus(ex.getMessage());
        }
    }

    private void updateDiferencia() {
        BigDecimal contado = CurrencyFormatter.parseDecimal(contadoField.getText());
        if (contado == null) {
            diferenciaVal.setText("$ 0,00");
            diferenciaVal.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #B6B6C3;");
            return;
        }
        BigDecimal diff = contado.subtract(currentEsperado);
        diferenciaVal.setText(CurrencyFormatter.format(diff));
        if (diff.signum() < 0) {
            diferenciaVal.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #F87171;");
        } else if (diff.signum() > 0) {
            diferenciaVal.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #00E676;");
        } else {
            diferenciaVal.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #38BDF8;");
        }
    }

    private Label mutedLabel(String text) {
        Label lbl = new Label(text);
        lbl.getStyleClass().add("muted-text");
        return lbl;
    }
}
