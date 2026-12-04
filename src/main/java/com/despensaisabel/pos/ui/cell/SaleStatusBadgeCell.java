package com.despensaisabel.pos.ui.cell;

import com.despensaisabel.pos.model.Venta;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;

public class SaleStatusBadgeCell extends TableCell<Venta, String> {

    private final Label badge;

    public SaleStatusBadgeCell() {
        this.badge = new Label();
        setAlignment(Pos.CENTER);
    }

    @Override
    protected void updateItem(String estado, boolean empty) {
        super.updateItem(estado, empty);
        if (empty || estado == null) {
            setGraphic(null);
            return;
        }
        badge.setText(estado);
        badge.getStyleClass().setAll(resolveBadgeClass(estado));
        setGraphic(badge);
    }

    private String resolveBadgeClass(String estado) {
        return switch (estado) {
            case "Cancelada" -> "badge-status-cancelled";
            case "Pendiente" -> "badge-status-pending";
            case "En Deuda" -> "badge-status-debt";
            default -> "badge-status-completed";
        };
    }
}
