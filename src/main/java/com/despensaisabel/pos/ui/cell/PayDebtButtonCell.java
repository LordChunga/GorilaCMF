package com.despensaisabel.pos.ui.cell;

import com.despensaisabel.pos.model.Venta;
import com.despensaisabel.pos.ui.util.UiButtonHelper;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.TableCell;

import java.util.function.Consumer;

public class PayDebtButtonCell extends TableCell<Venta, Void> {

    private final Button payButton;

    public PayDebtButtonCell(Consumer<Venta> onPay) {
        this.payButton = new Button("Pagar");
        this.payButton.getStyleClass().add("primary-button");
        this.payButton.setStyle("-fx-padding: 4 12 4 12; -fx-min-height: 30; -fx-font-size: 12px;");
        UiButtonHelper.noTruncate(this.payButton);
        this.payButton.setOnAction(e -> {
            Venta v = getTableRow() != null ? getTableRow().getItem() : null;
            if (v != null) {
                onPay.accept(v);
            }
        });
        setAlignment(Pos.CENTER);
    }

    @Override
    protected void updateItem(Void item, boolean empty) {
        super.updateItem(item, empty);
        setGraphic(empty ? null : payButton);
    }
}
