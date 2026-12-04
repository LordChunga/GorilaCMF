package com.despensaisabel.pos.ui.view;

import com.despensaisabel.pos.model.Product;
import com.despensaisabel.pos.ui.AppStateController;
import com.despensaisabel.pos.ui.cell.CurrencyTableCell;
import com.despensaisabel.pos.ui.dialog.BulkPriceAdjustDialog;
import com.despensaisabel.pos.ui.dialog.ProductFormDialog;
import com.despensaisabel.pos.ui.util.AsyncRunner;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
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
    private final TableView<Product> table = new TableView<>(products);
    private final Button alertsBtn = new Button("\u26A0 Stock bajo (0)");
    private boolean showOnlyAlerts;

    public ProductsView(AppStateController controller) {
        this.controller = controller;
        setSpacing(18);

        // Header
        Label title = new Label("Productos");
        title.getStyleClass().add("page-title");
        Label sub = new Label("Alta, edición, alertas de stock mínimo y ajustes masivos.");
        sub.getStyleClass().add("muted-text");
        VBox titleBox = new VBox(4, title, sub);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button newBtn = new Button("+ Nuevo");
        newBtn.getStyleClass().add("primary-button");
        newBtn.setOnAction(e -> openProductModal(null));

        Button editBtn = new Button("Editar");
        editBtn.getStyleClass().add("rounded-button");
        editBtn.setOnAction(e -> {
            Product selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                controller.setStatus("Seleccioná un producto de la tabla para editar.");
                return;
            }
            openProductModal(selected);
        });

        Button bulkBtn = new Button("% Ajuste Masivo");
        bulkBtn.getStyleClass().add("rounded-button");
        bulkBtn.setOnAction(e -> openBulkAdjustModal());

        Button importBtn = new Button("Importar .xlsx");
        importBtn.getStyleClass().add("rounded-button");
        importBtn.setOnAction(e -> importExcel());

        Button exportBtn = new Button("Exportar CSV");
        exportBtn.getStyleClass().add("rounded-button");
        exportBtn.setOnAction(e -> exportCsv());

        HBox header = new HBox(8, titleBox, spacer, newBtn, editBtn, bulkBtn, importBtn, exportBtn);
        header.setAlignment(Pos.TOP_LEFT);

        // Main panel
        VBox panel = new VBox(14);
        panel.getStyleClass().add("panel");
        panel.setPadding(new Insets(16));
        VBox.setVgrow(panel, Priority.ALWAYS);

        Label searchLabel = new Label("Buscar por id, nombre, categoría o código");
        searchLabel.getStyleClass().add("muted-text");
        VBox searchCol = new VBox(6, searchLabel, searchField);
        HBox.setHgrow(searchCol, Priority.ALWAYS);

        alertsBtn.getStyleClass().add("warning-button");
        alertsBtn.setOnAction(e -> {
            showOnlyAlerts = !showOnlyAlerts;
            alertsBtn.getStyleClass().remove("warning-button-active");
            if (showOnlyAlerts) {
                alertsBtn.getStyleClass().add("warning-button-active");
            }
            refresh();
        });

        Button searchBtn = new Button("Buscar");
        searchBtn.getStyleClass().add("primary-button");
        searchBtn.setOnAction(e -> refresh());

        HBox searchRow = new HBox(10, searchCol, alertsBtn, searchBtn);
        searchRow.setAlignment(Pos.BOTTOM_LEFT);

        searchField.textProperty().addListener((o, a, b) -> refresh());
        searchField.setOnAction(e -> refresh());

        // Table
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("No hay productos para mostrar."));
        VBox.setVgrow(table, Priority.ALWAYS);

        TableColumn<Product, String> codeCol = new TableColumn<>("Código");
        codeCol.setPrefWidth(95);
        codeCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getInternalCode()));

        TableColumn<Product, String> barcodeCol = new TableColumn<>("Barras");
        barcodeCol.setPrefWidth(120);
        barcodeCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getBarcode()));

        TableColumn<Product, String> nameCol = new TableColumn<>("Nombre");
        nameCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getName()));

        TableColumn<Product, String> catCol = new TableColumn<>("Categoría");
        catCol.setPrefWidth(115);
        catCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCategoryName()));

        TableColumn<Product, String> unitCol = new TableColumn<>("Unidad");
        unitCol.setPrefWidth(80);
        unitCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getUnitType()));

        TableColumn<Product, String> stockCol = new TableColumn<>("Stock");
        stockCol.setPrefWidth(75);
        stockCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStockDisplay()));

        TableColumn<Product, String> minStockCol = new TableColumn<>("Mín.");
        minStockCol.setPrefWidth(65);
        minStockCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getMinStockDisplay()));

        TableColumn<Product, BigDecimal> costCol = new TableColumn<>("Costo");
        costCol.setPrefWidth(100);
        costCol.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getCostPrice()));
        costCol.setCellFactory(col -> new CurrencyTableCell<>());

        TableColumn<Product, BigDecimal> saleCol = new TableColumn<>("Precio Venta");
        saleCol.setPrefWidth(110);
        saleCol.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getSalePrice()));
        saleCol.setCellFactory(col -> new CurrencyTableCell<>(true));

        table.getColumns().addAll(List.of(
                codeCol, barcodeCol, nameCol, catCol, unitCol, stockCol, minStockCol, costCol, saleCol));

        panel.getChildren().addAll(searchRow, table);
        getChildren().addAll(header, panel);
    }

    public void refresh() {
        String query = searchField.getText();
        AsyncRunner.run(
                () -> controller.getServices().getProductService().searchProducts(query),
                rows -> {
                    long alertCount = rows.stream().filter(Product::hasAlert).count();
                    alertsBtn.setText("\u26A0 Stock bajo (" + alertCount + ")");
                    if (showOnlyAlerts) {
                        products.setAll(rows.stream().filter(Product::hasAlert).toList());
                    } else {
                        products.setAll(rows);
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
}
