package com.despensaisabel.pos.ui.view;

import com.despensaisabel.pos.model.PaymentMethod;
import com.despensaisabel.pos.ui.AppStateController;
import com.despensaisabel.pos.ui.util.AsyncRunner;
import com.despensaisabel.pos.ui.util.CurrencyFormatter;
import com.despensaisabel.pos.ui.util.NumericFieldHelper;
import com.despensaisabel.pos.ui.util.UiButtonHelper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

public class PaymentConfigPane extends VBox {

    private final AppStateController controller;
    private final Map<String, TextField> percentFields = new LinkedHashMap<>();
    private final Label feedbackLabel = new Label("");

    public PaymentConfigPane(AppStateController controller) {
        this.controller = controller;
        setSpacing(14);
        setPadding(new Insets(4, 0, 0, 0));

        VBox card = new VBox(14);
        card.getStyleClass().add("pos-inner-card");
        card.setPadding(new Insets(18));

        Label title = new Label("Intereses / Recargos Automáticos por Método de Pago");
        title.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        Label desc = new Label("Definí el porcentaje de interés que se aplicará automáticamente al seleccionar cada método de pago en el Punto de Venta. En caja siempre podrás editarlo o borrarlo manualmente antes de cobrar.");
        desc.getStyleClass().add("muted-text");
        desc.setWrapText(true);
        desc.setStyle("-fx-font-size: 12px;");

        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(10);

        PaymentMethod[] methods = PaymentMethod.values();
        for (int i = 0; i < methods.length; i++) {
            PaymentMethod method = methods[i];

            Label methodLbl = new Label(method.getButtonText() + " (" + method.getValue() + ")");
            methodLbl.setStyle("-fx-font-weight: bold; -fx-font-size: 13px;");
            methodLbl.setMinWidth(220);

            TextField field = new TextField("0");
            field.setPrefWidth(110);
            field.setPromptText("0");
            NumericFieldHelper.enableAutoSelect(field);
            percentFields.put(method.getValue(), field);

            Label pctLbl = new Label("%");
            pctLbl.getStyleClass().add("muted-text");
            pctLbl.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");

            HBox inputBox = new HBox(6, field, pctLbl);
            inputBox.setAlignment(Pos.CENTER_LEFT);

            grid.add(methodLbl, 0, i);
            grid.add(inputBox, 1, i);
        }

        feedbackLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #4ADE80;");

        Button resetBtn = new Button("Restablecer todo a 0%");
        resetBtn.getStyleClass().add("rounded-button");
        resetBtn.setOnAction(e -> {
            for (TextField tf : percentFields.values()) {
                tf.setText("0");
            }
            feedbackLabel.setText("Valores puestos en 0%. Hacé clic en Guardar para confirmar.");
            feedbackLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #FBBF24;");
        });

        Button saveBtn = new Button("Guardar Configuración de Intereses");
        saveBtn.getStyleClass().add("primary-button");
        saveBtn.setOnAction(e -> saveAll());

        FlowPane actions = UiButtonHelper.createActionBar(10, 8, resetBtn, saveBtn);

        card.getChildren().addAll(title, desc, grid, feedbackLabel, actions);
        VBox.setVgrow(card, Priority.NEVER);
        getChildren().add(card);
    }

    public void refresh() {
        AsyncRunner.run(
                () -> controller.getServices().getPaymentConfigService().getRecargoMap(),
                map -> {
                    for (Map.Entry<String, TextField> entry : percentFields.entrySet()) {
                        BigDecimal val = map.getOrDefault(entry.getKey(), BigDecimal.ZERO);
                        entry.getValue().setText(formatPercent(val));
                    }
                    feedbackLabel.setText("");
                },
                ex -> controller.setStatus("Error al cargar intereses: " + ex.getMessage())
        );
    }

    private void saveAll() {
        Map<String, BigDecimal> toSave = new LinkedHashMap<>();
        for (Map.Entry<String, TextField> entry : percentFields.entrySet()) {
            String raw = entry.getValue().getText();
            BigDecimal parsed = (raw == null || raw.isBlank()) ? BigDecimal.ZERO : CurrencyFormatter.parseDecimal(raw);
            if (parsed == null) {
                feedbackLabel.setText("Ingresá un número válido para " + entry.getKey() + ".");
                feedbackLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #F87171;");
                return;
            }
            toSave.put(entry.getKey(), parsed);
        }

        AsyncRunner.runVoid(
                () -> controller.getServices().getPaymentConfigService().saveRecargos(toSave),
                () -> {
                    feedbackLabel.setText("Intereses guardados correctamente. Ya aplican automáticamente en el POS.");
                    feedbackLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #4ADE80;");
                    controller.setStatus("Intereses por método de pago actualizados.");
                    controller.notifyDataChanged();
                },
                ex -> {
                    feedbackLabel.setText(ex.getMessage());
                    feedbackLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #F87171;");
                    controller.setStatus(ex.getMessage());
                }
        );
    }

    private String formatPercent(BigDecimal value) {
        if (value == null || value.compareTo(BigDecimal.ZERO) == 0) {
            return "0";
        }
        return value.stripTrailingZeros().scale() <= 0
                ? value.toBigInteger().toString()
                : value.stripTrailingZeros().toPlainString();
    }
}
