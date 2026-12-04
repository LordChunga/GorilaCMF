package com.despensaisabel.pos.ui.dialog;

import com.despensaisabel.pos.model.Proveedor;
import com.despensaisabel.pos.ui.AppStateController;
import com.despensaisabel.pos.ui.cell.SupplierActionsCell;
import com.despensaisabel.pos.ui.util.GlyphFactory;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.List;

public class SuppliersDialog extends VBox {

    private final AppStateController controller;
    private final ObservableList<Proveedor> suppliers = FXCollections.observableArrayList();
    private final TextField nameField = new TextField();
    private final TextField phoneField = new TextField();
    private final TextField emailField = new TextField();
    private final TextField notesField = new TextField();
    private int editingId;

    public SuppliersDialog(AppStateController controller) {
        this.controller = controller;

        getStyleClass().add("modal-card");
        setPrefWidth(760);
        setMaxWidth(760);
        setMaxHeight(580);
        setSpacing(14);
        setPadding(new Insets(22));

        Label title = new Label("Gestión de Proveedores");
        title.getStyleClass().add("modal-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button closeIcon = new Button();
        closeIcon.setGraphic(GlyphFactory.create("\uE711", 13, "#FFFFFF"));
        closeIcon.getStyleClass().add("small-icon-button");
        closeIcon.setOnAction(e -> controller.closeModal());
        HBox header = new HBox(10, title, spacer, closeIcon);
        header.setAlignment(Pos.CENTER_LEFT);

        // Inline form
        nameField.setPromptText("Nombre / Razón Social *");
        phoneField.setPromptText("Teléfono");
        emailField.setPromptText("Email");
        notesField.setPromptText("Notas / Rubro");

        HBox row1 = new HBox(8, nameField, phoneField);
        HBox.setHgrow(nameField, Priority.ALWAYS);
        HBox.setHgrow(phoneField, Priority.ALWAYS);

        HBox row2 = new HBox(8, emailField, notesField);
        HBox.setHgrow(emailField, Priority.ALWAYS);
        HBox.setHgrow(notesField, Priority.ALWAYS);

        Button clearBtn = new Button("Limpiar");
        clearBtn.getStyleClass().add("rounded-button");
        clearBtn.setOnAction(e -> clearForm());

        Button saveBtn = new Button("Guardar Proveedor");
        saveBtn.getStyleClass().add("primary-button");
        saveBtn.setOnAction(e -> saveSupplier());

        HBox formBtns = new HBox(8, clearBtn, saveBtn);
        formBtns.setAlignment(Pos.CENTER_RIGHT);

        // Table
        TableView<Proveedor> table = new TableView<>(suppliers);
        table.setPrefHeight(270);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("No hay proveedores cargados."));
        VBox.setVgrow(table, Priority.ALWAYS);

        TableColumn<Proveedor, String> nameCol = new TableColumn<>("Proveedor");
        nameCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getNombre()));

        TableColumn<Proveedor, String> telCol = new TableColumn<>("Teléfono");
        telCol.setPrefWidth(130);
        telCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTelefono()));

        TableColumn<Proveedor, String> emailCol = new TableColumn<>("Email");
        emailCol.setPrefWidth(150);
        emailCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getEmail()));

        TableColumn<Proveedor, String> notesCol = new TableColumn<>("Notas");
        notesCol.setPrefWidth(140);
        notesCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getNotas()));

        TableColumn<Proveedor, Void> actionsCol = new TableColumn<>("Acciones");
        actionsCol.setPrefWidth(95);
        actionsCol.setCellFactory(col -> new SupplierActionsCell(this::editSupplier, this::deleteSupplier));

        table.getColumns().addAll(List.of(nameCol, telCol, emailCol, notesCol, actionsCol));

        getChildren().addAll(header, row1, row2, formBtns, table);
        reload();
    }

    private void reload() {
        try {
            suppliers.setAll(controller.getServices().getProveedorService().getAll());
        } catch (Exception ex) {
            controller.setStatus(ex.getMessage());
        }
    }

    private void saveSupplier() {
        Proveedor p = new Proveedor();
        p.setId(editingId);
        p.setNombre(nameField.getText());
        p.setTelefono(phoneField.getText());
        p.setEmail(emailField.getText());
        p.setNotas(notesField.getText());
        try {
            controller.getServices().getProveedorService().save(p);
            controller.setStatus(editingId == 0 ? "Proveedor creado." : "Proveedor actualizado.");
            clearForm();
            reload();
        } catch (Exception ex) {
            controller.setStatus(ex.getMessage());
        }
    }

    private void editSupplier(Proveedor p) {
        editingId = p.getId();
        nameField.setText(p.getNombre());
        phoneField.setText(p.getTelefono());
        emailField.setText(p.getEmail());
        notesField.setText(p.getNotas());
    }

    private void deleteSupplier(Proveedor p) {
        try {
            controller.getServices().getProveedorService().delete(p.getId());
            controller.setStatus("Proveedor '" + p.getNombre() + "' eliminado.");
            if (editingId == p.getId()) {
                clearForm();
            }
            reload();
        } catch (Exception ex) {
            controller.setStatus(ex.getMessage());
        }
    }

    private void clearForm() {
        editingId = 0;
        nameField.clear();
        phoneField.clear();
        emailField.clear();
        notesField.clear();
    }
}
