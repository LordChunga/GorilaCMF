package com.despensaisabel.pos.ui.dialog;

import com.despensaisabel.pos.model.ArcaCondicionIvaReceptor;
import com.despensaisabel.pos.model.Client;
import com.despensaisabel.pos.ui.AppStateController;
import com.despensaisabel.pos.ui.util.AsyncRunner;
import com.despensaisabel.pos.ui.util.FormLabelFactory;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class ClientFormDialog extends VBox {

    public ClientFormDialog(AppStateController controller, Client clientToEdit, Runnable onChanged) {
        getStyleClass().add("modal-card");
        setPrefWidth(460);
        setMaxWidth(460);
        setMaxHeight(USE_PREF_SIZE);
        setSpacing(10);
        setPadding(new Insets(24));

        Label title = new Label("Datos del Cliente");
        title.getStyleClass().add("modal-title");
        VBox.setMargin(title, new Insets(0, 0, 8, 0));

        Label cuitLabel = new Label("CUIT (opcional — para Factura A / ARCA)");
        cuitLabel.getStyleClass().add("muted-text");
        TextField cuitField = new TextField(clientToEdit != null ? clientToEdit.getCuit() : "");
        cuitField.setPromptText("Ej: 30-71234567-9");
        HBox.setHgrow(cuitField, Priority.ALWAYS);

        Button padronBtn = new Button("Buscar ARCA");
        padronBtn.getStyleClass().add("pos-secondary-button");

        HBox cuitRow = new HBox(8, cuitField, padronBtn);

        HBox nameLabel = FormLabelFactory.required("Nombre / Razón Social");
        TextField nameField = new TextField(clientToEdit != null ? clientToEdit.getNombre() : "");

        Label phoneLabel = new Label("Teléfono / Contacto");
        phoneLabel.getStyleClass().add("muted-text");
        TextField phoneField = new TextField(clientToEdit != null ? clientToEdit.getTelefono() : "");

        Label condLabel = new Label("Condición frente al IVA");
        condLabel.getStyleClass().add("muted-text");
        ComboBox<ArcaCondicionIvaReceptor> condCombo = new ComboBox<>(
                FXCollections.observableArrayList(ArcaCondicionIvaReceptor.values()));
        condCombo.setMaxWidth(Double.MAX_VALUE);
        condCombo.setValue(clientToEdit != null
                ? ArcaCondicionIvaReceptor.fromId(clientToEdit.getCondicionIvaId())
                : ArcaCondicionIvaReceptor.CONSUMIDOR_FINAL);

        Label domLabel = new Label("Domicilio Fiscal (opcional)");
        domLabel.getStyleClass().add("muted-text");
        TextField domField = new TextField(clientToEdit != null ? clientToEdit.getDomicilioFiscal() : "");

        Label lookupFeedback = new Label("");
        lookupFeedback.setStyle("-fx-font-size: 11.5px;");
        lookupFeedback.setWrapText(true);

        padronBtn.setOnAction(e -> {
            String rawCuit = cuitField.getText();
            lookupFeedback.setText("Consultando Padrón ARCA...");
            lookupFeedback.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #B6B6C3;");
            padronBtn.setDisable(true);
            AsyncRunner.run(
                    () -> controller.getServices().getArcaBillingService().lookupPadronOnly(rawCuit),
                    res -> {
                        padronBtn.setDisable(false);
                        cuitField.setText(res.cuit());
                        nameField.setText(res.razonSocial());
                        domField.setText(res.domicilioFiscal());
                        condCombo.setValue(ArcaCondicionIvaReceptor.fromId(res.condicionIvaId()));
                        lookupFeedback.setText("Datos completados desde ARCA (" + res.condicionIvaLabel() + ").");
                        lookupFeedback.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #4ADE80;");
                    },
                    ex -> {
                        padronBtn.setDisable(false);
                        lookupFeedback.setText(ex.getMessage());
                        lookupFeedback.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #F87171;");
                    }
            );
        });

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
            target.setCuit(cuitField.getText().trim());
            ArcaCondicionIvaReceptor chosenIva = condCombo.getValue();
            target.setCondicionIvaId(chosenIva != null ? chosenIva.getArcaId() : 5);
            target.setDomicilioFiscal(domField.getText().trim());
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
        VBox.setMargin(buttons, new Insets(10, 0, 0, 0));

        getChildren().addAll(
                title,
                FormLabelFactory.requiredLegend(),
                cuitLabel, cuitRow,
                nameLabel, nameField,
                phoneLabel, phoneField,
                condLabel, condCombo,
                domLabel, domField,
                lookupFeedback,
                buttons
        );
    }
}
