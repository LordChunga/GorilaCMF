package com.despensaisabel.pos.ui.view;

import com.despensaisabel.pos.model.CartItem;
import com.despensaisabel.pos.ui.util.CurrencyFormatter;
import com.despensaisabel.pos.ui.util.GlyphFactory;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

public class CartItemRow extends HBox {

    public CartItemRow(
            CartItem item,
            Consumer<CartItem> onDecrement,
            Consumer<CartItem> onIncrement,
            Consumer<CartItem> onRemove) {
        getStyleClass().add("pos-inner-card");
        setPadding(new Insets(12, 14, 12, 14));
        setSpacing(12);
        setAlignment(Pos.CENTER_LEFT);

        // Product icon placeholder
        StackPane iconBox = new StackPane();
        iconBox.setPrefSize(46, 46);
        iconBox.setMinSize(46, 46);
        iconBox.setStyle("-fx-background-color: #2A2A3A; -fx-background-radius: 8;");
        iconBox.getChildren().add(GlyphFactory.create("\uE719", 20, "#555568"));

        // Center product info
        Label nameLabel = new Label(item.getName());
        nameLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");

        Label codeLabel = new Label(item.getCode());
        codeLabel.getStyleClass().add("muted-text");
        codeLabel.setStyle("-fx-font-size: 11px;");

        Label stockBadge = new Label("Stock: " + item.getStockDisplay() + "u");
        stockBadge.getStyleClass().add(item.isOutOfStock() ? "badge-stock-out" : "badge-stock-ok");

        HBox metaRow = new HBox(8, codeLabel, stockBadge);
        metaRow.setAlignment(Pos.CENTER_LEFT);

        Label unitPriceLabel = new Label(CurrencyFormatter.format(item.getUnitPrice()));
        unitPriceLabel.getStyleClass().add("muted-text");
        unitPriceLabel.setStyle("-fx-font-size: 12px;");

        VBox infoCol = new VBox(3, nameLabel, metaRow, unitPriceLabel);
        infoCol.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(infoCol, Priority.ALWAYS);

        // Right controls: subtotal + qty + delete
        Label subHeader = new Label("Subtotal");
        subHeader.getStyleClass().add("muted-text");
        subHeader.setStyle("-fx-font-size: 10px;");
        Label subValue = new Label(CurrencyFormatter.format(item.getLineTotal()));
        subValue.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");
        VBox subBox = new VBox(1, subHeader, subValue);
        subBox.setAlignment(Pos.CENTER_RIGHT);
        HBox.setMargin(subBox, new Insets(0, 8, 0, 0));

        HBox controls = new HBox(4);
        controls.setAlignment(Pos.CENTER_RIGHT);
        controls.getChildren().add(subBox);

        if (item.isUnitType()) {
            Button minusBtn = new Button("\u2212");
            minusBtn.getStyleClass().add("qty-button");
            minusBtn.setOnAction(e -> onDecrement.accept(item));
            controls.getChildren().add(minusBtn);
        }

        Label qtyLabel = new Label(item.getQuantityDisplay());
        qtyLabel.setMinWidth(58);
        qtyLabel.setAlignment(Pos.CENTER);
        qtyLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");
        controls.getChildren().add(qtyLabel);

        if (item.isUnitType()) {
            Button plusBtn = new Button("+");
            plusBtn.getStyleClass().add("qty-button");
            plusBtn.setOnAction(e -> onIncrement.accept(item));
            controls.getChildren().add(plusBtn);
        }

        Button deleteBtn = new Button();
        deleteBtn.setGraphic(GlyphFactory.create("\uE74D", 12, "#F87171"));
        deleteBtn.getStyleClass().add("cart-delete-button");
        HBox.setMargin(deleteBtn, new Insets(0, 0, 0, 6));
        deleteBtn.setOnAction(e -> onRemove.accept(item));
        controls.getChildren().add(deleteBtn);

        getChildren().addAll(iconBox, infoCol, controls);
    }
}
