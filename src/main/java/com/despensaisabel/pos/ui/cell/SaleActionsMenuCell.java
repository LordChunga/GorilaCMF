package com.despensaisabel.pos.ui.cell;

import com.despensaisabel.pos.model.Venta;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.TableCell;

import java.util.function.Consumer;

public class SaleActionsMenuCell extends TableCell<Venta, Void> {

    private final Button menuButton;
    private final ContextMenu contextMenu;
    private final MenuItem confirmTransfer;
    private final MenuItem retryArca;
    private final MenuItem cancelSale;
    private final MenuItem deleteSale;

    public SaleActionsMenuCell(
            Consumer<Venta> onAcceptTransfer,
            Consumer<Venta> onRetryArca,
            Consumer<Venta> onCancelSale,
            Consumer<Venta> onDeleteSale) {
        this.menuButton = new Button("\u22EE");
        this.menuButton.getStyleClass().add("ghost-icon-button");
        this.menuButton.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        this.contextMenu = new ContextMenu();
        this.confirmTransfer = new MenuItem("Confirmar Transferencia");
        this.confirmTransfer.setOnAction(e -> {
            Venta v = getCurrentVenta();
            if (v != null) {
                onAcceptTransfer.accept(v);
            }
        });

        this.retryArca = new MenuItem("Reintentar Factura ARCA");
        this.retryArca.setOnAction(e -> {
            Venta v = getCurrentVenta();
            if (v != null && onRetryArca != null) {
                onRetryArca.accept(v);
            }
        });

        this.cancelSale = new MenuItem("Cancelar Venta");
        this.cancelSale.setOnAction(e -> {
            Venta v = getCurrentVenta();
            if (v != null) {
                onCancelSale.accept(v);
            }
        });

        this.deleteSale = new MenuItem("Eliminar");
        this.deleteSale.setOnAction(e -> {
            Venta v = getCurrentVenta();
            if (v != null) {
                onDeleteSale.accept(v);
            }
        });

        this.menuButton.setOnAction(e -> showContextualMenu());
        setAlignment(Pos.CENTER);
    }

    private void showContextualMenu() {
        Venta v = getCurrentVenta();
        if (v == null) {
            return;
        }

        contextMenu.getItems().clear();

        boolean isPendingTransfer = "Pendiente".equals(v.getEstado())
                && v.getMetodoPago() != null
                && v.getMetodoPago().contains("Transferencia");
        boolean isCancelled = "Cancelada".equals(v.getEstado());

        if (isPendingTransfer) {
            contextMenu.getItems().add(confirmTransfer);
        }

        if (!isCancelled && v.isPendingCae()) {
            contextMenu.getItems().add(retryArca);
        }

        if (!isCancelled) {
            if (!contextMenu.getItems().isEmpty()) {
                contextMenu.getItems().add(new SeparatorMenuItem());
            }
            cancelSale.setText(v.hasCae() ? "Anular Venta (Emitir Nota de Crédito)" : "Cancelar Venta");
            contextMenu.getItems().add(cancelSale);
        } else if (!v.hasCae()) {
            contextMenu.getItems().add(deleteSale);
        }

        if (!contextMenu.getItems().isEmpty()) {
            contextMenu.show(menuButton, Side.BOTTOM, 0, 0);
        }
    }

    @Override
    protected void updateItem(Void item, boolean empty) {
        super.updateItem(item, empty);
        setGraphic(empty ? null : menuButton);
    }

    private Venta getCurrentVenta() {
        return getTableRow() != null ? getTableRow().getItem() : null;
    }
}
