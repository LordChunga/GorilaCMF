package com.despensaisabel.pos.ui.dialog;

import com.despensaisabel.pos.model.Category;
import com.despensaisabel.pos.model.Product;
import com.despensaisabel.pos.model.PromoItem;
import com.despensaisabel.pos.model.PromoPriceSummary;
import com.despensaisabel.pos.model.PromoPricingMode;
import com.despensaisabel.pos.service.PromoPricingCalculator;
import com.despensaisabel.pos.ui.AppStateController;
import com.despensaisabel.pos.ui.cell.CurrencyTableCell;
import com.despensaisabel.pos.ui.cell.PromoComponentRemoveCell;
import com.despensaisabel.pos.ui.util.CurrencyFormatter;
import com.despensaisabel.pos.ui.util.FormLabelFactory;
import com.despensaisabel.pos.ui.util.GlyphFactory;
import com.despensaisabel.pos.ui.util.NumericFieldHelper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PromoFormDialog extends VBox {

    private final AppStateController controller;
    private final Runnable onChanged;

    private final ObservableList<Category> categories = FXCollections.observableArrayList();
    private final ObservableList<Product> availableComponents = FXCollections.observableArrayList();
    private final ObservableList<PromoItem> promoItems = FXCollections.observableArrayList();

    private int editingPromoId;
    private final TextField nameField = new TextField();
    private final TextField barcodeField = new TextField();
    private final ComboBox<Category> categoryCombo = new ComboBox<>(categories);
    private final TextField newCategoryField = new TextField();

    private final TextField componentSearchField = new TextField();
    private final ComboBox<Product> componentCombo = new ComboBox<>(availableComponents);
    private final TextField componentQtyField = new TextField("1");

    private final ComboBox<PromoPricingMode> modeCombo = new ComboBox<>(
            FXCollections.observableArrayList(PromoPricingMode.values()));
    private final TextField fixedPriceField = new TextField("0");
    private final TextField discountPercentField = new TextField("10");
    private final ComboBox<String> roundingCombo = new ComboBox<>(FXCollections.observableArrayList(
            "Sin redondeo (exacto)",
            "Redondear a $10",
            "Redondear a $50",
            "Redondear a $100"));

    private final VBox fixedModeBox = new VBox(5);
    private final VBox discountModeBox = new VBox(6);

    private final Label costSummaryVal = new Label("$ 0,00");
    private final Label regularPriceVal = new Label("$ 0,00");
    private final Label finalPriceVal = new Label("$ 0,00");
    private final Label stockArmableVal = new Label("0 combos");
    private final Label savingsProfitBanner = new Label("Agregá productos para calcular costo y ganancia.");

    private final Button saveBtn = new Button("Guardar Promoción");
    private final Button deleteBtn = new Button("Eliminar");

    public PromoFormDialog(AppStateController controller, Product promoToEdit, Runnable onChanged) {
        this.controller = controller;
        this.onChanged = onChanged;

        getStyleClass().add("modal-card");
        setPrefWidth(760);
        setMaxWidth(760);
        setMaxHeight(610);
        setPadding(new Insets(20));

        Label title = new Label(promoToEdit != null ? "Editar Promoción / Combo" : "Nueva Promoción / Combo");
        title.getStyleClass().add("modal-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button closeBtn = new Button();
        closeBtn.setGraphic(GlyphFactory.create("\uE711", 13, "#FFFFFF"));
        closeBtn.getStyleClass().add("small-icon-button");
        closeBtn.setTooltip(new Tooltip("Cerrar"));
        closeBtn.setOnAction(e -> controller.closeModal());
        HBox header = new HBox(10, title, spacer, closeBtn);
        header.setAlignment(Pos.CENTER_LEFT);

        VBox content = new VBox(12,
                header,
                FormLabelFactory.requiredLegend(),
                buildMetadataSection(),
                buildComponentsSection(),
                buildPricingSection(),
                buildFooterButtons()
        );
        content.setPadding(new Insets(0, 6, 4, 0));

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        getChildren().add(scroll);

        NumericFieldHelper.enableAutoSelect(componentQtyField, fixedPriceField, discountPercentField);
        wireListeners();
        loadCategories();
        loadAvailableComponents("");

        if (promoToEdit != null) {
            populatePromo(promoToEdit);
        } else {
            clearForm();
        }
    }

    private VBox buildMetadataSection() {
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(8);
        ColumnConstraints c1 = new ColumnConstraints();
        c1.setPercentWidth(55);
        ColumnConstraints c2 = new ColumnConstraints();
        c2.setPercentWidth(45);
        grid.getColumnConstraints().addAll(c1, c2);

        nameField.setPromptText("Ej: Promo Fernet 750ml + 2 Cocas 2.25L");
        barcodeField.setPromptText("Opcional (dejalo vacío si no tiene código de barras)");
        categoryCombo.setMaxWidth(Double.MAX_VALUE);
        categoryCombo.setPromptText("Elegí o creá categoría (ej: Promociones)");

        newCategoryField.setPromptText("Nueva categoría...");
        HBox.setHgrow(newCategoryField, Priority.ALWAYS);
        Button addCatBtn = new Button("+");
        addCatBtn.getStyleClass().add("rounded-button");
        addCatBtn.setStyle("-fx-min-height: 34; -fx-padding: 4 12 4 12;");
        addCatBtn.setDisable(true);
        newCategoryField.textProperty().addListener((o, a, n) -> addCatBtn.setDisable(n == null || n.isBlank()));
        addCatBtn.setOnAction(e -> createCategoryInline());
        HBox newCatRow = new HBox(6, newCategoryField, addCatBtn);

        grid.add(new VBox(4, FormLabelFactory.required("Nombre de la promoción"), nameField), 0, 0);
        grid.add(new VBox(4, FormLabelFactory.optional("Código de barras (opcional)"), barcodeField), 1, 0);
        grid.add(new VBox(4, FormLabelFactory.required("Categoría"), categoryCombo), 0, 1);
        grid.add(new VBox(4, FormLabelFactory.optional("Crear categoría rápida"), newCatRow), 1, 1);

        VBox card = new VBox(8, grid);
        card.getStyleClass().add("pos-inner-card");
        card.setPadding(new Insets(12));
        return card;
    }

    private VBox buildComponentsSection() {
        Label secTitle = new Label("Productos incluidos en la promoción");
        secTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 13.5px;");
        Label secHint = new Label("El costo y el stock armable se calculan automáticamente a partir de estos productos.");
        secHint.getStyleClass().add("muted-text");
        secHint.setStyle("-fx-font-size: 11.5px;");

        componentSearchField.setPromptText("Filtrar producto por nombre o código...");
        componentSearchField.setPrefWidth(190);
        componentSearchField.textProperty().addListener((o, a, text) -> loadAvailableComponents(text));

        componentCombo.setMaxWidth(Double.MAX_VALUE);
        componentCombo.setPromptText("Seleccioná un producto...");
        HBox.setHgrow(componentCombo, Priority.ALWAYS);

        componentQtyField.setPrefWidth(72);
        componentQtyField.setPromptText("Cant");

        Button addCompBtn = new Button("+ Agregar");
        addCompBtn.getStyleClass().add("primary-button");
        addCompBtn.setStyle("-fx-min-height: 36; -fx-padding: 6 14 6 14;");
        addCompBtn.setOnAction(e -> addSelectedComponent());
        componentQtyField.setOnAction(e -> addSelectedComponent());

        HBox pickerRow = new HBox(8, componentSearchField, componentCombo, componentQtyField, addCompBtn);
        pickerRow.setAlignment(Pos.CENTER_LEFT);

        TableView<PromoItem> table = new TableView<>(promoItems);
        table.setPrefHeight(145);
        table.setMinHeight(120);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("Todavía no agregaste productos a esta promoción."));

        TableColumn<PromoItem, String> prodCol = new TableColumn<>("Producto");
        prodCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getComponentName()));

        TableColumn<PromoItem, String> qtyCol = new TableColumn<>("Cant.");
        qtyCol.setPrefWidth(70);
        qtyCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getQuantityDisplay()));

        TableColumn<PromoItem, BigDecimal> costCol = new TableColumn<>("Costo");
        costCol.setPrefWidth(95);
        costCol.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getLineCost()));
        costCol.setCellFactory(col -> new CurrencyTableCell<>());

        TableColumn<PromoItem, BigDecimal> regPriceCol = new TableColumn<>("Precio indiv.");
        regPriceCol.setPrefWidth(100);
        regPriceCol.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getLineRegularPrice()));
        regPriceCol.setCellFactory(col -> new CurrencyTableCell<>());

        TableColumn<PromoItem, String> stockCol = new TableColumn<>("Stock actual");
        stockCol.setPrefWidth(82);
        stockCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getComponentStock().stripTrailingZeros().toPlainString()));

        TableColumn<PromoItem, Void> delCol = new TableColumn<>("");
        delCol.setPrefWidth(40);
        delCol.setCellFactory(col -> new PromoComponentRemoveCell(item -> {
            promoItems.remove(item);
            recalculateSummary();
        }));

        table.getColumns().addAll(List.of(prodCol, qtyCol, costCol, regPriceCol, stockCol, delCol));

        VBox card = new VBox(8, secTitle, secHint, pickerRow, table);
        card.getStyleClass().add("pos-inner-card");
        card.setPadding(new Insets(12));
        return card;
    }

    private VBox buildPricingSection() {
        Label secTitle = new Label("Precio de Venta y Costo Automático");
        secTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 13.5px;");

        // Live KPI strip
        costSummaryVal.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #FBBF24;");
        regularPriceVal.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #B6B6C3;");
        finalPriceVal.setStyle("-fx-font-size: 17px; -fx-font-weight: bold; -fx-text-fill: #00E676;");
        stockArmableVal.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #38BDF8;");

        HBox kpiStrip = new HBox(12,
                buildMiniKpi("Costo automático", costSummaryVal),
                buildMiniKpi("Suma por separado", regularPriceVal),
                buildMiniKpi("Precio final promo", finalPriceVal),
                buildMiniKpi("Stock armable hoy", stockArmableVal)
        );
        kpiStrip.setAlignment(Pos.CENTER_LEFT);

        modeCombo.setValue(PromoPricingMode.FIXED);
        modeCombo.setMaxWidth(Double.MAX_VALUE);

        fixedPriceField.setPromptText("Ej: 16000");
        Label fixedHint = new Label("Precio redondo fijo en cartel. El costo se actualiza igual cuando comprás más caro.");
        fixedHint.getStyleClass().add("muted-text");
        fixedHint.setStyle("-fx-font-size: 11px;");
        fixedHint.setWrapText(true);
        fixedModeBox.getChildren().setAll(FormLabelFactory.required("Precio fijo de la promo ($)"), fixedPriceField, fixedHint);

        discountPercentField.setPromptText("Ej: 10 para 10% OFF");
        roundingCombo.setValue("Redondear a $10");
        roundingCombo.setMaxWidth(Double.MAX_VALUE);
        HBox pctRow = new HBox(10,
                new VBox(4, FormLabelFactory.required("Descuento (% OFF)"), discountPercentField),
                new VBox(4, FormLabelFactory.optional("Redondeo automático"), roundingCombo));
        HBox.setHgrow(pctRow.getChildren().get(0), Priority.ALWAYS);
        HBox.setHgrow(pctRow.getChildren().get(1), Priority.ALWAYS);
        Label pctHint = new Label("Si aumenta algún producto incluido (ej. ajuste masivo por marca), el precio de esta promo sube automáticamente respetando este descuento.");
        pctHint.getStyleClass().add("muted-text");
        pctHint.setStyle("-fx-font-size: 11px;");
        pctHint.setWrapText(true);
        discountModeBox.getChildren().setAll(pctRow, pctHint);

        savingsProfitBanner.setWrapText(true);
        savingsProfitBanner.setStyle("-fx-font-size: 12.5px; -fx-font-weight: bold;");

        VBox card = new VBox(10,
                secTitle,
                kpiStrip,
                new VBox(4, FormLabelFactory.required("Modo de precio de la promoción"), modeCombo),
                fixedModeBox,
                discountModeBox,
                savingsProfitBanner
        );
        card.getStyleClass().add("pos-inner-card");
        card.setPadding(new Insets(12));
        return card;
    }

    private VBox buildMiniKpi(String caption, Label valueLabel) {
        Label cap = new Label(caption);
        cap.getStyleClass().add("muted-text");
        cap.setStyle("-fx-font-size: 11px;");
        VBox box = new VBox(2, cap, valueLabel);
        box.setStyle("-fx-background-color: #16161E; -fx-background-radius: 8; -fx-padding: 8 10 8 10;");
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }

    private HBox buildFooterButtons() {
        Button cancelBtn = new Button("Cancelar");
        cancelBtn.getStyleClass().add("rounded-button");
        cancelBtn.setMaxWidth(Double.MAX_VALUE);
        cancelBtn.setOnAction(e -> controller.closeModal());

        deleteBtn.getStyleClass().add("danger-button");
        deleteBtn.setMaxWidth(Double.MAX_VALUE);
        deleteBtn.setOnAction(e -> deletePromo());

        saveBtn.getStyleClass().add("primary-button");
        saveBtn.setMaxWidth(Double.MAX_VALUE);
        saveBtn.setOnAction(e -> savePromo());

        HBox row = new HBox(10, cancelBtn, deleteBtn, saveBtn);
        HBox.setHgrow(cancelBtn, Priority.ALWAYS);
        HBox.setHgrow(deleteBtn, Priority.ALWAYS);
        HBox.setHgrow(saveBtn, Priority.ALWAYS);
        return row;
    }

    private void wireListeners() {
        nameField.textProperty().addListener((o, a, b) -> validateForm());
        categoryCombo.valueProperty().addListener((o, a, b) -> validateForm());
        modeCombo.valueProperty().addListener((o, a, b) -> {
            updatePricingModeVisibility();
            recalculateSummary();
        });
        fixedPriceField.textProperty().addListener((o, a, b) -> recalculateSummary());
        discountPercentField.textProperty().addListener((o, a, b) -> recalculateSummary());
        roundingCombo.valueProperty().addListener((o, a, b) -> recalculateSummary());
    }

    private void updatePricingModeVisibility() {
        boolean isFixed = modeCombo.getValue() != PromoPricingMode.DISCOUNT_PERCENT;
        fixedModeBox.setVisible(isFixed);
        fixedModeBox.setManaged(isFixed);
        discountModeBox.setVisible(!isFixed);
        discountModeBox.setManaged(!isFixed);
    }

    private void loadCategories() {
        try {
            List<Category> all = controller.getServices().getCategoryService().getAllCategories();
            categories.setAll(all);
            if (!categories.isEmpty() && categoryCombo.getValue() == null) {
                Optional<Category> promoCat = categories.stream()
                        .filter(c -> c.getName().toLowerCase().contains("promo"))
                        .findFirst();
                categoryCombo.setValue(promoCat.orElse(categories.get(0)));
            }
        } catch (Exception ex) {
            controller.setStatus("Error al cargar categorías: " + ex.getMessage());
        }
    }

    private void loadAvailableComponents(String query) {
        try {
            List<Product> list = controller.getServices().getProductService().getNonPromoProducts(query);
            availableComponents.setAll(list);
            if (!availableComponents.isEmpty()) {
                componentCombo.setValue(availableComponents.get(0));
            }
        } catch (Exception ex) {
            controller.setStatus("Error al cargar productos: " + ex.getMessage());
        }
    }

    private void createCategoryInline() {
        try {
            Category created = controller.getServices().getCategoryService().createCategory(newCategoryField.getText());
            loadCategories();
            categories.stream()
                    .filter(c -> c.getId() == created.getId())
                    .findFirst()
                    .ifPresent(categoryCombo::setValue);
            newCategoryField.clear();
            controller.setStatus("Categoría '" + created.getName() + "' creada.");
        } catch (Exception ex) {
            controller.setStatus(ex.getMessage());
        }
    }

    private void addSelectedComponent() {
        Product chosen = componentCombo.getValue();
        if (chosen == null) {
            controller.setStatus("Seleccioná un producto para agregar a la promoción.");
            return;
        }
        BigDecimal qty = CurrencyFormatter.parseDecimal(componentQtyField.getText());
        if (qty == null || qty.compareTo(BigDecimal.ZERO) <= 0) {
            controller.setStatus("Ingresá una cantidad válida mayor a 0.");
            return;
        }

        Optional<PromoItem> existing = promoItems.stream()
                .filter(i -> i.getComponentProductId() == chosen.getId())
                .findFirst();
        if (existing.isPresent()) {
            existing.get().setQuantity(existing.get().getQuantity().add(qty));
            // Refrescar lista observable
            int idx = promoItems.indexOf(existing.get());
            promoItems.set(idx, existing.get());
        } else {
            promoItems.add(new PromoItem(
                    chosen.getId(),
                    chosen.getName(),
                    chosen.getUnitType(),
                    chosen.getCostPrice(),
                    chosen.getSalePrice(),
                    chosen.getStock(),
                    qty
            ));
        }
        componentQtyField.setText("1");
        recalculateSummary();
    }

    private void populatePromo(Product p) {
        editingPromoId = p.getId();
        nameField.setText(p.getName());
        barcodeField.setText(p.getBarcode());
        categories.stream()
                .filter(c -> c.getId() == p.getCategoryId())
                .findFirst()
                .ifPresent(categoryCombo::setValue);
        modeCombo.setValue(p.getPromoPricingMode());
        fixedPriceField.setText(p.getSalePrice().stripTrailingZeros().toPlainString());
        discountPercentField.setText(p.getPromoDiscountPercent().stripTrailingZeros().toPlainString());
        roundingCombo.getSelectionModel().select(stepToIndex(p.getPromoRoundingStep()));

        List<PromoItem> items = p.getPromoItems();
        if (items == null || items.isEmpty()) {
            items = controller.getServices().getProductService().getPromoItems(p.getId());
        }
        promoItems.setAll(items);
        updatePricingModeVisibility();
        recalculateSummary();
    }

    private void clearForm() {
        editingPromoId = 0;
        nameField.clear();
        barcodeField.clear();
        promoItems.clear();
        modeCombo.setValue(PromoPricingMode.FIXED);
        fixedPriceField.setText("0");
        discountPercentField.setText("10");
        roundingCombo.setValue("Redondear a $10");
        updatePricingModeVisibility();
        recalculateSummary();
    }

    private void recalculateSummary() {
        PromoPricingMode mode = modeCombo.getValue() != null ? modeCombo.getValue() : PromoPricingMode.FIXED;
        BigDecimal fixedPrice = CurrencyFormatter.parseDecimal(fixedPriceField.getText());
        BigDecimal pct = CurrencyFormatter.parseDecimal(discountPercentField.getText());
        int step = indexToStep(roundingCombo.getSelectionModel().getSelectedIndex());

        PromoPriceSummary summary = PromoPricingCalculator.calculate(
                promoItems, mode, fixedPrice, pct, step);

        costSummaryVal.setText(CurrencyFormatter.format(summary.costTotal()));
        regularPriceVal.setText(CurrencyFormatter.format(summary.regularPriceTotal()));
        finalPriceVal.setText(CurrencyFormatter.format(summary.finalSalePrice()));
        stockArmableVal.setText(summary.availableStock().toBigInteger() + " combo(s)");

        if (promoItems.isEmpty()) {
            savingsProfitBanner.setText("Agregá al menos un producto para calcular el costo automático y la ganancia.");
            savingsProfitBanner.setStyle("-fx-font-size: 12px; -fx-text-fill: #B6B6C3;");
        } else if (summary.sellingBelowCost()) {
            savingsProfitBanner.setText("¡ATENCIÓN! Estás vendiendo por debajo del costo ("
                    + CurrencyFormatter.format(summary.netProfit()) + " de pérdida por promo). Costo: "
                    + CurrencyFormatter.format(summary.costTotal()));
            savingsProfitBanner.setStyle("-fx-font-size: 12.5px; -fx-font-weight: bold; -fx-text-fill: #F87171;");
        } else {
            savingsProfitBanner.setText(
                    "Ahorro cliente: " + CurrencyFormatter.format(summary.customerSavings())
                            + " (" + summary.customerSavingsPercent().toPlainString() + "% OFF)   •   "
                            + "Tu ganancia neta: " + CurrencyFormatter.format(summary.netProfit())
                            + " (Margen " + summary.profitMarginPercent().toPlainString() + "%)");
            savingsProfitBanner.setStyle("-fx-font-size: 12.5px; -fx-font-weight: bold; -fx-text-fill: #4ADE80;");
        }

        validateForm();
    }

    private void validateForm() {
        PromoPricingMode mode = modeCombo.getValue();
        boolean pricingOk;
        if (mode == PromoPricingMode.DISCOUNT_PERCENT) {
            BigDecimal pct = CurrencyFormatter.parseDecimal(discountPercentField.getText());
            pricingOk = pct != null && pct.compareTo(BigDecimal.ZERO) >= 0 && pct.compareTo(new BigDecimal("99")) <= 0;
        } else {
            BigDecimal fixed = CurrencyFormatter.parseDecimal(fixedPriceField.getText());
            pricingOk = fixed != null && fixed.compareTo(BigDecimal.ZERO) >= 0;
        }

        boolean canSave = !nameField.getText().isBlank()
                && categoryCombo.getValue() != null
                && !promoItems.isEmpty()
                && pricingOk;
        saveBtn.setDisable(!canSave);
        deleteBtn.setDisable(editingPromoId <= 0);
    }

    private void savePromo() {
        Category cat = categoryCombo.getValue();
        if (cat == null) {
            controller.setStatus("Seleccioná o creá una categoría.");
            return;
        }
        PromoPricingMode mode = modeCombo.getValue() != null ? modeCombo.getValue() : PromoPricingMode.FIXED;
        BigDecimal fixed = CurrencyFormatter.parseDecimal(fixedPriceField.getText());
        BigDecimal pct = CurrencyFormatter.parseDecimal(discountPercentField.getText());
        int step = indexToStep(roundingCombo.getSelectionModel().getSelectedIndex());

        Product promo = new Product();
        promo.setId(editingPromoId);
        promo.setPromo(true);
        promo.setName(nameField.getText().trim());
        promo.setBarcode(barcodeField.getText() != null ? barcodeField.getText().trim() : "");
        promo.setCategoryId(cat.getId());
        promo.setUnitType("Unidad");
        promo.setPromoPricingMode(mode);
        promo.setSalePrice(fixed != null ? fixed : BigDecimal.ZERO);
        promo.setPromoDiscountPercent(pct != null ? pct : BigDecimal.ZERO);
        promo.setPromoRoundingStep(step);
        promo.setPromoItems(new ArrayList<>(promoItems));

        try {
            controller.getServices().getProductService().savePromo(promo);
            controller.setStatus(editingPromoId == 0 ? "Promoción creada." : "Promoción actualizada.");
            controller.closeModal();
            onChanged.run();
        } catch (Exception ex) {
            controller.setStatus("No se pudo guardar la promoción: " + ex.getMessage());
        }
    }

    private void deletePromo() {
        if (editingPromoId <= 0) {
            return;
        }
        try {
            controller.getServices().getProductService().deleteProduct(editingPromoId);
            controller.setStatus("Promoción eliminada.");
            controller.closeModal();
            onChanged.run();
        } catch (Exception ex) {
            controller.setStatus("No se pudo eliminar: " + ex.getMessage());
        }
    }

    private int indexToStep(int idx) {
        return switch (idx) {
            case 1 -> 10;
            case 2 -> 50;
            case 3 -> 100;
            default -> 1;
        };
    }

    private int stepToIndex(int step) {
        return switch (step) {
            case 10 -> 1;
            case 50 -> 2;
            case 100 -> 3;
            default -> 0;
        };
    }
}
