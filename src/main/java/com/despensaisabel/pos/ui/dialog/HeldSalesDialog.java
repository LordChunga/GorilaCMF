package com.despensaisabel.pos.ui.dialog;

import com.despensaisabel.pos.model.HeldSale;
import com.despensaisabel.pos.ui.cell.CurrencyTableCell;
import com.despensaisabel.pos.ui.cell.HeldSaleActionsCell;
import com.despensaisabel.pos.ui.util.GlyphFactory;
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
import java.util.function.Consumer;

public class HeldSalesDialog extends VBox {

    public HeldSalesDialog(
            List<HeldSale> heldSales,
            Consumer<HeldSale> onResume,
            Consumer<HeldSale> onDiscard,
            Runnable onClose) {
        getStyleClass().add("modal-card");
        setPrefWidth(660);
        setMaxWidth(660);
        setMaxHeight(460);
        setSpacing(14);
        setPadding(new Insets(22));

        Label icon = GlyphFactory.create("\uE769", 18, "#5E42A6");
        Label title = new Label("Ventas en Espera");
        title.getStyleClass().add("modal-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button closeIcon = new Button();
        closeIcon.setGraphic(GlyphFactory.create("\uE711", 13, "#FFFFFF"));
        closeIcon.getStyleClass().add("small-icon-button");
        closeIcon.setOnAction(e -> onClose.run());
        HBox header = new HBox(10, icon, title, spacer, closeIcon);
        header.setAlignment(Pos.CENTER_LEFT);

        ObservableList<HeldSale> items = FXCollections.observableArrayList(heldSales);
        TableView<HeldSale> table = new TableView<>(items);
        table.setPrefHeight(280);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("No hay ventas pausadas."));

        TableColumn<HeldSale, String> horaCol = new TableColumn<>("Hora");
        horaCol.setPrefWidth(80);
        horaCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTimeFormatted()));

        TableColumn<HeldSale, String> labelCol = new TableColumn<>("Detalle");
        labelCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getSummaryText()));

        TableColumn<HeldSale, BigDecimal> totalCol = new TableColumn<>("Subtotal");
        totalCol.setPrefWidth(110);
        totalCol.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getSubtotal()));
        totalCol.setCellFactory(col -> new CurrencyTableCell<>(true));

        TableColumn<HeldSale, Void> actionCol = new TableColumn<>("Acciones");
        actionCol.setPrefWidth(185);
        actionCol.setMinWidth(180);
        actionCol.setCellFactory(col -> new HeldSaleActionsCell(
                sale -> {
                    items.remove(sale);
                    onResume.accept(sale);
                },
                sale -> {
                    items.remove(sale);
                    onDiscard.accept(sale);
                }
        ));

        table.getColumns().addAll(List.of(horaCol, labelCol, totalCol, actionCol));

        Button closeBtn = new Button("Cerrar");
        closeBtn.getStyleClass().add("rounded-button");
        closeBtn.setOnAction(e -> onClose.run());
        HBox footer = new HBox(closeBtn);
        footer.setAlignment(Pos.CENTER_RIGHT);

        getChildren().addAll(header, table, footer);
    }
}
