package com.despensaisabel.pos.ui.dialog;

import com.despensaisabel.pos.ui.util.CurrencyFormatter;
import com.despensaisabel.pos.ui.util.FormLabelFactory;
import com.despensaisabel.pos.ui.util.NumericFieldHelper;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.function.Consumer;

public class CajaInicialDialog extends VBox {

    public CajaInicialDialog(BigDecimal currentInitial, Consumer<BigDecimal> onSave) {
        getStyleClass().add("modal-card");
        setPrefWidth(350);
        setMaxWidth(350);
        setMaxHeight(USE_PREF_SIZE);
        setSpacing(10);
        setPadding(new Insets(28));

        Label title = new Label("Monto en Caja");
        title.getStyleClass().add("modal-title");

        Label desc = new Label("Ingresá el monto de dinero disponible en la caja física al comienzo del turno.");
        desc.getStyleClass().add("muted-text");
        desc.setWrapText(true);

        HBox fieldLabel = FormLabelFactory.required("Monto Inicial ($)");
        VBox.setMargin(fieldLabel, new Insets(8, 0, 0, 0));

        TextField amountField = new TextField();
        amountField.setStyle("-fx-font-size: 16px;");
        if (currentInitial != null) {
            amountField.setText(currentInitial.toPlainString());
        }
        NumericFieldHelper.enableAutoSelect(amountField);

        Button saveBtn = new Button("Guardar Caja");
        saveBtn.getStyleClass().add("primary-button");
        saveBtn.setMaxWidth(Double.MAX_VALUE);
        saveBtn.setPrefHeight(42);
        VBox.setMargin(saveBtn, new Insets(12, 0, 0, 0));

        Runnable updateBtn = () -> {
            BigDecimal parsed = CurrencyFormatter.parseDecimal(amountField.getText());
            saveBtn.setDisable(parsed == null || parsed.compareTo(BigDecimal.ZERO) < 0);
        };
        amountField.textProperty().addListener((obs, o, n) -> updateBtn.run());
        updateBtn.run();

        Runnable submit = () -> {
            BigDecimal parsed = CurrencyFormatter.parseDecimal(amountField.getText());
            if (parsed != null && parsed.compareTo(BigDecimal.ZERO) >= 0) {
                onSave.accept(parsed);
            }
        };

        saveBtn.setOnAction(e -> submit.run());
        amountField.setOnAction(e -> submit.run());

        getChildren().addAll(title, desc, fieldLabel, amountField, saveBtn);
    }
}
