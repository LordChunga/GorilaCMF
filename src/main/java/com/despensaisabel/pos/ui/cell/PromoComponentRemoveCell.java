package com.despensaisabel.pos.ui.cell;

import com.despensaisabel.pos.model.PromoItem;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.TableCell;

import java.util.function.Consumer;

public class PromoComponentRemoveCell extends TableCell<PromoItem, Void> {

    private final Button removeBtn;

    public PromoComponentRemoveCell(Consumer<PromoItem> onRemove) {
        this.removeBtn = new Button("\u00D7");
        this.removeBtn.getStyleClass().add("ghost-icon-button");
        this.removeBtn.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #F87171;");
        this.removeBtn.setOnAction(e -> {
            PromoItem item = getTableRow() != null ? getTableRow().getItem() : null;
            if (item != null) {
                onRemove.accept(item);
            }
        });
        setAlignment(Pos.CENTER);
    }

    @Override
    protected void updateItem(Void item, boolean empty) {
        super.updateItem(item, empty);
        setGraphic(empty ? null : removeBtn);
    }
}
