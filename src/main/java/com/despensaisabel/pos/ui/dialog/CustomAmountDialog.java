package com.despensaisabel.pos.ui.dialog;

import com.despensaisabel.pos.ui.util.CurrencyFormatter;
import com.despensaisabel.pos.ui.util.FormLabelFactory;
import com.despensaisabel.pos.ui.util.NumericFieldHelper;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.function.BiConsumer;

public class CustomAmountDialog extends VBox {

    public CustomAmountDialog(BiConsumer<String, BigDecimal> onConfirm, Runnable onCancel) {
        getStyleClass().add("modal-card");
        setPrefWidth(350);
        setMaxWidth(350);
        setMaxHeight(USE_PREF_SIZE);
        setSpacing(10);
        setPadding(new Insets(28));

        Label title = new Label("Agregar producto manual");
        title.getStyleClass().add("modal-title");

        HBox nameLabel = FormLabelFactory.required("Nombre / Descripción");
        TextField nameField = new TextField("Varios");
        nameField.setStyle("-fx-font-size: 16px;");
        NumericFieldHelper.enableAutoSelect(nameField);

        HBox priceLabel = FormLabelFactory.required("Monto ($)");
        TextField priceField = new TextField();
        priceField.setStyle("-fx-font-size: 18px;");
        NumericFieldHelper.enableAutoSelect(priceField);

        Button cancelBtn = new Button("Cancelar");
        cancelBtn.getStyleClass().add("rounded-button");
        cancelBtn.setMaxWidth(Double.MAX_VALUE);
        cancelBtn.setOnAction(e -> onCancel.run());

        Button addBtn = new Button("Agregar");
        addBtn.getStyleClass().add("primary-button");
        addBtn.setMaxWidth(Double.MAX_VALUE);
        addBtn.setDisable(true);

        Runnable validate = () -> {
            BigDecimal price = CurrencyFormatter.parseDecimal(priceField.getText());
            boolean valid = !nameField.getText().isBlank() && price != null && price.compareTo(BigDecimal.ZERO) > 0;
            addBtn.setDisable(!valid);
        };
        nameField.textProperty().addListener((obs, o, n) -> validate.run());
        priceField.textProperty().addListener((obs, o, n) -> validate.run());

        Runnable submit = () -> {
            BigDecimal price = CurrencyFormatter.parseDecimal(priceField.getText());
            if (!nameField.getText().isBlank() && price != null && price.compareTo(BigDecimal.ZERO) > 0) {
                onConfirm.accept(nameField.getText().trim(), price);
            }
        };

        addBtn.setOnAction(e -> submit.run());
        priceField.setOnAction(e -> submit.run());

        HBox buttons = new HBox(10, cancelBtn, addBtn);
        HBox.setHgrow(cancelBtn, Priority.ALWAYS);
        HBox.setHgrow(addBtn, Priority.ALWAYS);
        VBox.setMargin(buttons, new Insets(10, 0, 0, 0));

        getChildren().addAll(title, nameLabel, nameField, priceLabel, priceField, buttons);
    }
}
