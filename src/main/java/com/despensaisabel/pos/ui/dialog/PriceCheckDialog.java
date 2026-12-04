package com.despensaisabel.pos.ui.dialog;

import com.despensaisabel.pos.model.Product;
import com.despensaisabel.pos.ui.AppStateController;
import com.despensaisabel.pos.ui.util.CurrencyFormatter;
import com.despensaisabel.pos.ui.util.GlyphFactory;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public class PriceCheckDialog extends VBox {

    private final AppStateController controller;
    private final Consumer<Product> onAddToCart;
    private final TextField queryField = new TextField();
    private final Label nameLabel = new Label("Escaneá o buscá un producto...");
    private final Label metaLabel = new Label("");
    private final Label priceLabel = new Label("$ 0,00");
    private final Label stockLabel = new Label("");
    private final Button addBtn = new Button("Agregar al carrito");
    private Product currentProduct;

    public PriceCheckDialog(AppStateController controller, String initialQuery, Consumer<Product> onAddToCart) {
        this.controller = controller;
        this.onAddToCart = onAddToCart;

        getStyleClass().add("modal-card");
        setPrefWidth(460);
        setMaxWidth(460);
        setMaxHeight(USE_PREF_SIZE);
        setSpacing(14);
        setPadding(new Insets(24));

        Label title = new Label("Consultar Precio");
        title.getStyleClass().add("modal-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button closeBtn = new Button();
        closeBtn.setGraphic(GlyphFactory.create("\uE711", 13, "#FFFFFF"));
        closeBtn.getStyleClass().add("small-icon-button");
        closeBtn.setOnAction(e -> controller.closeModal());
        HBox header = new HBox(title, spacer, closeBtn);
        header.setAlignment(Pos.CENTER_LEFT);

        queryField.setPromptText("Código de barras, código interno o nombre...");
        queryField.setText(initialQuery != null ? initialQuery : "");
        queryField.setOnAction(e -> lookup());
        queryField.textProperty().addListener((o, a, b) -> lookup());

        VBox resultCard = new VBox(8);
        resultCard.getStyleClass().add("pos-inner-card");
        resultCard.setPadding(new Insets(18));
        resultCard.setAlignment(Pos.CENTER);

        nameLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        nameLabel.setWrapText(true);
        metaLabel.getStyleClass().add("muted-text");
        metaLabel.setStyle("-fx-font-size: 12px;");
        priceLabel.getStyleClass().add("total-text");
        priceLabel.setStyle("-fx-font-size: 36px; -fx-font-weight: bold;");
        stockLabel.setVisible(false);

        resultCard.getChildren().addAll(nameLabel, metaLabel, priceLabel, stockLabel);

        addBtn.getStyleClass().add("primary-button");
        addBtn.setDisable(true);
        addBtn.setOnAction(e -> {
            if (currentProduct != null) {
                Product chosen = currentProduct;
                controller.closeModal();
                this.onAddToCart.accept(chosen);
            }
        });

        Button okBtn = new Button("Cerrar");
        okBtn.getStyleClass().add("rounded-button");
        okBtn.setOnAction(e -> controller.closeModal());

        HBox footer = new HBox(10, addBtn, okBtn);
        footer.setAlignment(Pos.CENTER_RIGHT);

        getChildren().addAll(header, queryField, resultCard, footer);

        if (initialQuery != null && !initialQuery.isBlank()) {
            lookup();
        }
        Platform.runLater(queryField::requestFocus);
    }

    private void lookup() {
        String q = queryField.getText().trim();
        if (q.isEmpty()) {
            resetDisplay("Escaneá o buscá un producto...");
            return;
        }
        try {
            Optional<Product> exact = controller.getServices().getProductService().findByCode(q);
            Product found = exact.orElse(null);
            if (found == null) {
                List<Product> list = controller.getServices().getProductService().searchProducts(q);
                if (!list.isEmpty()) {
                    found = list.get(0);
                }
            }
            if (found == null) {
                resetDisplay("No se encontró ningún producto.");
                return;
            }
            currentProduct = found;
            nameLabel.setText(found.getName());
            metaLabel.setText(found.getCategoryName() + " • " + found.getUnitType()
                    + (!found.getBarcode().isBlank() ? " • Barras: " + found.getBarcode() : ""));
            priceLabel.setText(CurrencyFormatter.format(found.getSalePrice()));
            stockLabel.setText("Stock: " + found.getStockDisplay() + " (" + found.getUnitType() + ")");
            stockLabel.getStyleClass().setAll(found.getStock().signum() > 0 ? "badge-stock-ok" : "badge-stock-out");
            stockLabel.setVisible(true);
            addBtn.setDisable(false);
        } catch (Exception ex) {
            resetDisplay("Error: " + ex.getMessage());
        }
    }

    private void resetDisplay(String message) {
        currentProduct = null;
        nameLabel.setText(message);
        metaLabel.setText("");
        priceLabel.setText("$ 0,00");
        stockLabel.setVisible(false);
        addBtn.setDisable(true);
    }
}
