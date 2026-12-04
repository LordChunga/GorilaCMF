package com.despensaisabel.pos.ui.cell;

import com.despensaisabel.pos.model.CajaMovimiento;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;

public class CajaMovimientoTipoCell extends TableCell<CajaMovimiento, String> {

    private final Label badge = new Label();

    public CajaMovimientoTipoCell() {
        setAlignment(Pos.CENTER);
    }

    @Override
    protected void updateItem(String tipo, boolean empty) {
        super.updateItem(tipo, empty);
        if (empty || tipo == null) {
            setGraphic(null);
            return;
        }
        badge.setText(tipo);
        badge.getStyleClass().setAll("Ingreso".equalsIgnoreCase(tipo) ? "badge-alert-ok" : "badge-alert-danger");
        setGraphic(badge);
    }
}
