package com.despensaisabel.pos.ui.dialog;

import com.despensaisabel.pos.model.PaymentEntry;
import com.despensaisabel.pos.model.PaymentMethod;
import com.despensaisabel.pos.ui.util.CurrencyFormatter;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

public class MixedPaymentDialog extends VBox {

    public MixedPaymentDialog(
            BigDecimal totalSale,
            Consumer<List<PaymentEntry>> onConfirm,
            Runnable onCancel) {
        getStyleClass().add("modal-card");
        setPrefWidth(430);
        setMaxWidth(430);
        setMaxHeight(USE_PREF_SIZE);
        setSpacing(12);
        setPadding(new Insets(24));

        Label title = new Label("Pago Mixto (Dividir Total)");
        title.getStyleClass().add("modal-title");

        Label totalLbl = new Label("Total a cobrar: " + CurrencyFormatter.format(totalSale));
        totalLbl.getStyleClass().add("total-text");
        totalLbl.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        List<String> methodValues = Arrays.stream(PaymentMethod.values())
                .map(PaymentMethod::getValue)
                .toList();

        ComboBox<String> method1Combo = new ComboBox<>(FXCollections.observableArrayList(methodValues));
        method1Combo.setValue(PaymentMethod.EFECTIVO.getValue());
        method1Combo.setMaxWidth(Double.MAX_VALUE);

        BigDecimal half = totalSale.divide(new BigDecimal("2"), 2, RoundingMode.HALF_UP);
        TextField amount1Field = new TextField(half.toPlainString());

        ComboBox<String> method2Combo = new ComboBox<>(FXCollections.observableArrayList(methodValues));
        method2Combo.setValue(PaymentMethod.TRANSFERENCIA.getValue());
        method2Combo.setMaxWidth(Double.MAX_VALUE);

        TextField amount2Field = new TextField(totalSale.subtract(half).toPlainString());
        amount2Field.setEditable(false);

        Label feedbackLabel = new Label("");
        feedbackLabel.setStyle("-fx-font-size: 12px;");

        Button confirmBtn = new Button("Confirmar Pago Mixto");
        confirmBtn.getStyleClass().add("primary-button");
        confirmBtn.setMaxWidth(Double.MAX_VALUE);

        Runnable recalc = () -> {
            BigDecimal m1 = CurrencyFormatter.parseDecimal(amount1Field.getText());
            if (m1 == null || m1.compareTo(BigDecimal.ZERO) <= 0 || m1.compareTo(totalSale) >= 0) {
                amount2Field.setText("0.00");
                feedbackLabel.setText("El primer monto debe ser mayor a $0 y menor al total.");
                feedbackLabel.setStyle("-fx-text-fill: #F87171; -fx-font-size: 12px;");
                confirmBtn.setDisable(true);
                return;
            }
            if (method1Combo.getValue().equals(method2Combo.getValue())) {
                feedbackLabel.setText("Elegí dos métodos de pago diferentes.");
                feedbackLabel.setStyle("-fx-text-fill: #FBBF24; -fx-font-size: 12px;");
                confirmBtn.setDisable(true);
                return;
            }
            BigDecimal m2 = totalSale.subtract(m1).setScale(2, RoundingMode.HALF_UP);
            amount2Field.setText(m2.toPlainString());
            feedbackLabel.setText("Restante en " + method2Combo.getValue() + ": " + CurrencyFormatter.format(m2));
            feedbackLabel.setStyle("-fx-text-fill: #4ADE80; -fx-font-size: 12px;");
            confirmBtn.setDisable(false);
        };

        amount1Field.textProperty().addListener((o, a, b) -> recalc.run());
        method1Combo.valueProperty().addListener((o, a, b) -> recalc.run());
        method2Combo.valueProperty().addListener((o, a, b) -> recalc.run());
        recalc.run();

        confirmBtn.setOnAction(e -> {
            BigDecimal m1 = CurrencyFormatter.parseDecimal(amount1Field.getText());
            if (m1 == null) {
                return;
            }
            BigDecimal m2 = totalSale.subtract(m1).setScale(2, RoundingMode.HALF_UP);
            onConfirm.accept(List.of(
                    new PaymentEntry(method1Combo.getValue(), m1.setScale(2, RoundingMode.HALF_UP)),
                    new PaymentEntry(method2Combo.getValue(), m2)
            ));
        });

        Button cancelBtn = new Button("Cancelar");
        cancelBtn.getStyleClass().add("rounded-button");
        cancelBtn.setMaxWidth(Double.MAX_VALUE);
        cancelBtn.setOnAction(e -> onCancel.run());

        HBox buttons = new HBox(10, cancelBtn, confirmBtn);
        HBox.setHgrow(cancelBtn, Priority.ALWAYS);
        HBox.setHgrow(confirmBtn, Priority.ALWAYS);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        getChildren().addAll(
                title,
                totalLbl,
                mutedLabel("Primer método de pago"), method1Combo,
                mutedLabel("Monto primer pago ($)"), amount1Field,
                mutedLabel("Segundo método de pago"), method2Combo,
                mutedLabel("Monto segundo pago ($)"), amount2Field,
                feedbackLabel,
                buttons
        );
    }

    private Label mutedLabel(String text) {
        Label lbl = new Label(text);
        lbl.getStyleClass().add("muted-text");
        return lbl;
    }
}
