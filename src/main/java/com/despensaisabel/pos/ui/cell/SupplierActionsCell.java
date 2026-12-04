package com.despensaisabel.pos.ui.cell;

import com.despensaisabel.pos.model.Proveedor;
import com.despensaisabel.pos.ui.util.GlyphFactory;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.TableCell;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;

import java.util.function.Consumer;

public class SupplierActionsCell extends TableCell<Proveedor, Void> {

    private final HBox box;

    public SupplierActionsCell(Consumer<Proveedor> onEdit, Consumer<Proveedor> onDelete) {
        Button editBtn = new Button("\u270F");
        editBtn.getStyleClass().add("small-icon-button");
        editBtn.setTooltip(new Tooltip("Editar proveedor"));
        editBtn.setOnAction(e -> {
            Proveedor p = getCurrent();
            if (p != null) {
                onEdit.accept(p);
            }
        });

        Button delBtn = new Button();
        delBtn.setGraphic(GlyphFactory.create("\uE74D", 12, "#FFFFFF"));
        delBtn.getStyleClass().add("danger-button");
        delBtn.setStyle("-fx-padding: 4 8 4 8; -fx-min-height: 30; -fx-min-width: 30;");
        delBtn.setTooltip(new Tooltip("Eliminar proveedor"));
        delBtn.setOnAction(e -> {
            Proveedor p = getCurrent();
            if (p != null) {
                onDelete.accept(p);
            }
        });

        this.box = new HBox(6, editBtn, delBtn);
        this.box.setAlignment(Pos.CENTER);
        setAlignment(Pos.CENTER);
    }

    @Override
    protected void updateItem(Void item, boolean empty) {
        super.updateItem(item, empty);
        setGraphic(empty ? null : box);
    }

    private Proveedor getCurrent() {
        return getTableRow() != null ? getTableRow().getItem() : null;
    }
}
