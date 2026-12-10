package com.despensaisabel.pos.ui.cell;

import com.despensaisabel.pos.model.Client;
import com.despensaisabel.pos.ui.util.GlyphFactory;
import com.despensaisabel.pos.ui.util.UiButtonHelper;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.TableCell;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;

import java.util.function.Consumer;

public class ClientActionsCell extends TableCell<Client, Void> {

    private final HBox container;

    public ClientActionsCell(
            Consumer<Client> onOpenAccount,
            Consumer<Client> onEditClient,
            Consumer<Client> onDeleteClient) {
        Button accountBtn = new Button("Ver Cuenta");
        accountBtn.getStyleClass().add("primary-button");
        accountBtn.setStyle("-fx-padding: 4 10 4 10; -fx-min-height: 30; -fx-font-size: 12px;");
        UiButtonHelper.noTruncate(accountBtn);
        accountBtn.setOnAction(e -> {
            Client c = getCurrentClient();
            if (c != null) {
                onOpenAccount.accept(c);
            }
        });

        Button editBtn = new Button("\u270F");
        editBtn.getStyleClass().add("small-icon-button");
        editBtn.setTooltip(new Tooltip("Editar"));
        editBtn.setOnAction(e -> {
            Client c = getCurrentClient();
            if (c != null) {
                onEditClient.accept(c);
            }
        });

        Button deleteBtn = new Button();
        deleteBtn.setGraphic(GlyphFactory.create("\uE74D", 13, "#FFFFFF"));
        deleteBtn.getStyleClass().add("danger-button");
        deleteBtn.setStyle("-fx-padding: 4 8 4 8; -fx-min-height: 32; -fx-min-width: 32;");
        deleteBtn.setTooltip(new Tooltip("Eliminar"));
        deleteBtn.setOnAction(e -> {
            Client c = getCurrentClient();
            if (c != null) {
                onDeleteClient.accept(c);
            }
        });

        this.container = new HBox(6, accountBtn, editBtn, deleteBtn);
        this.container.setAlignment(Pos.CENTER);
        setAlignment(Pos.CENTER);
    }

    @Override
    protected void updateItem(Void item, boolean empty) {
        super.updateItem(item, empty);
        setGraphic(empty ? null : container);
    }

    private Client getCurrentClient() {
        return getTableRow() != null ? getTableRow().getItem() : null;
    }
}
