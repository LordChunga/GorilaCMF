package com.despensaisabel.pos.ui.dialog;

import com.despensaisabel.pos.model.Brand;
import com.despensaisabel.pos.model.Category;
import com.despensaisabel.pos.model.Product;
import com.despensaisabel.pos.model.UnitType;
import com.despensaisabel.pos.ui.AppStateController;
import com.despensaisabel.pos.ui.util.CurrencyFormatter;
import com.despensaisabel.pos.ui.util.FormLabelFactory;
import com.despensaisabel.pos.ui.util.GlyphFactory;
import com.despensaisabel.pos.ui.util.NumericFieldHelper;
import com.despensaisabel.pos.ui.util.UiButtonHelper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.List;

public class ProductFormDialog extends VBox {

    private final AppStateController controller;
    private final Runnable onChanged;
    private final ObservableList<Category> categories = FXCollections.observableArrayList();
    private final ObservableList<Brand> brands = FXCollections.observableArrayList();

    private int editingProductId;
    private final TextField barcodeField = new TextField();
    private final TextField internalCodeField = new TextField();
    private final TextField nameField = new TextField();
    private final ComboBox<String> unitTypeCombo = new ComboBox<>();
    private final TextField costField = new TextField("0");
    private final Label priceLabel = new Label("Precio de venta");
    private final TextField salePriceField = new TextField("0");
    private final Label stockLabel = new Label("Stock actual (unidades)");
    private final TextField stockField = new TextField("0");
    private final TextField minStockField = new TextField("0");
    private final ComboBox<Category> categoryCombo = new ComboBox<>(categories);
    private final TextField newCategoryField = new TextField();
    private final ComboBox<Brand> brandCombo = new ComboBox<>(brands);
    private final TextField newBrandField = new TextField();
    private final Button saveBtn = new Button("Guardar");
    private final Button deleteBtn = new Button("Eliminar");

    public ProductFormDialog(AppStateController controller, Product productToEdit, Runnable onChanged) {
        this.controller = controller;
        this.onChanged = onChanged;

        getStyleClass().add("modal-card");
        setPrefWidth(460);
        setMaxWidth(460);
        setMaxHeight(580);
        setPadding(new Insets(20));

        VBox content = new VBox(8);

        Label title = new Label("Carga de producto");
        title.getStyleClass().add("modal-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button closeBtn = new Button();
        closeBtn.setGraphic(GlyphFactory.create("\uE711", 13, "#FFFFFF"));
        closeBtn.getStyleClass().add("small-icon-button");
        closeBtn.setTooltip(new Tooltip("Cerrar"));
        closeBtn.setOnAction(e -> controller.closeModal());
        HBox header = new HBox(title, spacer, closeBtn);
        header.setAlignment(Pos.CENTER_LEFT);
        VBox.setMargin(header, new Insets(0, 0, 8, 0));

        unitTypeCombo.setItems(FXCollections.observableArrayList("Unidad", "Kilo", "Gramo", "Litro"));
        unitTypeCombo.setValue("Unidad");
        unitTypeCombo.setMaxWidth(Double.MAX_VALUE);
        unitTypeCombo.valueProperty().addListener((obs, o, newVal) -> updateUnitLabels(newVal));

        categoryCombo.setMaxWidth(Double.MAX_VALUE);
        categoryCombo.setPromptText("Creá o elegí una categoría...");

        newCategoryField.setPromptText("Ej: Bebidas, Golosinas...");
        Button addCatBtn = new Button("+ Categoría");
        addCatBtn.getStyleClass().add("rounded-button");
        UiButtonHelper.noTruncate(addCatBtn);
        addCatBtn.setDisable(true);
        newCategoryField.textProperty().addListener((obs, o, n) ->
                addCatBtn.setDisable(n == null || n.isBlank()));
        addCatBtn.setOnAction(e -> createCategory());
        HBox.setHgrow(newCategoryField, Priority.ALWAYS);
        HBox newCatRow = new HBox(8, newCategoryField, addCatBtn);
        newCatRow.setAlignment(Pos.CENTER_LEFT);

        brandCombo.setMaxWidth(Double.MAX_VALUE);
        brandCombo.setPromptText("Sin marca");

        newBrandField.setPromptText("Ej: Coca-Cola, Arcor, Bagley...");
        Button addBrandBtn = new Button("+ Marca");
        addBrandBtn.getStyleClass().add("rounded-button");
        UiButtonHelper.noTruncate(addBrandBtn);
        addBrandBtn.setDisable(true);
        newBrandField.textProperty().addListener((obs, o, n) ->
                addBrandBtn.setDisable(n == null || n.isBlank()));
        addBrandBtn.setOnAction(e -> createBrand());
        HBox.setHgrow(newBrandField, Priority.ALWAYS);
        HBox newBrandRow = new HBox(8, newBrandField, addBrandBtn);
        newBrandRow.setAlignment(Pos.CENTER_LEFT);

        Button newBtn = new Button("Nuevo");
        newBtn.getStyleClass().add("rounded-button");
        newBtn.setMaxWidth(Double.MAX_VALUE);
        newBtn.setOnAction(e -> {
            clearForm();
            controller.setStatus("Formulario listo para un nuevo producto.");
        });

        saveBtn.getStyleClass().add("primary-button");
        saveBtn.setMaxWidth(Double.MAX_VALUE);
        saveBtn.setOnAction(e -> saveProduct());

        deleteBtn.getStyleClass().add("rounded-button");
        deleteBtn.setMaxWidth(Double.MAX_VALUE);
        deleteBtn.setOnAction(e -> deleteProduct());

        UiButtonHelper.preventTruncation(newBtn, saveBtn, deleteBtn);

        HBox footerButtons = new HBox(9, newBtn, saveBtn, deleteBtn);
        HBox.setHgrow(newBtn, Priority.ALWAYS);
        HBox.setHgrow(saveBtn, Priority.ALWAYS);
        HBox.setHgrow(deleteBtn, Priority.ALWAYS);
        VBox.setMargin(footerButtons, new Insets(14, 0, 0, 0));

        priceLabel.getStyleClass().add("muted-text");
        stockLabel.getStyleClass().add("muted-text");

        Label priceStar = new Label("*");
        priceStar.setStyle("-fx-text-fill: #F87171; -fx-font-weight: bold; -fx-font-size: 13px;");
        HBox priceLabelRow = new HBox(3, priceLabel, priceStar);
        priceLabelRow.setAlignment(Pos.CENTER_LEFT);

        Label stockStar = new Label("*");
        stockStar.setStyle("-fx-text-fill: #F87171; -fx-font-weight: bold; -fx-font-size: 13px;");
        HBox stockLabelRow = new HBox(3, stockLabel, stockStar);
        stockLabelRow.setAlignment(Pos.CENTER_LEFT);

        NumericFieldHelper.enableAutoSelect(costField, salePriceField, stockField, minStockField);

        HBox stockRow = new HBox(8,
                new VBox(4, stockLabelRow, stockField),
                new VBox(4, mutedLabel("Stock mínimo (alerta)"), minStockField));
        HBox.setHgrow(stockRow.getChildren().get(0), Priority.ALWAYS);
        HBox.setHgrow(stockRow.getChildren().get(1), Priority.ALWAYS);

        content.getChildren().addAll(
                header,
                FormLabelFactory.requiredLegend(),
                FormLabelFactory.required("Código de barras"), barcodeField,
                FormLabelFactory.required("Código interno (automático, editable)"), internalCodeField,
                FormLabelFactory.required("Nombre"), nameField,
                mutedLabel("Tipo de unidad"), unitTypeCombo,
                mutedLabel("Costo ($)"), costField,
                priceLabelRow, salePriceField,
                stockRow,
                FormLabelFactory.required("Categoría"), categoryCombo,
                mutedLabel("Nueva categoría"), newCatRow,
                mutedLabel("Marca (opcional)"), brandCombo,
                mutedLabel("Nueva marca"), newBrandRow,
                footerButtons
        );

        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(scrollPane, Priority.ALWAYS);
        getChildren().add(scrollPane);

        wireValidation();
        loadCategories();
        loadBrands();
        if (productToEdit != null) {
            populateForm(productToEdit);
        } else {
            clearForm();
        }
    }

    private void loadCategories() {
        try {
            List<Category> all = controller.getServices().getCategoryService().getAllCategories();
            categories.setAll(all);
            if (!categories.isEmpty() && categoryCombo.getValue() == null) {
                categoryCombo.setValue(categories.get(0));
            }
        } catch (Exception ex) {
            controller.setStatus("Error al cargar categorías: " + ex.getMessage());
        }
    }

    private void loadBrands() {
        try {
            List<Brand> all = controller.getServices().getBrandService().getAllBrands();
            brands.clear();
            brands.add(new Brand(0, "Sin marca"));
            brands.addAll(all);
            if (brandCombo.getValue() == null) {
                brandCombo.setValue(brands.get(0));
            }
        } catch (Exception ex) {
            controller.setStatus("Error al cargar marcas: " + ex.getMessage());
        }
    }

    private void populateForm(Product p) {
        editingProductId = p.getId();
        barcodeField.setText(p.getBarcode());
        internalCodeField.setText(p.getInternalCode());
        nameField.setText(p.getName());
        unitTypeCombo.setValue(p.getUnitType());
        costField.setText(p.getCostPrice().toPlainString());
        salePriceField.setText(p.getSalePrice().toPlainString());
        stockField.setText(p.getStockDisplay());
        minStockField.setText(p.getMinStockDisplay());
        categories.stream()
                .filter(c -> c.getId() == p.getCategoryId())
                .findFirst()
                .ifPresent(categoryCombo::setValue);
        if (p.getBrandId() != null) {
            brands.stream()
                    .filter(b -> b.getId() == p.getBrandId())
                    .findFirst()
                    .ifPresentOrElse(brandCombo::setValue, () -> brandCombo.setValue(brands.get(0)));
        } else if (!brands.isEmpty()) {
            brandCombo.setValue(brands.get(0));
        }
        updateUnitLabels(p.getUnitType());
        validateForm();
    }

    private void clearForm() {
        editingProductId = 0;
        barcodeField.clear();
        try {
            internalCodeField.setText(controller.getServices().getProductService().getNextInternalCode());
        } catch (Exception ex) {
            internalCodeField.setText("0001");
        }
        nameField.clear();
        unitTypeCombo.setValue("Unidad");
        costField.setText("0");
        salePriceField.setText("0");
        stockField.setText("0");
        minStockField.setText("0");
        if (!categories.isEmpty()) {
            categoryCombo.setValue(categories.get(0));
        } else {
            categoryCombo.setValue(null);
        }
        if (!brands.isEmpty()) {
            brandCombo.setValue(brands.get(0));
        }
        updateUnitLabels("Unidad");
        validateForm();
    }

    private void updateUnitLabels(String unit) {
        UnitType type = UnitType.fromLabel(unit);
        priceLabel.setText(type.getPriceLabel());
        stockLabel.setText(type.getStockLabel());
    }

    private void wireValidation() {
        barcodeField.textProperty().addListener((o, a, b) -> validateForm());
        internalCodeField.textProperty().addListener((o, a, b) -> validateForm());
        nameField.textProperty().addListener((o, a, b) -> validateForm());
        salePriceField.textProperty().addListener((o, a, b) -> validateForm());
        stockField.textProperty().addListener((o, a, b) -> validateForm());
        categoryCombo.valueProperty().addListener((o, a, b) -> validateForm());
    }

    private void validateForm() {
        BigDecimal sale = CurrencyFormatter.parseDecimal(salePriceField.getText());
        BigDecimal stock = CurrencyFormatter.parseDecimal(stockField.getText());
        boolean canSave = !barcodeField.getText().isBlank()
                && !internalCodeField.getText().isBlank()
                && !nameField.getText().isBlank()
                && sale != null && sale.compareTo(BigDecimal.ZERO) >= 0
                && stock != null
                && categoryCombo.getValue() != null;
        saveBtn.setDisable(!canSave);
        deleteBtn.setDisable(editingProductId <= 0);
    }

    private void createCategory() {
        try {
            Category created = controller.getServices().getCategoryService().createCategory(newCategoryField.getText());
            loadCategories();
            categories.stream()
                    .filter(c -> c.getId() == created.getId())
                    .findFirst()
                    .ifPresent(categoryCombo::setValue);
            newCategoryField.clear();
            controller.setStatus("Categoría '" + created.getName() + "' creada y asignada.");
        } catch (Exception ex) {
            controller.setStatus("No se pudo crear la categoría: " + ex.getMessage());
        }
    }

    private void createBrand() {
        try {
            Brand created = controller.getServices().getBrandService().createBrand(newBrandField.getText());
            loadBrands();
            brands.stream()
                    .filter(b -> b.getId() == created.getId())
                    .findFirst()
                    .ifPresent(brandCombo::setValue);
            newBrandField.clear();
            controller.setStatus("Marca '" + created.getName() + "' creada y asignada.");
        } catch (Exception ex) {
            controller.setStatus("No se pudo crear la marca: " + ex.getMessage());
        }
    }

    private void saveProduct() {
        Category cat = categoryCombo.getValue();
        if (cat == null) {
            controller.setStatus("Seleccioná o creá una categoría.");
            return;
        }
        Brand brand = brandCombo.getValue();
        BigDecimal sale = CurrencyFormatter.parseDecimal(salePriceField.getText());
        BigDecimal cost = CurrencyFormatter.parseDecimal(costField.getText());
        BigDecimal stock = CurrencyFormatter.parseDecimal(stockField.getText());
        BigDecimal minStock = CurrencyFormatter.parseDecimal(minStockField.getText());

        Product p = new Product();
        p.setId(editingProductId);
        p.setBarcode(barcodeField.getText().trim());
        p.setInternalCode(internalCodeField.getText().trim());
        p.setName(nameField.getText().trim());
        p.setSalePrice(sale != null ? sale : BigDecimal.ZERO);
        p.setCostPrice(cost != null ? cost : BigDecimal.ZERO);
        p.setStock(stock != null ? stock : BigDecimal.ZERO);
        p.setMinStock(minStock != null && minStock.compareTo(BigDecimal.ZERO) >= 0 ? minStock : BigDecimal.ZERO);
        p.setCategoryId(cat.getId());
        p.setBrandId(brand != null && brand.getId() > 0 ? brand.getId() : null);
        p.setUnitType(unitTypeCombo.getValue());

        try {
            controller.getServices().getProductService().saveProduct(p);
            controller.setStatus(editingProductId == 0 ? "Producto creado." : "Producto actualizado.");
            controller.closeModal();
            onChanged.run();
        } catch (Exception ex) {
            controller.setStatus("No se pudo guardar: " + ex.getMessage());
        }
    }

    private void deleteProduct() {
        if (editingProductId <= 0) {
            return;
        }
        try {
            controller.getServices().getProductService().deleteProduct(editingProductId);
            controller.setStatus("Producto eliminado.");
            controller.closeModal();
            onChanged.run();
        } catch (Exception ex) {
            controller.setStatus("No se pudo eliminar: " + ex.getMessage());
        }
    }

    private Label mutedLabel(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("muted-text");
        return label;
    }
}
