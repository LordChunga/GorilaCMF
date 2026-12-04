package com.despensaisabel.pos.ui.cell;

import com.despensaisabel.pos.model.PurchaseCartItem;
import com.despensaisabel.pos.ui.util.GlyphFactory;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.TableCell;

import java.util.function.Consumer;

public class RemovePurchaseItemCell extends TableCell<PurchaseCartItem, Void> {

    private final Button deleteButton;

    public RemovePurchaseItemCell(Consumer<PurchaseCartItem> onRemove) {
        this.deleteButton = new Button();
        this.deleteButton.setGraphic(GlyphFactory.create("\uE74D", 12, "#FFFFFF"));
        this.deleteButton.getStyleClass().add("small-icon-button");
        this.deleteButton.setOnAction(e -> {
            PurchaseCartItem item = getTableRow() != null ? getTableRow().getItem() : null;
            if (item != null) {
                onRemove.accept(item);
            }
        });
        setAlignment(Pos.CENTER);
    }

    @Override
    protected void updateItem(Void item, boolean empty) {
        super.updateItem(item, empty);
        setGraphic(empty ? null : deleteButton);
    }
}
