package com.despensaisabel.pos.ui.dialog;

import com.despensaisabel.pos.model.PaymentMethod;
import com.despensaisabel.pos.model.Product;
import com.despensaisabel.pos.model.Proveedor;
import com.despensaisabel.pos.model.PurchaseCartItem;
import com.despensaisabel.pos.ui.AppStateController;
import com.despensaisabel.pos.ui.cell.CurrencyTableCell;
import com.despensaisabel.pos.ui.cell.RemovePurchaseItemCell;
import com.despensaisabel.pos.ui.util.AsyncRunner;
import com.despensaisabel.pos.ui.util.CurrencyFormatter;
import com.despensaisabel.pos.ui.util.FormLabelFactory;
import com.despensaisabel.pos.ui.util.GlyphFactory;
import com.despensaisabel.pos.ui.util.NumericFieldHelper;
import com.despensaisabel.pos.ui.util.UiButtonHelper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class NuevaCompraDialog extends VBox {

    private final AppStateController controller;
    private final Runnable onConfirmed;
    private final List<Product> allProducts = new ArrayList<>();
    private final ObservableList<Product> filteredProducts = FXCollections.observableArrayList();
    private final ObservableList<Proveedor> suppliers = FXCollections.observableArrayList();
    private final ObservableList<PurchaseCartItem> purchaseCart = FXCollections.observableArrayList();

    private final ComboBox<Proveedor> supplierCombo = new ComboBox<>(suppliers);
    private final ComboBox<String> paymentMethodCombo = new ComboBox<>();
    private final Label paymentImpactLabel = new Label("Efectivo: descontará automáticamente como egreso en Mi Caja.");

    private final VBox suggestedBox = new VBox(6);
    private final FlowPane suggestedChips = new FlowPane(6, 6);

    // Live searchable product selector (same UX as client search in POS)
    private Product selectedProduct;
    private final Label selectedProductLabel = new Label("Ningún producto seleccionado");
    private final Button clearProductBtn = new Button("\u00D7");
    private final TextField searchField = new TextField();
    private final ListView<Product> productResultsList = new ListView<>(filteredProducts);

    private final TextField costField = new TextField("0");
    private final TextField quantityField = new TextField("1");
    private final CheckBox modifySaleCheck = new CheckBox("¿Modificar precio de venta?");
    private final VBox newSalePriceBox = new VBox(6);
    private final TextField newSalePriceField = new TextField("0");
    private final Button addCartBtn = new Button("Agregar al carrito");
    private final Button confirmBtn = new Button("Confirmar compra");
    private final Label totalValueLabel = new Label(CurrencyFormatter.format(BigDecimal.ZERO));

    public NuevaCompraDialog(AppStateController controller, Runnable onConfirmed) {
        this.controller = controller;
        this.onConfirmed = onConfirmed;

        getStyleClass().add("modal-card");
        setPrefWidth(880);
        setMaxWidth(880);
        setMaxHeight(670);
        setSpacing(14);
        setPadding(new Insets(20));

        Label icon = GlyphFactory.create("\uE710", 20, "#5E42A6");
        Label title = new Label("Nueva Compra");
        title.getStyleClass().add("modal-title");
        Region headerSpacer = new Region();
        HBox.setHgrow(headerSpacer, Priority.ALWAYS);
        Button closeIcon = new Button();
        closeIcon.setGraphic(GlyphFactory.create("\uE711", 13, "#FFFFFF"));
        closeIcon.getStyleClass().add("small-icon-button");
        closeIcon.setTooltip(new Tooltip("Cerrar"));
        closeIcon.setOnAction(e -> controller.closeModal());
        HBox header = new HBox(10, icon, title, headerSpacer, closeIcon);
        header.setAlignment(Pos.CENTER_LEFT);

        // Left column: form
        VBox formBox = new VBox(8);
        formBox.setPrefWidth(360);

        supplierCombo.setMaxWidth(Double.MAX_VALUE);

        List<String> paymentMethods = Arrays.stream(PaymentMethod.values())
                .map(PaymentMethod::getValue)
                .toList();
        paymentMethodCombo.setItems(FXCollections.observableArrayList(paymentMethods));
        paymentMethodCombo.setValue(PaymentMethod.EFECTIVO.getValue());
        paymentMethodCombo.setMaxWidth(Double.MAX_VALUE);

        paymentImpactLabel.setWrapText(true);
        paymentImpactLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #FBBF24;");

        // Suggested products box (appears when supplier has history)
        Label sugTitle = new Label("Productos sugeridos de este proveedor:");
        sugTitle.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #B6B6C3;");
        suggestedBox.getStyleClass().add("pos-inner-card");
        suggestedBox.setPadding(new Insets(10));
        suggestedBox.getChildren().addAll(sugTitle, suggestedChips);
        suggestedBox.setVisible(false);
        suggestedBox.setManaged(false);

        // Product live search (same pattern as POS client search)
        selectedProductLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 12px; -fx-text-fill: #B6B6C3;");
        Region prodBadgeSpacer = new Region();
        HBox.setHgrow(prodBadgeSpacer, Priority.ALWAYS);
        clearProductBtn.getStyleClass().add("ghost-icon-button");
        clearProductBtn.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-padding: 0 4 0 4;");
        clearProductBtn.setVisible(false);
        clearProductBtn.setManaged(false);
        clearProductBtn.setOnAction(e -> setSelectedProduct(null));

        HBox selectedProductPill = new HBox(6, selectedProductLabel, prodBadgeSpacer, clearProductBtn);
        selectedProductPill.getStyleClass().add("pos-inner-card");
        selectedProductPill.setPadding(new Insets(8, 10, 8, 10));
        selectedProductPill.setAlignment(Pos.CENTER_LEFT);

        searchField.setPromptText("Buscar producto por nombre, ID o código...");
        searchField.setStyle("-fx-min-height: 36; -fx-pref-height: 36; -fx-padding: 5 10 5 10; -fx-font-size: 12.5px;");

        productResultsList.getStyleClass().add("client-results-list");
        productResultsList.setVisible(false);
        productResultsList.setManaged(false);
        productResultsList.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Product item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    String meta = "Stock: " + item.getStockDisplay()
                            + " • Costo: " + CurrencyFormatter.format(item.getCostPrice());
                    setText("#" + item.getId() + " — " + item.getName() + " (" + meta + ")");
                }
            }
        });

        VBox productPickerSection = new VBox(5, selectedProductPill, searchField, productResultsList);

        Label newPriceLbl = mutedLabel("Nuevo precio de venta");
        newSalePriceBox.getChildren().addAll(newPriceLbl, newSalePriceField);
        newSalePriceBox.setVisible(false);
        newSalePriceBox.setManaged(false);

        modifySaleCheck.selectedProperty().addListener((obs, o, selected) -> {
            newSalePriceBox.setVisible(selected);
            newSalePriceBox.setManaged(selected);
        });

        addCartBtn.getStyleClass().add("primary-button");
        addCartBtn.setMaxWidth(Double.MAX_VALUE);
        addCartBtn.setDisable(true);
        addCartBtn.setOnAction(e -> addToPurchaseCart());

        NumericFieldHelper.enableAutoSelect(costField, quantityField, newSalePriceField);

        formBox.getChildren().addAll(
                FormLabelFactory.requiredLegend(),
                mutedLabel("Proveedor"), supplierCombo,
                suggestedBox,
                mutedLabel("Método de pago de la compra"), paymentMethodCombo,
                paymentImpactLabel,
                FormLabelFactory.required("Producto"), productPickerSection,
                FormLabelFactory.required("Costo por unidad"), costField,
                FormLabelFactory.required("Cantidad (admite decimales ej. 2.5)"), quantityField,
                modifySaleCheck,
                newSalePriceBox,
                addCartBtn
        );

        ScrollPane leftScroll = new ScrollPane(formBox);
        leftScroll.setFitToWidth(true);
        leftScroll.setPrefWidth(385);
        leftScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

        // Right column: purchase cart
        VBox rightBox = new VBox(10);
        HBox.setHgrow(rightBox, Priority.ALWAYS);

        Label cartTitle = new Label("Carrito de compra");
        cartTitle.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        TableView<PurchaseCartItem> cartTable = new TableView<>(purchaseCart);
        cartTable.setPrefHeight(330);
        cartTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        cartTable.setPlaceholder(new Label("Aún no agregaste productos."));
        VBox.setVgrow(cartTable, Priority.ALWAYS);

        TableColumn<PurchaseCartItem, String> nameCol = new TableColumn<>("Producto");
        nameCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getName()));

        TableColumn<PurchaseCartItem, String> qtyCol = new TableColumn<>("Cant");
        qtyCol.setPrefWidth(65);
        qtyCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getQuantityDisplay()));

        TableColumn<PurchaseCartItem, BigDecimal> costCol = new TableColumn<>("Costo");
        costCol.setPrefWidth(85);
        costCol.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getCostPrice()));
        costCol.setCellFactory(col -> new CurrencyTableCell<>());

        TableColumn<PurchaseCartItem, BigDecimal> lineTotalCol = new TableColumn<>("Total");
        lineTotalCol.setPrefWidth(95);
        lineTotalCol.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getLineTotal()));
        lineTotalCol.setCellFactory(col -> new CurrencyTableCell<>());

        TableColumn<PurchaseCartItem, Void> removeCol = new TableColumn<>("");
        removeCol.setPrefWidth(46);
        removeCol.setCellFactory(col -> new RemovePurchaseItemCell(this::removeCartItem));

        cartTable.getColumns().addAll(List.of(nameCol, qtyCol, costCol, lineTotalCol, removeCol));

        Label totalLabel = new Label("Total:");
        totalLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        totalValueLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #5E42A6;");
        Region totalSpacer = new Region();
        HBox.setHgrow(totalSpacer, Priority.ALWAYS);
        HBox totalRow = new HBox(totalLabel, totalSpacer, totalValueLabel);

        rightBox.getChildren().addAll(cartTitle, cartTable, totalRow);

        HBox body = new HBox(20, leftScroll, rightBox);
        VBox.setVgrow(body, Priority.ALWAYS);

        Button cancelBtn = new Button("Cancelar");
        cancelBtn.getStyleClass().add("rounded-button");
        cancelBtn.setOnAction(e -> controller.closeModal());

        confirmBtn.getStyleClass().add("primary-button");
        confirmBtn.setDisable(true);
        confirmBtn.setOnAction(e -> confirmPurchase());

        UiButtonHelper.preventTruncation(cancelBtn, confirmBtn);

        HBox footer = new HBox(10, cancelBtn, confirmBtn);
        footer.setAlignment(Pos.CENTER_RIGHT);

        getChildren().addAll(header, body, footer);

        wireEvents();
        loadSuppliers();
        loadAllProducts();
    }

    private void loadSuppliers() {
        List<Proveedor> list = new ArrayList<>();
        list.add(new Proveedor(0, "Sin proveedor"));
        try {
            list.addAll(controller.getServices().getProveedorService().getAll());
        } catch (Exception ignored) {
        }
        suppliers.setAll(list);
        supplierCombo.setValue(list.get(0));
    }

    private void loadAllProducts() {
        try {
            allProducts.clear();
            allProducts.addAll(controller.getServices().getProductService().getNonPromoProducts(""));
        } catch (Exception ex) {
            controller.setStatus("Error al cargar productos: " + ex.getMessage());
        }
    }

    private void wireEvents() {
        supplierCombo.valueProperty().addListener((obs, o, prov) -> loadSuggestedProducts(prov));

        paymentMethodCombo.valueProperty().addListener((obs, o, method) -> {
            if ("Efectivo".equalsIgnoreCase(method)) {
                paymentImpactLabel.setText("Efectivo: descontará automáticamente como egreso en Mi Caja.");
                paymentImpactLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #FBBF24;");
            } else {
                paymentImpactLabel.setText(method + ": no descuenta efectivo de caja; impacta únicamente en Métricas.");
                paymentImpactLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #38BDF8;");
            }
        });

        searchField.textProperty().addListener((obs, o, text) -> filterProducts(text));
        searchField.setOnAction(e -> {
            if (!filteredProducts.isEmpty()) {
                chooseProductFromSearch(filteredProducts.get(0));
            }
        });

        productResultsList.setOnMouseClicked(e -> {
            Product chosen = productResultsList.getSelectionModel().getSelectedItem();
            if (chosen != null) {
                chooseProductFromSearch(chosen);
            }
        });

        costField.textProperty().addListener((o, a, b) -> validateAddButton());
        quantityField.textProperty().addListener((o, a, b) -> validateAddButton());
    }

    private void filterProducts(String query) {
        String q = query == null ? "" : query.trim().toLowerCase();
        if (q.isEmpty()) {
            filteredProducts.clear();
            productResultsList.setVisible(false);
            productResultsList.setManaged(false);
            return;
        }
        List<Product> matches = allProducts.stream()
                .filter(p -> p.getName().toLowerCase().contains(q)
                        || String.valueOf(p.getId()).contains(q)
                        || (p.getBarcode() != null && p.getBarcode().toLowerCase().contains(q))
                        || (p.getCategoryName() != null && p.getCategoryName().toLowerCase().contains(q))
                        || (p.getBrandName() != null && p.getBrandName().toLowerCase().contains(q)))
                .limit(10)
                .toList();
        filteredProducts.setAll(matches);
        boolean hasMatches = !matches.isEmpty();
        productResultsList.setVisible(hasMatches);
        productResultsList.setManaged(hasMatches);
        productResultsList.setPrefHeight(Math.min(160, matches.size() * 32 + 6));
    }

    private void chooseProductFromSearch(Product product) {
        if (product == null) {
            return;
        }
        setSelectedProduct(product);
        searchField.clear();
        filteredProducts.clear();
        productResultsList.setVisible(false);
        productResultsList.setManaged(false);
        costField.requestFocus();
    }

    private void setSelectedProduct(Product product) {
        this.selectedProduct = product;
        if (product != null) {
            selectedProductLabel.setText("#" + product.getId() + " • " + product.getName());
            selectedProductLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 12.5px; -fx-text-fill: #E8EAED;");
            clearProductBtn.setVisible(true);
            clearProductBtn.setManaged(true);
            costField.setText(product.getCostPrice().toPlainString());
            modifySaleCheck.setSelected(false);
            newSalePriceField.setText(product.getSalePrice().toPlainString());
            quantityField.setText("1");
        } else {
            selectedProductLabel.setText("Ningún producto seleccionado");
            selectedProductLabel.setStyle("-fx-font-weight: normal; -fx-font-size: 12px; -fx-text-fill: #7E7E8B;");
            clearProductBtn.setVisible(false);
            clearProductBtn.setManaged(false);
        }
        validateAddButton();
    }

    private void loadSuggestedProducts(Proveedor proveedor) {
        suggestedChips.getChildren().clear();
        if (proveedor == null || proveedor.getId() <= 0) {
            suggestedBox.setVisible(false);
            suggestedBox.setManaged(false);
            return;
        }
        int provId = proveedor.getId();
        AsyncRunner.run(
                () -> controller.getServices().getCompraService().getSuggestedProductsByProveedor(provId),
                suggested -> {
                    suggestedChips.getChildren().clear();
                    if (suggested.isEmpty()) {
                        suggestedBox.setVisible(false);
                        suggestedBox.setManaged(false);
                        return;
                    }
                    for (Product p : suggested) {
                        Button chip = new Button("+ " + p.getName());
                        chip.getStyleClass().add("suggestion-chip");
                        chip.setOnAction(e -> selectSuggestedProduct(p));
                        suggestedChips.getChildren().add(chip);
                    }
                    suggestedBox.setVisible(true);
                    suggestedBox.setManaged(true);
                },
                ex -> {
                    suggestedBox.setVisible(false);
                    suggestedBox.setManaged(false);
                }
        );
    }

    private void selectSuggestedProduct(Product suggested) {
        Product match = allProducts.stream()
                .filter(p -> p.getId() == suggested.getId())
                .findFirst()
                .orElse(suggested);
        chooseProductFromSearch(match);
        controller.setStatus("Sugerido seleccionado: " + match.getName() + " (costo actual: "
                + CurrencyFormatter.format(match.getCostPrice()) + ").");
    }

    private void validateAddButton() {
        BigDecimal qty = CurrencyFormatter.parseDecimal(quantityField.getText());
        BigDecimal cost = CurrencyFormatter.parseDecimal(costField.getText());
        boolean valid = selectedProduct != null
                && qty != null && qty.compareTo(BigDecimal.ZERO) > 0
                && cost != null && cost.compareTo(BigDecimal.ZERO) >= 0;
        addCartBtn.setDisable(!valid);
    }

    private void addToPurchaseCart() {
        Product selected = this.selectedProduct;
        BigDecimal qty = CurrencyFormatter.parseDecimal(quantityField.getText());
        BigDecimal cost = CurrencyFormatter.parseDecimal(costField.getText());
        if (selected == null || qty == null || qty.compareTo(BigDecimal.ZERO) <= 0 || cost == null || cost.compareTo(BigDecimal.ZERO) < 0) {
            return;
        }

        PurchaseCartItem item = new PurchaseCartItem();
        item.setProductId(selected.getId());
        item.setName(selected.getName());
        item.setQuantity(qty);
        item.setCostPrice(cost);
        item.setModifySalePrice(modifySaleCheck.isSelected());
        BigDecimal newSale = CurrencyFormatter.parseDecimal(newSalePriceField.getText());
        item.setNewSalePrice(modifySaleCheck.isSelected() && newSale != null ? newSale : selected.getSalePrice());

        purchaseCart.add(item);
        refreshTotals();

        setSelectedProduct(null);
        searchField.clear();
        searchField.requestFocus();
        controller.setStatus(item.getName() + " agregado a la nueva compra.");
    }

    private void removeCartItem(PurchaseCartItem item) {
        purchaseCart.remove(item);
        refreshTotals();
    }

    private void refreshTotals() {
        BigDecimal total = purchaseCart.stream()
                .map(PurchaseCartItem::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        totalValueLabel.setText(CurrencyFormatter.format(total));
        confirmBtn.setDisable(purchaseCart.isEmpty());
    }

    private void confirmPurchase() {
        String metodo = paymentMethodCombo.getValue();
        try {
            controller.getServices().getCompraService()
                    .confirmPurchase(new ArrayList<>(purchaseCart), supplierCombo.getValue(), metodo);
            controller.closeModal();
            controller.refreshCajaTotal();
            String msg = "Efectivo".equalsIgnoreCase(metodo)
                    ? "Compra confirmada, stock actualizado y egreso registrado en Mi Caja."
                    : "Compra confirmada (" + metodo + "), stock actualizado e impactado en Métricas.";
            controller.setStatus(msg);
            onConfirmed.run();
        } catch (Exception ex) {
            controller.setStatus("Error al confirmar compra: " + ex.getMessage());
        }
    }

    private Label mutedLabel(String text) {
        Label lbl = new Label(text);
        lbl.getStyleClass().add("muted-text");
        return lbl;
    }
}
