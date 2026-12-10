package com.despensaisabel.pos.ui.cell;

import com.despensaisabel.pos.model.HeldSale;
import com.despensaisabel.pos.ui.util.UiButtonHelper;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.TableCell;
import javafx.scene.layout.HBox;

import java.util.function.Consumer;

public class HeldSaleActionsCell extends TableCell<HeldSale, Void> {

    private final HBox box;

    public HeldSaleActionsCell(Consumer<HeldSale> onResume, Consumer<HeldSale> onDiscard) {
        Button resumeBtn = new Button("Retomar");
        resumeBtn.getStyleClass().add("primary-button");
        resumeBtn.setStyle("-fx-padding: 4 10 4 10; -fx-min-height: 28; -fx-font-size: 12px;");
        resumeBtn.setOnAction(e -> {
            HeldSale sale = getCurrent();
            if (sale != null) {
                onResume.accept(sale);
            }
        });

        Button discardBtn = new Button("Descartar");
        discardBtn.getStyleClass().add("danger-button");
        discardBtn.setStyle("-fx-padding: 4 10 4 10; -fx-min-height: 28; -fx-font-size: 12px;");
        discardBtn.setOnAction(e -> {
            HeldSale sale = getCurrent();
            if (sale != null) {
                onDiscard.accept(sale);
            }
        });

        UiButtonHelper.preventTruncation(resumeBtn, discardBtn);

        this.box = new HBox(6, resumeBtn, discardBtn);
        this.box.setAlignment(Pos.CENTER);
        setAlignment(Pos.CENTER);
    }

    @Override
    protected void updateItem(Void item, boolean empty) {
        super.updateItem(item, empty);
        setGraphic(empty ? null : box);
    }

    private HeldSale getCurrent() {
        return getTableRow() != null ? getTableRow().getItem() : null;
    }
}
