package com.despensaisabel.pos.ui.dialog;

import com.despensaisabel.pos.model.Category;
import com.despensaisabel.pos.ui.AppStateController;
import com.despensaisabel.pos.ui.util.CurrencyFormatter;
import com.despensaisabel.pos.ui.util.GlyphFactory;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class BulkPriceAdjustDialog extends VBox {

    public BulkPriceAdjustDialog(AppStateController controller, Runnable onApplied) {
        getStyleClass().add("modal-card");
        setPrefWidth(440);
        setMaxWidth(440);
        setMaxHeight(USE_PREF_SIZE);
        setSpacing(10);
        setPadding(new Insets(24));

        Label title = new Label("Ajuste Masivo de Precios");
        title.getStyleClass().add("modal-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button closeIcon = new Button();
        closeIcon.setGraphic(GlyphFactory.create("\uE711", 13, "#FFFFFF"));
        closeIcon.getStyleClass().add("small-icon-button");
        closeIcon.setOnAction(e -> controller.closeModal());
        HBox header = new HBox(title, spacer, closeIcon);
        header.setAlignment(Pos.CENTER_LEFT);

        List<Category> cats = new ArrayList<>();
        cats.add(new Category(0, "Todas las categorías"));
        try {
            cats.addAll(controller.getServices().getCategoryService().getAllCategories());
        } catch (Exception ignored) {
        }

        ComboBox<Category> categoryCombo = new ComboBox<>(FXCollections.observableArrayList(cats));
        categoryCombo.setValue(cats.get(0));
        categoryCombo.setMaxWidth(Double.MAX_VALUE);

        TextField percentField = new TextField("10");
        percentField.setPromptText("Ej. 10 para +10%, -5 para -5%");

        ComboBox<String> roundingCombo = new ComboBox<>(FXCollections.observableArrayList(
                "Sin redondeo (exacto)",
                "Redondear a $10",
                "Redondear a $50",
                "Redondear a $100"));
        roundingCombo.setValue("Redondear a $10");
        roundingCombo.setMaxWidth(Double.MAX_VALUE);

        TextField motivoField = new TextField();
        motivoField.setPromptText("Motivo (ej. Actualización de lista proveedor)");

        Button cancelBtn = new Button("Cancelar");
        cancelBtn.getStyleClass().add("rounded-button");
        cancelBtn.setMaxWidth(Double.MAX_VALUE);
        cancelBtn.setOnAction(e -> controller.closeModal());

        Button applyBtn = new Button("Aplicar Aumento / Baja");
        applyBtn.getStyleClass().add("primary-button");
        applyBtn.setMaxWidth(Double.MAX_VALUE);
        applyBtn.setOnAction(e -> {
            BigDecimal percent = CurrencyFormatter.parseDecimal(percentField.getText());
            if (percent == null || percent.compareTo(BigDecimal.ZERO) == 0) {
                controller.setStatus("Ingresá un porcentaje válido distinto de 0.");
                return;
            }
            Category selected = categoryCombo.getValue();
            Integer catId = (selected != null && selected.getId() > 0) ? selected.getId() : null;
            String catLabel = selected != null ? selected.getName() : "Todas";
            int step = switch (roundingCombo.getSelectionModel().getSelectedIndex()) {
                case 1 -> 10;
                case 2 -> 50;
                case 3 -> 100;
                default -> 1;
            };
            try {
                int count = controller.getServices().getProductService()
                        .bulkAdjustPrices(catId, catLabel, percent, step, motivoField.getText().trim());
                controller.closeModal();
                controller.setStatus("Ajuste aplicado a " + count + " producto(s) (" + percent + "%).");
                onApplied.run();
            } catch (Exception ex) {
                controller.setStatus(ex.getMessage());
            }
        });

        HBox buttons = new HBox(10, cancelBtn, applyBtn);
        HBox.setHgrow(cancelBtn, Priority.ALWAYS);
        HBox.setHgrow(applyBtn, Priority.ALWAYS);
        VBox.setMargin(buttons, new Insets(10, 0, 0, 0));

        getChildren().addAll(
                header,
                mutedLabel("Categoría objetivo"), categoryCombo,
                mutedLabel("Porcentaje de cambio (%)"), percentField,
                mutedLabel("Redondeo de precio de venta"), roundingCombo,
                mutedLabel("Motivo (opcional)"), motivoField,
                buttons
        );
    }

    private Label mutedLabel(String text) {
        Label lbl = new Label(text);
        lbl.getStyleClass().add("muted-text");
        return lbl;
    }
}
