package com.despensaisabel.pos.ui.view;

import com.despensaisabel.pos.model.CompraHistorial;
import com.despensaisabel.pos.model.CompraHistorialDetalle;
import com.despensaisabel.pos.ui.AppStateController;
import com.despensaisabel.pos.ui.cell.CurrencyTableCell;
import com.despensaisabel.pos.ui.cell.PurchaseDetailButtonCell;
import com.despensaisabel.pos.ui.dialog.NuevaCompraDialog;
import com.despensaisabel.pos.ui.dialog.PurchaseDetailsDialog;
import com.despensaisabel.pos.ui.dialog.SuppliersDialog;
import com.despensaisabel.pos.ui.util.AsyncRunner;
import com.despensaisabel.pos.ui.util.UiButtonHelper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.List;

public class ComprasView extends VBox {

    private final AppStateController controller;
    private final ObservableList<CompraHistorial> compras = FXCollections.observableArrayList();

    public ComprasView(AppStateController controller) {
        this.controller = controller;
        setSpacing(20);

        Label title = new Label("Historial de Compras");
        title.getStyleClass().add("page-title");
        Label sub = new Label("Registro de reposición de mercadería, proveedores y compras realizadas.");
        sub.getStyleClass().add("muted-text");
        sub.setWrapText(true);
        VBox titleBox = new VBox(4, title, sub);
        titleBox.setMinWidth(180);
        HBox.setHgrow(titleBox, Priority.ALWAYS);

        Button suppliersBtn = new Button("Proveedores");
        suppliersBtn.getStyleClass().add("rounded-button");
        suppliersBtn.setOnAction(e -> controller.showModal(new SuppliersDialog(controller), true));

        Button newPurchaseBtn = new Button("Nueva Compra");
        newPurchaseBtn.getStyleClass().add("primary-button");
        newPurchaseBtn.setOnAction(e -> openNuevaCompraDialog());

        UiButtonHelper.preventTruncation(suppliersBtn, newPurchaseBtn);

        HBox header = new HBox(10, titleBox, suppliersBtn, newPurchaseBtn);
        header.setAlignment(Pos.CENTER_LEFT);

        VBox panel = new VBox();
        panel.getStyleClass().add("panel");
        panel.setPadding(new Insets(16));
        VBox.setVgrow(panel, Priority.ALWAYS);

        TableView<CompraHistorial> table = new TableView<>(compras);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("No hay compras registradas."));
        VBox.setVgrow(table, Priority.ALWAYS);

        TableColumn<CompraHistorial, String> fechaCol = new TableColumn<>("Fecha");
        fechaCol.setPrefWidth(155);
        fechaCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getFechaFormatted()));

        TableColumn<CompraHistorial, String> provCol = new TableColumn<>("Proveedor");
        provCol.setPrefWidth(145);
        provCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getProveedorNombre()));

        TableColumn<CompraHistorial, String> metodoCol = new TableColumn<>("Método Pago");
        metodoCol.setPrefWidth(125);
        metodoCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getMetodoPago()));

        TableColumn<CompraHistorial, String> prodCol = new TableColumn<>("Productos");
        prodCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getProductosResumen()));

        TableColumn<CompraHistorial, BigDecimal> totalCol = new TableColumn<>("Total");
        totalCol.setPrefWidth(115);
        totalCol.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getTotal()));
        totalCol.setCellFactory(col -> new CurrencyTableCell<>());

        TableColumn<CompraHistorial, Void> detailCol = new TableColumn<>("Detalle");
        detailCol.setPrefWidth(72);
        detailCol.setCellFactory(col -> new PurchaseDetailButtonCell(this::openDetails));

        table.getColumns().addAll(List.of(fechaCol, provCol, metodoCol, prodCol, totalCol, detailCol));
        panel.getChildren().add(table);

        getChildren().addAll(header, panel);
    }

    public void refresh() {
        AsyncRunner.run(
                () -> controller.getServices().getCompraService().getHistorialCompras(),
                compras::setAll,
                ex -> controller.setStatus("Error al cargar historial de compras: " + ex.getMessage())
        );
    }

    private void openNuevaCompraDialog() {
        NuevaCompraDialog dialog = new NuevaCompraDialog(controller, () -> {
            refresh();
            controller.notifyDataChanged();
        });
        controller.showModal(dialog, true);
    }

    private void openDetails(CompraHistorial compra) {
        AsyncRunner.run(
                () -> controller.getServices().getCompraService().getDetalles(compra.getId()),
                detalles -> showDetailsModal(compra, detalles),
                ex -> controller.setStatus("Error al cargar detalle de compra: " + ex.getMessage())
        );
    }

    private void showDetailsModal(CompraHistorial compra, List<CompraHistorialDetalle> detalles) {
        PurchaseDetailsDialog dialog = new PurchaseDetailsDialog(compra, detalles, controller::closeModal);
        controller.showModal(dialog, true);
    }
}
