package com.despensaisabel.pos.ui.cell;

import com.despensaisabel.pos.model.Product;
import com.despensaisabel.pos.ui.util.UiButtonHelper;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.TableCell;

import java.util.function.Consumer;

public class AddProductButtonCell extends TableCell<Product, Void> {

    private final Button addButton;

    public AddProductButtonCell(Consumer<Product> onAdd) {
        this.addButton = new Button("Agregar");
        this.addButton.getStyleClass().add("indigo-add-button");
        UiButtonHelper.noTruncate(this.addButton);
        this.addButton.setOnAction(e -> {
            Product product = getTableRow() != null ? getTableRow().getItem() : null;
            if (product != null) {
                onAdd.accept(product);
            }
        });
        setAlignment(Pos.CENTER);
    }

    @Override
    protected void updateItem(Void item, boolean empty) {
        super.updateItem(item, empty);
        setGraphic(empty ? null : addButton);
    }
}
