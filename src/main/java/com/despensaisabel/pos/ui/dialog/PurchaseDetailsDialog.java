package com.despensaisabel.pos.ui.dialog;

import com.despensaisabel.pos.model.CompraHistorial;
import com.despensaisabel.pos.model.CompraHistorialDetalle;
import com.despensaisabel.pos.ui.cell.CurrencyTableCell;
import com.despensaisabel.pos.ui.util.CurrencyFormatter;
import com.despensaisabel.pos.ui.util.GlyphFactory;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.List;

public class PurchaseDetailsDialog extends VBox {

    public PurchaseDetailsDialog(CompraHistorial compra, List<CompraHistorialDetalle> detalles, Runnable onClose) {
        getStyleClass().add("modal-card");
        setPrefWidth(540);
        setMaxWidth(540);
        setMaxHeight(480);
        setSpacing(12);
        setPadding(new Insets(20));

        Label icon = GlyphFactory.create("\uE7BF", 18, "#5E42A6");
        Label title = new Label("Detalle de Compra");
        title.getStyleClass().add("modal-title");
        HBox header = new HBox(10, icon, title);
        header.setAlignment(Pos.CENTER_LEFT);

        Label meta = new Label("Fecha: " + compra.getFechaFormatted()
                + "  •  Proveedor: " + compra.getProveedorNombre()
                + "  •  Pago: " + compra.getMetodoPago()
                + "  •  Total: " + CurrencyFormatter.format(compra.getTotal()));
        meta.getStyleClass().add("muted-text");
        meta.setStyle("-fx-font-size: 12px;");

        TableView<CompraHistorialDetalle> table = new TableView<>(FXCollections.observableArrayList(detalles));
        table.setPrefHeight(290);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("Sin ítems registrados."));

        TableColumn<CompraHistorialDetalle, String> prodCol = new TableColumn<>("Producto");
        prodCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getProductoNombre()));

        TableColumn<CompraHistorialDetalle, String> cantCol = new TableColumn<>("Cant");
        cantCol.setPrefWidth(70);
        cantCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCantidadDisplay()));

        TableColumn<CompraHistorialDetalle, BigDecimal> costCol = new TableColumn<>("Costo");
        costCol.setPrefWidth(95);
        costCol.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getCostoUnitario()));
        costCol.setCellFactory(col -> new CurrencyTableCell<>());

        TableColumn<CompraHistorialDetalle, BigDecimal> subCol = new TableColumn<>("Subtotal");
        subCol.setPrefWidth(105);
        subCol.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getSubtotal()));
        subCol.setCellFactory(col -> new CurrencyTableCell<>());

        table.getColumns().addAll(List.of(prodCol, cantCol, costCol, subCol));

        Button closeBtn = new Button("Cerrar");
        closeBtn.getStyleClass().add("primary-button");
        closeBtn.setPrefWidth(100);
        closeBtn.setOnAction(e -> onClose.run());
        HBox footer = new HBox(closeBtn);
        footer.setAlignment(Pos.CENTER_RIGHT);

        getChildren().addAll(header, meta, table, footer);
    }
}
