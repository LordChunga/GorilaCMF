package com.despensaisabel.pos.ui.cell;

import com.despensaisabel.pos.ui.util.CurrencyFormatter;
import javafx.scene.control.TableCell;

import java.math.BigDecimal;

public class CurrencyTableCell<S> extends TableCell<S, BigDecimal> {

    private final boolean highlightGreen;

    public CurrencyTableCell() {
        this(false);
    }

    public CurrencyTableCell(boolean highlightGreen) {
        this.highlightGreen = highlightGreen;
    }

    @Override
    protected void updateItem(BigDecimal item, boolean empty) {
        super.updateItem(item, empty);
        if (empty || item == null) {
            setText(null);
            setStyle("");
        } else {
            setText(CurrencyFormatter.format(item));
            if (highlightGreen) {
                setStyle("-fx-text-fill: #00E676; -fx-font-weight: bold;");
            } else {
                setStyle("");
            }
        }
    }
}
