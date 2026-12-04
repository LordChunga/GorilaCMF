package com.despensaisabel.pos.ui.dialog;

import com.despensaisabel.pos.model.Client;
import com.despensaisabel.pos.ui.AppStateController;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class ClientFormDialog extends VBox {

    public ClientFormDialog(AppStateController controller, Client clientToEdit, Runnable onChanged) {
        getStyleClass().add("modal-card");
        setPrefWidth(420);
        setMaxWidth(420);
        setMaxHeight(USE_PREF_SIZE);
        setSpacing(10);
        setPadding(new Insets(24));

        Label title = new Label("Datos del Cliente");
        title.getStyleClass().add("modal-title");
        VBox.setMargin(title, new Insets(0, 0, 10, 0));

        Label nameLabel = new Label("Nombre");
        nameLabel.getStyleClass().add("muted-text");
        TextField nameField = new TextField(clientToEdit != null ? clientToEdit.getNombre() : "");

        Label phoneLabel = new Label("Teléfono / Contacto");
        phoneLabel.getStyleClass().add("muted-text");
        TextField phoneField = new TextField(clientToEdit != null ? clientToEdit.getTelefono() : "");

        Button cancelBtn = new Button("Cancelar");
        cancelBtn.getStyleClass().add("rounded-button");
        cancelBtn.setMaxWidth(Double.MAX_VALUE);
        cancelBtn.setOnAction(e -> {
            controller.closeModal();
            controller.setStatus("Operación cancelada.");
        });

        Button deleteBtn = new Button("Eliminar");
        deleteBtn.getStyleClass().add("danger-button");
        deleteBtn.setMaxWidth(Double.MAX_VALUE);
        deleteBtn.setDisable(clientToEdit == null || clientToEdit.getId() <= 0);
        deleteBtn.setOnAction(e -> {
            if (clientToEdit == null) {
                return;
            }
            try {
                controller.getServices().getClientService().deleteClient(clientToEdit);
                controller.setStatus("Cliente '" + clientToEdit.getNombre() + "' eliminado.");
                controller.closeModal();
                onChanged.run();
            } catch (Exception ex) {
                controller.setStatus(ex.getMessage());
            }
        });

        Button saveBtn = new Button("Guardar");
        saveBtn.getStyleClass().add("primary-button");
        saveBtn.setMaxWidth(Double.MAX_VALUE);
        saveBtn.setDisable(nameField.getText().isBlank());
        nameField.textProperty().addListener((o, a, n) -> saveBtn.setDisable(n == null || n.isBlank()));

        saveBtn.setOnAction(e -> {
            Client target = new Client();
            target.setId(clientToEdit != null ? clientToEdit.getId() : 0);
            target.setNombre(nameField.getText().trim());
            target.setTelefono(phoneField.getText().trim());
            try {
                controller.getServices().getClientService().saveClient(target);
                controller.setStatus(target.getId() == 0 ? "Cliente creado." : "Cliente actualizado.");
                controller.closeModal();
                onChanged.run();
            } catch (Exception ex) {
                controller.setStatus("No se pudo guardar el cliente: " + ex.getMessage());
            }
        });

        HBox buttons = new HBox(8, cancelBtn, deleteBtn, saveBtn);
        HBox.setHgrow(cancelBtn, Priority.ALWAYS);
        HBox.setHgrow(deleteBtn, Priority.ALWAYS);
        HBox.setHgrow(saveBtn, Priority.ALWAYS);
        VBox.setMargin(buttons, new Insets(14, 0, 0, 0));

        getChildren().addAll(title, nameLabel, nameField, phoneLabel, phoneField, buttons);
    }
}
