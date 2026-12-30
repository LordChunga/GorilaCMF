package com.despensaisabel.pos.ui.view;

import com.despensaisabel.pos.model.Brand;
import com.despensaisabel.pos.model.Category;
import com.despensaisabel.pos.model.Product;
import com.despensaisabel.pos.ui.AppStateController;
import com.despensaisabel.pos.ui.cell.CurrencyTableCell;
import com.despensaisabel.pos.ui.dialog.BulkPriceAdjustDialog;
import com.despensaisabel.pos.ui.dialog.CatalogTaxonomyDialog;
import com.despensaisabel.pos.ui.dialog.ProductFormDialog;
import com.despensaisabel.pos.ui.dialog.PromoFormDialog;
import com.despensaisabel.pos.ui.util.AsyncRunner;
import com.despensaisabel.pos.ui.util.UiButtonHelper;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class ProductsView extends VBox {

    private final AppStateController controller;
    private final ObservableList<Product> products = FXCollections.observableArrayList();
    private final TextField searchField = new TextField();
    private final ComboBox<String> typeFilterCombo = new ComboBox<>(
            FXCollections.observableArrayList("Todos", "Productos", "Promociones"));
    private final ComboBox<Category> categoryFilterCombo = new ComboBox<>();
    private final ComboBox<Brand> brandFilterCombo = new ComboBox<>();
    private final TableView<Product> table = new TableView<>(products);
    private final Button alertsBtn = new Button("\u26A0 Stock bajo (0)");
    private boolean showOnlyAlerts;
    private boolean updatingFilters;

    public ProductsView(AppStateController controller) {
        this.controller = controller;
        setSpacing(14);

        // Header
        Label title = new Label("Productos");
        title.getStyleClass().add("page-title");
        Label sub = new Label("Alta, edición, categorías, marcas, alertas de stock mínimo y ajustes masivos.");
        sub.getStyleClass().add("muted-text");
        sub.setWrapText(true);
        VBox titleBox = new VBox(4, title, sub);

        Button newBtn = new Button("+ Nuevo");
        newBtn.getStyleClass().add("primary-button");
        newBtn.setOnAction(e -> openProductModal(null));

        Button newPromoBtn = new Button("+ Nueva Promo");
        newPromoBtn.getStyleClass().add("warning-button");
        newPromoBtn.setOnAction(e -> openPromoModal(null));

        Button editBtn = new Button("Editar");
        editBtn.getStyleClass().add("rounded-button");
        editBtn.setOnAction(e -> {
            Product selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                controller.setStatus("Seleccioná un producto o promoción de la tabla para editar.");
                return;
            }
            if (selected.isPromo()) {
                openPromoModal(selected);
            } else {
                openProductModal(selected);
            }
        });

        Button taxonomyBtn = new Button("Categorías y Marcas");
        taxonomyBtn.getStyleClass().add("rounded-button");
        taxonomyBtn.setOnAction(e -> openTaxonomyModal());

        Button bulkBtn = new Button("% Ajuste Masivo");
        bulkBtn.getStyleClass().add("rounded-button");
        bulkBtn.setOnAction(e -> openBulkAdjustModal());

        Button importBtn = new Button("Importar .xlsx");
        importBtn.getStyleClass().add("rounded-button");
        importBtn.setOnAction(e -> importExcel());

        Button exportBtn = new Button("Exportar CSV");
        exportBtn.getStyleClass().add("rounded-button");
        exportBtn.setOnAction(e -> exportCsv());

        FlowPane headerActions = UiButtonHelper.createActionBar(8, 8, newBtn, newPromoBtn, editBtn, taxonomyBtn, bulkBtn, importBtn, exportBtn);
        VBox header = new VBox(10, titleBox, headerActions);

        // Main panel
        VBox panel = new VBox(12);
        panel.getStyleClass().add("panel");
        panel.setPadding(new Insets(16));
        VBox.setVgrow(panel, Priority.ALWAYS);

        Label searchLabel = new Label("Buscar por ID, nombre, categoría, marca o código de barras");
        searchLabel.getStyleClass().add("muted-text");
        VBox searchCol = new VBox(5, searchLabel, searchField);

        typeFilterCombo.setValue("Todos");
        typeFilterCombo.setPrefWidth(120);
        typeFilterCombo.valueProperty().addListener((o, a, b) -> {
            if (!updatingFilters) {
                refreshProductsOnly();
            }
        });
        VBox typeFilterCol = new VBox(5, mutedLabel("Tipo"), typeFilterCombo);

        categoryFilterCombo.setPrefWidth(140);
        categoryFilterCombo.valueProperty().addListener((o, a, b) -> {
            if (!updatingFilters) {
                refreshProductsOnly();
            }
        });
        VBox catFilterCol = new VBox(5, mutedLabel("Categoría"), categoryFilterCombo);

        brandFilterCombo.setPrefWidth(140);
        brandFilterCombo.valueProperty().addListener((o, a, b) -> {
            if (!updatingFilters) {
                refreshProductsOnly();
            }
        });
        VBox brandFilterCol = new VBox(5, mutedLabel("Marca"), brandFilterCombo);

        alertsBtn.getStyleClass().add("warning-button");
        alertsBtn.setOnAction(e -> {
            showOnlyAlerts = !showOnlyAlerts;
            alertsBtn.getStyleClass().remove("warning-button-active");
            if (showOnlyAlerts) {
                alertsBtn.getStyleClass().add("warning-button-active");
            }
            refreshProductsOnly();
        });

        Button searchBtn = new Button("Buscar");
        searchBtn.getStyleClass().add("primary-button");
        searchBtn.setOnAction(e -> refreshProductsOnly());

        FlowPane filtersBar = UiButtonHelper.createActionBar(8, 8, typeFilterCol, catFilterCol, brandFilterCol, alertsBtn, searchBtn);
        filtersBar.setAlignment(Pos.BOTTOM_LEFT);
        VBox searchRow = new VBox(8, searchCol, filtersBar);

        searchField.textProperty().addListener((o, a, b) -> refreshProductsOnly());
        searchField.setOnAction(e -> refreshProductsOnly());

        // Table
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("No hay productos para mostrar."));
        VBox.setVgrow(table, Priority.ALWAYS);

        TableColumn<Product, Number> idCol = new TableColumn<>("ID");
        idCol.setPrefWidth(60);
        idCol.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getId()));

        TableColumn<Product, String> barcodeCol = new TableColumn<>("Barras");
        barcodeCol.setPrefWidth(115);
        barcodeCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getBarcode()));

        TableColumn<Product, String> nameCol = new TableColumn<>("Nombre");
        nameCol.setCellValueFactory(d -> new SimpleStringProperty(formatProductNameCell(d.getValue())));

        TableColumn<Product, String> catCol = new TableColumn<>("Categoría");
        catCol.setPrefWidth(105);
        catCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCategoryName()));

        TableColumn<Product, String> brandCol = new TableColumn<>("Marca");
        brandCol.setPrefWidth(105);
        brandCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getBrandName()));

        TableColumn<Product, String> unitCol = new TableColumn<>("Unidad");
        unitCol.setPrefWidth(72);
        unitCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getUnitType()));

        TableColumn<Product, String> stockCol = new TableColumn<>("Stock");
        stockCol.setPrefWidth(68);
        stockCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStockDisplay()));

        TableColumn<Product, String> minStockCol = new TableColumn<>("Mín.");
        minStockCol.setPrefWidth(58);
        minStockCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getMinStockDisplay()));

        TableColumn<Product, BigDecimal> costCol = new TableColumn<>("Costo");
        costCol.setPrefWidth(92);
        costCol.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getCostPrice()));
        costCol.setCellFactory(col -> new CurrencyTableCell<>());

        TableColumn<Product, BigDecimal> saleCol = new TableColumn<>("Precio Venta");
        saleCol.setPrefWidth(102);
        saleCol.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getSalePrice()));
        saleCol.setCellFactory(col -> new CurrencyTableCell<>(true));

        table.getColumns().addAll(List.of(
                idCol, barcodeCol, nameCol, catCol, brandCol, unitCol, stockCol, minStockCol, costCol, saleCol));

        panel.getChildren().addAll(searchRow, table);
        getChildren().addAll(header, panel);
    }

    public void refresh() {
        reloadFilterOptions();
        refreshProductsOnly();
    }

    private void reloadFilterOptions() {
        try {
            Category prevCat = categoryFilterCombo.getValue();
            Brand prevBrand = brandFilterCombo.getValue();

            List<Category> cats = new ArrayList<>();
            cats.add(new Category(0, "Todas"));
            cats.addAll(controller.getServices().getCategoryService().getAllCategories());

            List<Brand> brs = new ArrayList<>();
            brs.add(new Brand(0, "Todas"));
            brs.addAll(controller.getServices().getBrandService().getAllBrands());

            updatingFilters = true;
            try {
                categoryFilterCombo.setItems(FXCollections.observableArrayList(cats));
                categoryFilterCombo.setValue(prevCat != null
                        ? cats.stream().filter(c -> c.getId() == prevCat.getId()).findFirst().orElse(cats.get(0))
                        : cats.get(0));

                brandFilterCombo.setItems(FXCollections.observableArrayList(brs));
                brandFilterCombo.setValue(prevBrand != null
                        ? brs.stream().filter(b -> b.getId() == prevBrand.getId()).findFirst().orElse(brs.get(0))
                        : brs.get(0));
            } finally {
                updatingFilters = false;
            }
        } catch (Exception ignored) {
        }
    }

    private void refreshProductsOnly() {
        String query = searchField.getText();
        String typeFilter = typeFilterCombo.getValue();
        Category selCat = categoryFilterCombo.getValue();
        Brand selBrand = brandFilterCombo.getValue();
        int catFilterId = selCat != null ? selCat.getId() : 0;
        int brandFilterId = selBrand != null ? selBrand.getId() : 0;

        AsyncRunner.run(
                () -> controller.getServices().getProductService().searchProducts(query),
                rows -> {
                    List<Product> filtered = rows.stream()
                            .filter(p -> !"Productos".equals(typeFilter) || !p.isPromo())
                            .filter(p -> !"Promociones".equals(typeFilter) || p.isPromo())
                            .filter(p -> catFilterId <= 0 || p.getCategoryId() == catFilterId)
                            .filter(p -> brandFilterId <= 0 || (p.getBrandId() != null && p.getBrandId() == brandFilterId))
                            .toList();
                    long alertCount = filtered.stream().filter(Product::hasAlert).count();
                    alertsBtn.setText("\u26A0 Stock bajo (" + alertCount + ")");
                    if (showOnlyAlerts) {
                        products.setAll(filtered.stream().filter(Product::hasAlert).toList());
                    } else {
                        products.setAll(filtered);
                    }
                },
                ex -> controller.setStatus("Error al cargar productos: " + ex.getMessage())
        );
    }

    private void openProductModal(Product product) {
        ProductFormDialog dialog = new ProductFormDialog(controller, product, () -> {
            refresh();
            controller.notifyDataChanged();
        });
        controller.showModal(dialog, true);
    }

    private void openPromoModal(Product promo) {
        PromoFormDialog dialog = new PromoFormDialog(controller, promo, () -> {
            refresh();
            controller.notifyDataChanged();
        });
        controller.showModal(dialog, true);
    }

    private String formatProductNameCell(Product p) {
        if (!p.isPromo()) {
            return p.getName();
        }
        String warn = p.isSellingBelowCost() ? "\u26A0 " : "";
        String summary = p.getPromoItemsSummary();
        return warn + "[PROMO] " + p.getName() + (summary.isBlank() ? "" : " (" + summary + ")");
    }

    private void openTaxonomyModal() {
        CatalogTaxonomyDialog dialog = new CatalogTaxonomyDialog(controller, () -> {
            refresh();
            controller.notifyDataChanged();
        });
        controller.showModal(dialog, true);
    }

    private void openBulkAdjustModal() {
        BulkPriceAdjustDialog dialog = new BulkPriceAdjustDialog(controller, () -> {
            refresh();
            controller.notifyDataChanged();
        });
        controller.showModal(dialog, true);
    }

    private void importExcel() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Importar productos");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Archivos Excel (*.xlsx)", "*.xlsx"));
        File file = chooser.showOpenDialog(getScene() != null ? getScene().getWindow() : null);
        if (file == null) {
            return;
        }
        controller.setStatus("Importando productos desde Excel...");
        AsyncRunner.run(
                () -> controller.getServices().getProductService().importFromExcel(file.toPath()),
                result -> {
                    refresh();
                    controller.notifyDataChanged();
                    controller.setStatus(String.format(
                            "Importados: %d. Omitidos: %d. Categorías nuevas: %d. Filas inválidas: %d.",
                            result.importedProducts(),
                            result.skippedProducts(),
                            result.createdCategories(),
                            result.invalidRows()));
                },
                ex -> controller.setStatus("No se pudo importar el archivo: " + ex.getMessage())
        );
    }

    private void exportCsv() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Exportar catálogo de productos");
        chooser.setInitialFileName("gorillacmf_productos.csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Archivo CSV (*.csv)", "*.csv"));
        File file = chooser.showSaveDialog(getScene() != null ? getScene().getWindow() : null);
        if (file == null) {
            return;
        }
        List<Product> snapshot = new ArrayList<>(products);
        AsyncRunner.runVoid(
                () -> controller.getServices().getCsvExportService().exportProducts(snapshot, file.toPath()),
                () -> controller.setStatus("Catálogo exportado a: " + file.getName()),
                ex -> controller.setStatus("Error al exportar: " + ex.getMessage())
        );
    }

    private Label mutedLabel(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("muted-text");
        return l;
    }
}
