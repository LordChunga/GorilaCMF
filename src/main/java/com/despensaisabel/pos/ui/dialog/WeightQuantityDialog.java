package com.despensaisabel.pos.ui.dialog;

import com.despensaisabel.pos.model.Product;
import com.despensaisabel.pos.model.UnitType;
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
import java.util.function.Consumer;

public class WeightQuantityDialog extends VBox {

    public WeightQuantityDialog(
            Product product,
            Consumer<BigDecimal> onConfirm,
            Runnable onCancel,
            Consumer<String> onError) {
        getStyleClass().add("modal-card");
        setPrefWidth(350);
        setMaxWidth(350);
        setMaxHeight(USE_PREF_SIZE);
        setSpacing(12);
        setPadding(new Insets(28));

        Label title = new Label("Ingrese la cantidad");
        title.getStyleClass().add("modal-title");

        UnitType unitType = UnitType.fromLabel(product.getUnitType());
        HBox unitLabel = FormLabelFactory.required(unitType.getDialogQuantityLabel());

        TextField qtyField = new TextField();
        qtyField.setStyle("-fx-font-size: 18px;");
        NumericFieldHelper.enableAutoSelect(qtyField);

        Button cancelBtn = new Button("Cancelar");
        cancelBtn.getStyleClass().add("rounded-button");
        cancelBtn.setMaxWidth(Double.MAX_VALUE);
        cancelBtn.setOnAction(e -> onCancel.run());

        Button confirmBtn = new Button("Confirmar");
        confirmBtn.getStyleClass().add("primary-button");
        confirmBtn.setMaxWidth(Double.MAX_VALUE);
        confirmBtn.setDisable(true);

        qtyField.textProperty().addListener((obs, oldVal, newVal) ->
                confirmBtn.setDisable(newVal == null || newVal.isBlank()));

        Runnable submit = () -> {
            BigDecimal qty = CurrencyFormatter.parseDecimal(qtyField.getText());
            if (qty == null || qty.compareTo(BigDecimal.ZERO) <= 0) {
                onError.accept("Ingresá una cantidad válida mayor a 0.");
                return;
            }
            onConfirm.accept(qty);
        };

        confirmBtn.setOnAction(e -> submit.run());
        qtyField.setOnAction(e -> submit.run());

        HBox buttons = new HBox(10, cancelBtn, confirmBtn);
        HBox.setHgrow(cancelBtn, Priority.ALWAYS);
        HBox.setHgrow(confirmBtn, Priority.ALWAYS);
        VBox.setMargin(buttons, new Insets(8, 0, 0, 0));

        getChildren().addAll(title, unitLabel, qtyField, buttons);
    }
}
