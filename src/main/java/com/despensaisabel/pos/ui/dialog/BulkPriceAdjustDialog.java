package com.despensaisabel.pos.ui.dialog;

import com.despensaisabel.pos.model.Brand;
import com.despensaisabel.pos.model.Category;
import com.despensaisabel.pos.ui.AppStateController;
import com.despensaisabel.pos.ui.util.CurrencyFormatter;
import com.despensaisabel.pos.ui.util.FormLabelFactory;
import com.despensaisabel.pos.ui.util.GlyphFactory;
import com.despensaisabel.pos.ui.util.UiButtonHelper;
import com.despensaisabel.pos.ui.util.NumericFieldHelper;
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
        setPrefWidth(460);
        setMaxWidth(460);
        setMaxHeight(USE_PREF_SIZE);
        setSpacing(10);
        setPadding(new Insets(22));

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

        List<Brand> brands = new ArrayList<>();
        brands.add(new Brand(0, "Todas las marcas"));
        try {
            brands.addAll(controller.getServices().getBrandService().getAllBrands());
        } catch (Exception ignored) {
        }

        ComboBox<Category> categoryCombo = new ComboBox<>(FXCollections.observableArrayList(cats));
        categoryCombo.setValue(cats.get(0));
        categoryCombo.setMaxWidth(Double.MAX_VALUE);

        ComboBox<Brand> brandCombo = new ComboBox<>(FXCollections.observableArrayList(brands));
        brandCombo.setValue(brands.get(0));
        brandCombo.setMaxWidth(Double.MAX_VALUE);

        Label affectedPreview = new Label("");
        affectedPreview.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #38BDF8;");

        Runnable refreshAffectedCount = () -> {
            Category selCat = categoryCombo.getValue();
            Brand selBrand = brandCombo.getValue();
            Integer catId = (selCat != null && selCat.getId() > 0) ? selCat.getId() : null;
            Integer brandId = (selBrand != null && selBrand.getId() > 0) ? selBrand.getId() : null;
            int count = controller.getServices().getProductService().countForBulkAdjust(catId, brandId);
            affectedPreview.setText("Productos alcanzados por el filtro: " + count);
        };
        categoryCombo.valueProperty().addListener((o, a, b) -> refreshAffectedCount.run());
        brandCombo.valueProperty().addListener((o, a, b) -> refreshAffectedCount.run());
        refreshAffectedCount.run();

        TextField percentField = new TextField("10");
        percentField.setPromptText("Ej. 10 para +10%, -5 para -5%");
        NumericFieldHelper.enableAutoSelect(percentField);

        ComboBox<String> roundingCombo = new ComboBox<>(FXCollections.observableArrayList(
                "Sin redondeo (exacto)",
                "Redondear a $10",
                "Redondear a $50",
                "Redondear a $100"));
        roundingCombo.setValue("Redondear a $10");
        roundingCombo.setMaxWidth(Double.MAX_VALUE);

        TextField motivoField = new TextField();
        motivoField.setPromptText("Motivo (ej. Nueva lista de precios Coca-Cola)");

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
            Category selectedCat = categoryCombo.getValue();
            Integer catId = (selectedCat != null && selectedCat.getId() > 0) ? selectedCat.getId() : null;
            String catLabel = selectedCat != null ? selectedCat.getName() : "Todas";

            Brand selectedBrand = brandCombo.getValue();
            Integer brandId = (selectedBrand != null && selectedBrand.getId() > 0) ? selectedBrand.getId() : null;
            String brandLabel = selectedBrand != null ? selectedBrand.getName() : "Todas";

            int step = switch (roundingCombo.getSelectionModel().getSelectedIndex()) {
                case 1 -> 10;
                case 2 -> 50;
                case 3 -> 100;
                default -> 1;
            };
            try {
                int count = controller.getServices().getProductService()
                        .bulkAdjustPrices(catId, catLabel, brandId, brandLabel, percent, step, motivoField.getText().trim());
                controller.closeModal();
                controller.setStatus("Ajuste aplicado a " + count + " producto(s) (" + percent + "%).");
                onApplied.run();
            } catch (Exception ex) {
                controller.setStatus(ex.getMessage());
            }
        });

        UiButtonHelper.preventTruncation(cancelBtn, applyBtn);
        HBox buttons = new HBox(10, cancelBtn, applyBtn);
        HBox.setHgrow(cancelBtn, Priority.ALWAYS);
        HBox.setHgrow(applyBtn, Priority.ALWAYS);
        VBox.setMargin(buttons, new Insets(8, 0, 0, 0));

        getChildren().addAll(
                header,
                FormLabelFactory.requiredLegend(),
                mutedLabel("Categoría objetivo"), categoryCombo,
                mutedLabel("Marca objetivo"), brandCombo,
                affectedPreview,
                FormLabelFactory.required("Porcentaje de cambio (%)"), percentField,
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
