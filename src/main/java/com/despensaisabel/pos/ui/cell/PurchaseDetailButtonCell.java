package com.despensaisabel.pos.ui.cell;

import com.despensaisabel.pos.model.CompraHistorial;
import com.despensaisabel.pos.ui.util.GlyphFactory;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.TableCell;
import javafx.scene.control.Tooltip;

import java.util.function.Consumer;

public class PurchaseDetailButtonCell extends TableCell<CompraHistorial, Void> {

    private final Button detailButton;

    public PurchaseDetailButtonCell(Consumer<CompraHistorial> onShowDetails) {
        this.detailButton = new Button();
        this.detailButton.setGraphic(GlyphFactory.create("\uE8F1", 14, "#FFFFFF"));
        this.detailButton.getStyleClass().add("small-icon-button");
        this.detailButton.setTooltip(new Tooltip("Ver detalle de compra"));
        this.detailButton.setOnAction(e -> {
            CompraHistorial compra = getTableRow() != null ? getTableRow().getItem() : null;
            if (compra != null) {
                onShowDetails.accept(compra);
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
