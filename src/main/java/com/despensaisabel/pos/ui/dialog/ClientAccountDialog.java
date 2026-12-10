package com.despensaisabel.pos.ui.dialog;

import com.despensaisabel.pos.model.Client;
import com.despensaisabel.pos.model.PagoCuentaCorriente;
import com.despensaisabel.pos.model.Venta;
import com.despensaisabel.pos.ui.AppStateController;
import com.despensaisabel.pos.ui.cell.CurrencyTableCell;
import com.despensaisabel.pos.ui.cell.PayDebtButtonCell;
import com.despensaisabel.pos.ui.util.CurrencyFormatter;
import com.despensaisabel.pos.ui.util.GlyphFactory;
import com.despensaisabel.pos.ui.util.UiButtonHelper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.List;

public class ClientAccountDialog extends VBox {

    private final AppStateController controller;
    private final Client client;
    private final Runnable onChanged;
    private final ObservableList<Venta> debts = FXCollections.observableArrayList();
    private final ObservableList<PagoCuentaCorriente> payments = FXCollections.observableArrayList();
    private final Label debtTotalLabel = new Label();
    private final TableView<Venta> debtTable = new TableView<>(debts);
    private final TextField partialAmountField = new TextField();
    private final ComboBox<String> methodCombo = new ComboBox<>(
            FXCollections.observableArrayList("Efectivo", "Transferencia", "Débito", "QR / Billetera digital"));
    private final TextField obsField = new TextField();

    public ClientAccountDialog(AppStateController controller, Client client, Runnable onChanged) {
        this.controller = controller;
        this.client = client;
        this.onChanged = onChanged;

        getStyleClass().add("modal-card");
        setPrefWidth(740);
        setMaxWidth(740);
        setMaxHeight(640);
        setSpacing(12);
        setPadding(new Insets(20));

        Label icon = GlyphFactory.create("\uEA8C", 20, "#5E42A6");
        Label title = new Label("Cuenta Corriente: " + client.getNombre());
        title.getStyleClass().add("modal-title");

        debtTotalLabel.setText("Deuda Total: " + CurrencyFormatter.format(client.getDeudaTotal()));
        debtTotalLabel.setStyle("-fx-font-size: 17px; -fx-font-weight: bold; -fx-text-fill: #F97316;");

        Region headerSpacer = new Region();
        HBox.setHgrow(headerSpacer, Priority.ALWAYS);
        HBox header = new HBox(10, icon, title, headerSpacer, debtTotalLabel);
        header.setAlignment(Pos.CENTER_LEFT);

        // Pending debts table
        debtTable.setPrefHeight(200);
        debtTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        debtTable.setPlaceholder(new Label("No hay deudas pendientes."));

        TableColumn<Venta, String> fechaCol = new TableColumn<>("Fecha");
        fechaCol.setPrefWidth(120);
        fechaCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getFechaFormatted()));

        TableColumn<Venta, String> facturaCol = new TableColumn<>("Factura");
        facturaCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getInvoiceNumber()));

        TableColumn<Venta, BigDecimal> totalCol = new TableColumn<>("Total");
        totalCol.setPrefWidth(95);
        totalCol.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getTotal()));
        totalCol.setCellFactory(col -> new CurrencyTableCell<>());

        TableColumn<Venta, BigDecimal> pagadoCol = new TableColumn<>("Abonado");
        pagadoCol.setPrefWidth(95);
        pagadoCol.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getMontoPagado()));
        pagadoCol.setCellFactory(col -> new CurrencyTableCell<>());

        TableColumn<Venta, BigDecimal> saldoCol = new TableColumn<>("Saldo");
        saldoCol.setPrefWidth(95);
        saldoCol.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getSaldoPendiente()));
        saldoCol.setCellFactory(col -> new CurrencyTableCell<>(true));

        TableColumn<Venta, Void> actionCol = new TableColumn<>("Saldar");
        actionCol.setPrefWidth(90);
        actionCol.setMinWidth(85);
        actionCol.setCellFactory(col -> new PayDebtButtonCell(this::payFullDebt));

        debtTable.getColumns().addAll(List.of(fechaCol, facturaCol, totalCol, pagadoCol, saldoCol, actionCol));

        // Partial payment bar
        partialAmountField.setPromptText("Monto abono parcial ($)");
        partialAmountField.setPrefWidth(160);
        methodCombo.setValue("Efectivo");
        methodCombo.setPrefWidth(155);
        obsField.setPromptText("Nota / Referencia (opcional)");
        HBox.setHgrow(obsField, Priority.ALWAYS);

        Button abonarBtn = new Button("Registrar Abono");
        abonarBtn.getStyleClass().add("primary-button");
        UiButtonHelper.noTruncate(abonarBtn);
        abonarBtn.setOnAction(e -> registerPartialPayment());

        HBox partialBar = new HBox(8, partialAmountField, methodCombo, obsField, abonarBtn);
        partialBar.setAlignment(Pos.CENTER_LEFT);
        partialBar.getStyleClass().add("pos-inner-card");
        partialBar.setPadding(new Insets(10));

        // Payment history table
        Label histTitle = new Label("Historial de Pagos y Abonos");
        histTitle.getStyleClass().add("muted-text");
        histTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 13px;");

        TableView<PagoCuentaCorriente> historyTable = new TableView<>(payments);
        historyTable.setPrefHeight(160);
        historyTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        historyTable.setPlaceholder(new Label("Sin pagos registrados."));

        TableColumn<PagoCuentaCorriente, String> pFechaCol = new TableColumn<>("Fecha");
        pFechaCol.setPrefWidth(130);
        pFechaCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getFechaFormatted()));

        TableColumn<PagoCuentaCorriente, String> pMetCol = new TableColumn<>("Método");
        pMetCol.setPrefWidth(130);
        pMetCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getMetodoPago()));

        TableColumn<PagoCuentaCorriente, BigDecimal> pMontoCol = new TableColumn<>("Monto");
        pMontoCol.setPrefWidth(110);
        pMontoCol.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getMonto()));
        pMontoCol.setCellFactory(col -> new CurrencyTableCell<>(true));

        TableColumn<PagoCuentaCorriente, String> pObsCol = new TableColumn<>("Observaciones");
        pObsCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getObservaciones()));

        historyTable.getColumns().addAll(List.of(pFechaCol, pMetCol, pMontoCol, pObsCol));

        Button closeBtn = new Button("Cerrar");
        closeBtn.getStyleClass().add("rounded-button");
        closeBtn.setOnAction(e -> controller.closeModal());
        HBox footer = new HBox(closeBtn);
        footer.setAlignment(Pos.CENTER_RIGHT);

        getChildren().addAll(header, debtTable, partialBar, histTitle, historyTable, footer);
        loadData();
    }

    private void loadData() {
        try {
            List<Venta> pending = controller.getServices().getClientService().getPendingDebts(client.getId());
            debts.setAll(pending);
            BigDecimal sum = pending.stream()
                    .map(Venta::getSaldoPendiente)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            debtTotalLabel.setText("Deuda Total: " + CurrencyFormatter.format(sum));

            payments.setAll(controller.getServices().getClientService().getPaymentHistory(client.getId()));
        } catch (Exception ex) {
            controller.setStatus("Error al cargar cuenta corriente: " + ex.getMessage());
        }
    }

    private void payFullDebt(Venta venta) {
        BigDecimal saldo = venta.getSaldoPendiente();
        try {
            controller.getServices().getClientService()
                    .registerDebtPayment(venta, client, saldo, methodCombo.getValue(), "Cancelación total " + venta.getInvoiceNumber());
            controller.setStatus("Deuda saldada (Factura: " + venta.getInvoiceNumber() + ").");
            controller.refreshCajaTotal();
            loadData();
            onChanged.run();
            openReceipt(saldo, methodCombo.getValue(), venta.getInvoiceNumber());
        } catch (Exception ex) {
            controller.setStatus("Error al cancelar deuda: " + ex.getMessage());
        }
    }

    private void registerPartialPayment() {
        BigDecimal amount = CurrencyFormatter.parseDecimal(partialAmountField.getText());
        Venta selected = debtTable.getSelectionModel().getSelectedItem();
        if (selected == null && !debts.isEmpty()) {
            selected = debts.get(0);
        }
        try {
            controller.getServices().getClientService()
                    .registerDebtPayment(selected, client, amount, methodCombo.getValue(), obsField.getText().trim());
            String inv = selected != null ? selected.getInvoiceNumber() : "";
            partialAmountField.clear();
            obsField.clear();
            controller.setStatus("Abono de " + CurrencyFormatter.format(amount) + " registrado.");
            controller.refreshCajaTotal();
            loadData();
            onChanged.run();
            openReceipt(amount, methodCombo.getValue(), inv);
        } catch (Exception ex) {
            controller.setStatus(ex.getMessage());
        }
    }

    private void openReceipt(BigDecimal amount, String method, String invoiceNumber) {
        String receipt = controller.getServices().getTicketService()
                .formatDebtPaymentReceipt(client, amount, method, invoiceNumber);
        TicketPreviewDialog preview = new TicketPreviewDialog(
                controller, receipt, "recibo_" + client.getId() + ".txt", client.getTelefono());
        controller.showModal(preview, true);
    }
}
