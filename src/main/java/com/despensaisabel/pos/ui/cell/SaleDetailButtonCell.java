package com.despensaisabel.pos.ui.cell;

import com.despensaisabel.pos.model.Venta;
import com.despensaisabel.pos.ui.util.GlyphFactory;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.TableCell;
import javafx.scene.control.Tooltip;

import java.util.function.Consumer;

public class SaleDetailButtonCell extends TableCell<Venta, Void> {

    private final Button detailButton;

    public SaleDetailButtonCell(Consumer<Venta> onShowDetails) {
        this.detailButton = new Button();
        this.detailButton.setGraphic(GlyphFactory.create("\uE8F1", 14, "#FFFFFF"));
        this.detailButton.getStyleClass().add("small-icon-button");
        this.detailButton.setTooltip(new Tooltip("Ver detalle"));
        this.detailButton.setOnAction(e -> {
            Venta venta = getTableRow() != null ? getTableRow().getItem() : null;
            if (venta != null) {
                onShowDetails.accept(venta);
            }
        });
        setAlignment(Pos.CENTER);
    }

    @Override
    protected void updateItem(Void item, boolean empty) {
        super.updateItem(item, empty);
        setGraphic(empty ? null : detailButton);
    }
}
