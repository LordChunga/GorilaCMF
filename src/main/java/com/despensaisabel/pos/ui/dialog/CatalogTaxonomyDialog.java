package com.despensaisabel.pos.ui.dialog;

import com.despensaisabel.pos.model.Brand;
import com.despensaisabel.pos.model.Category;
import com.despensaisabel.pos.ui.AppStateController;
import com.despensaisabel.pos.ui.util.GlyphFactory;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public class CatalogTaxonomyDialog extends VBox {

    private final AppStateController controller;
    private final Runnable onChanged;

    private final ObservableList<Category> categories = FXCollections.observableArrayList();
    private final ObservableList<Brand> brands = FXCollections.observableArrayList();
    private final Label feedbackLabel = new Label("");

    public CatalogTaxonomyDialog(AppStateController controller, Runnable onChanged) {
        this.controller = controller;
        this.onChanged = onChanged;

        getStyleClass().add("modal-card");
        setPrefWidth(680);
        setMaxWidth(680);
        setMaxHeight(540);
        setSpacing(12);
        setPadding(new Insets(22));

        Label title = new Label("Categorías y Marcas");
        title.getStyleClass().add("modal-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button closeIcon = new Button();
        closeIcon.setGraphic(GlyphFactory.create("\uE711", 13, "#FFFFFF"));
        closeIcon.getStyleClass().add("small-icon-button");
        closeIcon.setOnAction(e -> controller.closeModal());
        HBox header = new HBox(10, title, spacer, closeIcon);
        header.setAlignment(Pos.CENTER_LEFT);

        Label subtitle = new Label("Se guardan únicamente en la base de datos local de tu comercio. Usalas para organizar productos y aplicar aumentos masivos por marca o categoría.");
        subtitle.getStyleClass().add("muted-text");
        subtitle.setWrapText(true);
        subtitle.setStyle("-fx-font-size: 12px;");

        VBox catPane = buildCategoriesColumn();
        VBox brandPane = buildBrandsColumn();
        HBox.setHgrow(catPane, Priority.ALWAYS);
        HBox.setHgrow(brandPane, Priority.ALWAYS);

        HBox columns = new HBox(14, catPane, brandPane);
        VBox.setVgrow(columns, Priority.ALWAYS);

        feedbackLabel.setStyle("-fx-font-size: 12px;");
        feedbackLabel.setWrapText(true);

        Button closeBtn = new Button("Cerrar");
        closeBtn.getStyleClass().add("primary-button");
        closeBtn.setPrefWidth(110);
        closeBtn.setOnAction(e -> controller.closeModal());
        HBox footer = new HBox(10, feedbackLabel, createSpacer(), closeBtn);
        footer.setAlignment(Pos.CENTER_LEFT);

        getChildren().addAll(header, subtitle, columns, footer);
        reloadLists();
    }

    private VBox buildCategoriesColumn() {
        VBox box = new VBox(8);
        box.getStyleClass().add("pos-inner-card");
        box.setPadding(new Insets(12));

        Label colTitle = new Label("Categorías");
        colTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");

        TextField newCatField = new TextField();
        newCatField.setPromptText("Ej: Bebidas, Golosinas...");
        HBox.setHgrow(newCatField, Priority.ALWAYS);

        Button addBtn = new Button("+ Crear");
        addBtn.getStyleClass().add("primary-button");
        addBtn.setStyle("-fx-min-height: 34; -fx-padding: 6 12 6 12; -fx-font-size: 12px;");
        Runnable doCreate = () -> {
            try {
                Category created = controller.getServices().getCategoryService().createCategory(newCatField.getText());
                newCatField.clear();
                reloadLists();
                onChanged.run();
                setFeedback("Categoría '" + created.getName() + "' guardada.", false);
            } catch (Exception ex) {
                setFeedback(ex.getMessage(), true);
            }
        };
        addBtn.setOnAction(e -> doCreate.run());
        newCatField.setOnAction(e -> doCreate.run());

        HBox inputRow = new HBox(6, newCatField, addBtn);

        ListView<Category> listView = new ListView<>(categories);
        listView.setPlaceholder(new Label("Sin categorías cargadas."));
        VBox.setVgrow(listView, Priority.ALWAYS);

        Button deleteBtn = new Button("Eliminar categoría seleccionada");
        deleteBtn.getStyleClass().add("rounded-button");
        deleteBtn.setMaxWidth(Double.MAX_VALUE);
        deleteBtn.setStyle("-fx-min-height: 34; -fx-font-size: 12px;");
        deleteBtn.setOnAction(e -> {
            Category sel = listView.getSelectionModel().getSelectedItem();
            if (sel == null) {
                setFeedback("Seleccioná una categoría de la lista para eliminar.", true);
                return;
            }
            try {
                controller.getServices().getCategoryService().deleteCategory(sel.getId());
                reloadLists();
                onChanged.run();
                setFeedback("Categoría '" + sel.getName() + "' eliminada.", false);
            } catch (Exception ex) {
                setFeedback(ex.getMessage(), true);
            }
        });

        box.getChildren().addAll(colTitle, inputRow, listView, deleteBtn);
        return box;
    }

    private VBox buildBrandsColumn() {
        VBox box = new VBox(8);
        box.getStyleClass().add("pos-inner-card");
        box.setPadding(new Insets(12));

        Label colTitle = new Label("Marcas");
        colTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");

        TextField newBrandField = new TextField();
        newBrandField.setPromptText("Ej: Coca-Cola, Arcor, Bagley...");
        HBox.setHgrow(newBrandField, Priority.ALWAYS);

        Button addBtn = new Button("+ Crear");
        addBtn.getStyleClass().add("primary-button");
        addBtn.setStyle("-fx-min-height: 34; -fx-padding: 6 12 6 12; -fx-font-size: 12px;");
        Runnable doCreate = () -> {
            try {
                Brand created = controller.getServices().getBrandService().createBrand(newBrandField.getText());
                newBrandField.clear();
                reloadLists();
                onChanged.run();
                setFeedback("Marca '" + created.getName() + "' guardada.", false);
            } catch (Exception ex) {
                setFeedback(ex.getMessage(), true);
            }
        };
        addBtn.setOnAction(e -> doCreate.run());
        newBrandField.setOnAction(e -> doCreate.run());

        HBox inputRow = new HBox(6, newBrandField, addBtn);

        ListView<Brand> listView = new ListView<>(brands);
        listView.setPlaceholder(new Label("Sin marcas cargadas."));
        VBox.setVgrow(listView, Priority.ALWAYS);

        Button deleteBtn = new Button("Eliminar marca seleccionada");
        deleteBtn.getStyleClass().add("rounded-button");
        deleteBtn.setMaxWidth(Double.MAX_VALUE);
        deleteBtn.setStyle("-fx-min-height: 34; -fx-font-size: 12px;");
        deleteBtn.setOnAction(e -> {
            Brand sel = listView.getSelectionModel().getSelectedItem();
            if (sel == null) {
                setFeedback("Seleccioná una marca de la lista para eliminar.", true);
                return;
            }
            try {
                controller.getServices().getBrandService().deleteBrand(sel.getId());
                reloadLists();
                onChanged.run();
                setFeedback("Marca '" + sel.getName() + "' eliminada (productos asociados quedaron sin marca).", false);
            } catch (Exception ex) {
                setFeedback(ex.getMessage(), true);
            }
        });

        box.getChildren().addAll(colTitle, inputRow, listView, deleteBtn);
        return box;
    }

    private void reloadLists() {
        try {
            categories.setAll(controller.getServices().getCategoryService().getAllCategories());
            brands.setAll(controller.getServices().getBrandService().getAllBrands());
        } catch (Exception ex) {
            setFeedback("Error al cargar datos: " + ex.getMessage(), true);
        }
    }

    private void setFeedback(String msg, boolean isError) {
        feedbackLabel.setText(msg);
        feedbackLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: " + (isError ? "#F87171;" : "#4ADE80;"));
    }

    private Region createSpacer() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        return r;
    }
}
