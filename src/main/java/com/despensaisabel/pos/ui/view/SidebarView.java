package com.despensaisabel.pos.ui.view;

import com.despensaisabel.pos.ui.util.CurrencyFormatter;
import com.despensaisabel.pos.ui.util.GlyphFactory;
import com.despensaisabel.pos.ui.util.UiButtonHelper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

public class SidebarView extends VBox {

    private final List<Button> navButtons = new ArrayList<>();
    private final Label cajaTotalLabel = new Label(CurrencyFormatter.format(BigDecimal.ZERO));
    private final Label statusLabel = new Label("Listo.");
    private final Button updateBannerBtn = new Button();
    private final Button arcaPendingBannerBtn = new Button();

    public SidebarView(
            IntConsumer onSelectTab,
            Runnable onEditCaja,
            Runnable onOpenCajaManagement,
            Runnable onOpenUpdateUrl,
            Runnable onOpenArcaConfig) {
        getStyleClass().add("sidebar");
        setPrefWidth(232);
        setMinWidth(232);
        setMaxWidth(232);

        // Brand Header with GorillaCMF Logo
        StackPane brandAvatar = buildLogoNode();

        Label brandName = new Label("GorillaCMF");
        brandName.setStyle("-fx-font-size: 17px; -fx-font-weight: bold;");
        Label brandRole = new Label("Punto de Venta");
        brandRole.getStyleClass().add("muted-text");
        brandRole.setStyle("-fx-font-size: 12px;");
        VBox brandTexts = new VBox(2, brandName, brandRole);
        brandTexts.setAlignment(Pos.CENTER_LEFT);

        HBox brandRow = new HBox(12, brandAvatar, brandTexts);
        brandRow.setAlignment(Pos.CENTER_LEFT);
        VBox.setMargin(brandRow, new Insets(0, 0, 28, 0));

        // Navigation section
        Label sectionLabel = new Label("OPERACION");
        sectionLabel.getStyleClass().add("nav-section-title");
        VBox.setMargin(sectionLabel, new Insets(0, 0, 8, 0));

        VBox navList = new VBox(4);
        String[][] items = {
                {"\uE7F4", "Punto de Venta"},
                {"\uE719", "Productos"},
                {"\uE7BF", "Compras"},
                {"\uE9D9", "Métricas"},
                {"\uE77B", "Clientes"},
                {"\uE713", "Ajustes"}
        };
        for (int i = 0; i < items.length; i++) {
            final int tabIndex = i;
            Button btn = createNavButton(items[i][0], items[i][1]);
            btn.setOnAction(e -> {
                setActiveTab(tabIndex);
                onSelectTab.accept(tabIndex);
            });
            navButtons.add(btn);
            navList.getChildren().add(btn);
        }
        setActiveTab(0);

        // Optional Update available badge (hidden until GitHub finds a newer release)
        updateBannerBtn.getStyleClass().add("warning-button");
        updateBannerBtn.setStyle("-fx-font-size: 11px; -fx-padding: 6 10 6 10; -fx-min-height: 30;");
        updateBannerBtn.setMaxWidth(Double.MAX_VALUE);
        UiButtonHelper.enableWrapping(updateBannerBtn);
        updateBannerBtn.setVisible(false);
        updateBannerBtn.setManaged(false);
        updateBannerBtn.setOnAction(e -> onOpenUpdateUrl.run());
        VBox.setMargin(updateBannerBtn, new Insets(10, 0, 0, 0));

        // Optional ARCA offline pending badge
        arcaPendingBannerBtn.getStyleClass().add("warning-button");
        arcaPendingBannerBtn.setStyle("-fx-font-size: 11px; -fx-padding: 6 10 6 10; -fx-min-height: 30;");
        arcaPendingBannerBtn.setMaxWidth(Double.MAX_VALUE);
        UiButtonHelper.enableWrapping(arcaPendingBannerBtn);
        arcaPendingBannerBtn.setVisible(false);
        arcaPendingBannerBtn.setManaged(false);
        arcaPendingBannerBtn.setOnAction(e -> onOpenArcaConfig.run());
        VBox.setMargin(arcaPendingBannerBtn, new Insets(8, 0, 0, 0));

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        // Mi Caja card
        VBox cajaCard = new VBox(8);
        cajaCard.getStyleClass().add("panel");
        cajaCard.setPadding(new Insets(16));
        VBox.setMargin(cajaCard, new Insets(16, 0, 14, 0));

        Label cajaIcon = GlyphFactory.create("\uE72E", 18, "#5E42A6");
        Label cajaTitle = new Label("Mi Caja");
        cajaTitle.setStyle("-fx-font-weight: bold;");
        Label cajaState = new Label("Abierta");
        cajaState.getStyleClass().add("total-text");
        cajaState.setStyle("-fx-font-size: 12px;");
        VBox cajaTitleBox = new VBox(1, cajaTitle, cajaState);

        Region cajaSpacer = new Region();
        HBox.setHgrow(cajaSpacer, Priority.ALWAYS);

        Button editCajaBtn = new Button();
        editCajaBtn.setGraphic(GlyphFactory.create("\uE70F", 14, "#B6B6C3"));
        editCajaBtn.getStyleClass().add("ghost-icon-button");
        editCajaBtn.setTooltip(new Tooltip("Editar Caja Inicial"));
        editCajaBtn.setOnAction(e -> onEditCaja.run());

        HBox cajaHeader = new HBox(10, cajaIcon, cajaTitleBox, cajaSpacer, editCajaBtn);
        cajaHeader.setAlignment(Pos.CENTER_LEFT);

        cajaTotalLabel.setStyle("-fx-font-size: 24px; -fx-font-weight: bold;");

        Button arqueoBtn = new Button("Movimientos / Arqueo Z");
        arqueoBtn.getStyleClass().add("pos-secondary-button");
        arqueoBtn.setStyle("-fx-font-size: 11px; -fx-padding: 6 10 6 10;");
        arqueoBtn.setMaxWidth(Double.MAX_VALUE);
        UiButtonHelper.enableWrapping(arqueoBtn);
        arqueoBtn.setOnAction(e -> onOpenCajaManagement.run());

        cajaCard.getChildren().addAll(cajaHeader, cajaTotalLabel, arqueoBtn);

        // User & Status Footer
        StackPane userAvatar = new StackPane();
        userAvatar.getStyleClass().add("user-avatar");
        Label userLetter = new Label("G");
        userLetter.setStyle("-fx-font-weight: bold;");
        userAvatar.getChildren().add(userLetter);

        Label userName = new Label("GorillaCMF");
        userName.setStyle("-fx-font-weight: bold;");

        statusLabel.getStyleClass().add("muted-text");
        statusLabel.setStyle("-fx-font-size: 12px;");
        statusLabel.setWrapText(true);
        statusLabel.setMaxWidth(156);
        statusLabel.setTooltip(new Tooltip("Listo."));

        VBox userInfo = new VBox(2, userName, statusLabel);
        userInfo.setAlignment(Pos.CENTER_LEFT);

        HBox footerRow = new HBox(10, userAvatar, userInfo);
        footerRow.setAlignment(Pos.CENTER_LEFT);

        getChildren().addAll(brandRow, sectionLabel, navList, arcaPendingBannerBtn, updateBannerBtn, spacer, cajaCard, footerRow);
    }

    public void setActiveTab(int index) {
        for (int i = 0; i < navButtons.size(); i++) {
            Button btn = navButtons.get(i);
            btn.getStyleClass().remove("nav-button-active");
            if (i == index) {
                btn.getStyleClass().add("nav-button-active");
            }
        }
    }

    public void setCajaTotal(BigDecimal total) {
        cajaTotalLabel.setText(CurrencyFormatter.format(total));
    }

    public void setStatusMessage(String message) {
        String safe = message != null ? message : "";
        statusLabel.setText(safe);
        statusLabel.setTooltip(new Tooltip(safe));
    }

    public void showUpdateAvailable(String latestVersion) {
        updateBannerBtn.setText("\u2B06 Actualizar a v" + latestVersion);
        updateBannerBtn.setVisible(true);
        updateBannerBtn.setManaged(true);
    }

    public void setArcaPendingCount(int count) {
        if (count > 0) {
            arcaPendingBannerBtn.setText("ARCA: " + count + " pendiente(s) de CAE");
            arcaPendingBannerBtn.setVisible(true);
            arcaPendingBannerBtn.setManaged(true);
        } else {
            arcaPendingBannerBtn.setVisible(false);
            arcaPendingBannerBtn.setManaged(false);
        }
    }

    private StackPane buildLogoNode() {
        StackPane holder = new StackPane();
        holder.setMinSize(46, 46);
        holder.setPrefSize(46, 46);
        holder.setMaxSize(46, 46);
        InputStream stream = getClass().getResourceAsStream("/images/gorillacmf_logo.png");
        if (stream != null) {
            ImageView img = new ImageView(new Image(stream));
            img.setFitWidth(46);
            img.setFitHeight(46);
            img.setPreserveRatio(true);
            img.setSmooth(true);
            holder.getChildren().add(img);
        } else {
            holder.getStyleClass().add("brand-avatar");
            Label letter = new Label("G");
            letter.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");
            holder.getChildren().add(letter);
        }
        return holder;
    }

    private Button createNavButton(String glyph, String labelText) {
        Label icon = GlyphFactory.create(glyph, 16, null);
        icon.setMinWidth(22);
        Label text = new Label(labelText);
        text.setStyle("-fx-text-fill: inherit;");
        text.setMinWidth(Region.USE_PREF_SIZE);
        HBox content = new HBox(10, icon, text);
        content.setAlignment(Pos.CENTER_LEFT);

        Button btn = new Button();
        btn.setGraphic(content);
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setMinHeight(Region.USE_PREF_SIZE);
        btn.getStyleClass().add("nav-button");
        return btn;
    }
}
