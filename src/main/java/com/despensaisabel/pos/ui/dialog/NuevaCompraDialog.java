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
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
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
    private final ObservableList<Product> availableProducts = FXCollections.observableArrayList();
    private final ObservableList<Proveedor> suppliers = FXCollections.observableArrayList();
    private final ObservableList<PurchaseCartItem> purchaseCart = FXCollections.observableArrayList();

    private final ComboBox<Proveedor> supplierCombo = new ComboBox<>(suppliers);
    private final ComboBox<String> paymentMethodCombo = new ComboBox<>();
    private final Label paymentImpactLabel = new Label("Efectivo: descontará automáticamente como egreso en Mi Caja.");

    private final VBox suggestedBox = new VBox(6);
    private final FlowPane suggestedChips = new FlowPane(6, 6);

    private final TextField searchField = new TextField();
    private final ComboBox<Product> productCombo = new ComboBox<>(availableProducts);
    private final TextField costField = new TextField("0");
    private final TextField quantityField = new TextField("1");
    private final CheckBox modifySaleCheck = new CheckBox("¿Modificar precio de venta?");
    private final VBox newSalePriceBox = new VBox(6);
    private final TextField newSalePriceField = new TextField("0");
    private final Button addCartBtn = new Button("Agregar al carrito");
    private final Button confirmBtn = new Button("Confirmar compra");
    private final Label totalValueLabel = new Label(CurrencyFormatter.format(BigDecimal.ZERO));

    private boolean suppressSearch;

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
        HBox header = new HBox(10, icon, title);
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

        productCombo.setMaxWidth(Double.MAX_VALUE);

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
                mutedLabel("Buscar producto"), searchField,
                FormLabelFactory.required("Producto"), productCombo,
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
        loadProducts("");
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

        searchField.textProperty().addListener((obs, o, text) -> {
            if (!suppressSearch) {
                loadProducts(text);
            }
        });

        productCombo.valueProperty().addListener((obs, o, selected) -> {
            if (selected != null) {
                costField.setText(selected.getCostPrice().toPlainString());
                modifySaleCheck.setSelected(false);
                newSalePriceField.setText(selected.getSalePrice().toPlainString());
                quantityField.setText("1");
            }
            validateAddButton();
        });

        costField.textProperty().addListener((o, a, b) -> validateAddButton());
        quantityField.textProperty().addListener((o, a, b) -> validateAddButton());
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
        Product match = availableProducts.stream()
                .filter(p -> p.getId() == suggested.getId())
                .findFirst()
                .orElse(null);
        if (match == null) {
            availableProducts.add(0, suggested);
            match = suggested;
        }
        productCombo.setValue(match);
        controller.setStatus("Sugerido seleccionado: " + suggested.getName() + " (costo actual: "
                + CurrencyFormatter.format(suggested.getCostPrice()) + ").");
    }

    private void loadProducts(String query) {
        try {
            Product current = productCombo.getValue();
            List<Product> rows = controller.getServices().getProductService().searchProducts(query);
            availableProducts.setAll(rows);
            if (current != null) {
                availableProducts.stream()
                        .filter(p -> p.getId() == current.getId())
                        .findFirst()
                        .ifPresent(productCombo::setValue);
            }
        } catch (Exception ex) {
            controller.setStatus("Error al buscar productos: " + ex.getMessage());
        }
    }

    private void validateAddButton() {
        Product selected = productCombo.getValue();
        BigDecimal qty = CurrencyFormatter.parseDecimal(quantityField.getText());
        BigDecimal cost = CurrencyFormatter.parseDecimal(costField.getText());
        boolean valid = selected != null
                && qty != null && qty.compareTo(BigDecimal.ZERO) > 0
                && cost != null && cost.compareTo(BigDecimal.ZERO) >= 0;
        addCartBtn.setDisable(!valid);
    }

    private void addToPurchaseCart() {
        Product selected = productCombo.getValue();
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

        suppressSearch = true;
        try {
            productCombo.setValue(null);
            searchField.clear();
        } finally {
            suppressSearch = false;
        }
        loadProducts("");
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
