package com.despensaisabel.pos.ui.cell;

import com.despensaisabel.pos.model.CajaCierre;
import com.despensaisabel.pos.ui.util.CurrencyFormatter;
import javafx.scene.control.TableCell;

import java.math.BigDecimal;

public class CajaDiferenciaCell extends TableCell<CajaCierre, BigDecimal> {

    @Override
    protected void updateItem(BigDecimal diff, boolean empty) {
        super.updateItem(diff, empty);
        if (empty || diff == null) {
            setText(null);
            setStyle("");
            return;
        }
        setText(CurrencyFormatter.format(diff));
        int cmp = diff.compareTo(BigDecimal.ZERO);
        if (cmp < 0) {
            setStyle("-fx-text-fill: #F87171; -fx-font-weight: bold;");
        } else if (cmp > 0) {
            setStyle("-fx-text-fill: #00E676; -fx-font-weight: bold;");
        } else {
            setStyle("-fx-text-fill: #38BDF8; -fx-font-weight: bold;");
        }
    }
}
