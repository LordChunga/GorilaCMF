package com.despensaisabel.pos.ui.view;

import com.despensaisabel.pos.model.ArcaConfig;
import com.despensaisabel.pos.model.ArcaFiscalOutcome;
import com.despensaisabel.pos.model.CartItem;
import com.despensaisabel.pos.model.Client;
import com.despensaisabel.pos.model.HeldSale;
import com.despensaisabel.pos.model.PaymentEntry;
import com.despensaisabel.pos.model.PaymentMethod;
import com.despensaisabel.pos.model.PosCartTabSession;
import com.despensaisabel.pos.model.Product;
import com.despensaisabel.pos.model.SaleConfirmationRequest;
import com.despensaisabel.pos.model.SaleConfirmationResult;
import com.despensaisabel.pos.model.Venta;
import com.despensaisabel.pos.model.VentaDetalle;
import com.despensaisabel.pos.ui.AppStateController;
import com.despensaisabel.pos.ui.cell.AddProductButtonCell;
import com.despensaisabel.pos.ui.dialog.CustomAmountDialog;
import com.despensaisabel.pos.ui.dialog.HeldSalesDialog;
import com.despensaisabel.pos.ui.dialog.MixedPaymentDialog;
import com.despensaisabel.pos.ui.dialog.PriceCheckDialog;
import com.despensaisabel.pos.ui.dialog.TicketPreviewDialog;
import com.despensaisabel.pos.ui.dialog.WeightQuantityDialog;
import com.despensaisabel.pos.ui.util.AsyncRunner;
import com.despensaisabel.pos.ui.util.CurrencyFormatter;
import com.despensaisabel.pos.ui.util.GlyphFactory;
import com.despensaisabel.pos.ui.util.NumericFieldHelper;
import com.despensaisabel.pos.ui.util.UiButtonHelper;
import javafx.application.Platform;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class PosView extends VBox {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final AppStateController controller;
    private final ObservableList<Product> searchResults = FXCollections.observableArrayList();
    private final List<Client> allClients = new ArrayList<>();
    private final ObservableList<Client> filteredClients = FXCollections.observableArrayList();
    private final List<CartItem> cartItems = new ArrayList<>();
    private final List<HeldSale> heldSales = new ArrayList<>();

    // Chrome-style parallel cart tabs (Venta 1, Venta 2, Venta 3, ...)
    private final List<PosCartTabSession> cartTabs = new ArrayList<>();
    private int activeCartTabIndex = 0;
    private int nextCartTabNumber = 1;
    private boolean switchingCartTab;
    private final HBox chromeTabsBox = new HBox(4);

    private final TextField searchField = new TextField();
    private final TableView<Product> resultsTable = new TableView<>(searchResults);
    private final VBox cartListBox = new VBox(8);
    private final Label cartTopTotalLabel = new Label("Total: " + CurrencyFormatter.format(BigDecimal.ZERO));
    private final Button heldListBtn = new Button("En espera (0)");
    private final Button lastTicketBtn = new Button("Último Ticket");

    private Client selectedClient = new Client(0, "Consumidor Final");
    private final Label selectedClientLabel = new Label("Consumidor Final");
    private final Button clearClientBtn = new Button("\u00D7");
    private final TextField clientSearchField = new TextField();
    private final ListView<Client> clientResultsList = new ListView<>(filteredClients);
    private final Label itemsBadgeLabel = new Label("0 items");
    private final Label subtotalValueLabel = new Label(CurrencyFormatter.format(BigDecimal.ZERO));
    private final Label adjustmentsLabel = new Label("");
    private final Label totalValueLabel = new Label(CurrencyFormatter.format(BigDecimal.ZERO));

    private final TextField discountField = new TextField();
    private final ComboBox<String> discountTypeCombo = new ComboBox<>(FXCollections.observableArrayList("%", "$"));
    private final TextField surchargeField = new TextField();
    private final ComboBox<String> surchargeTypeCombo = new ComboBox<>(FXCollections.observableArrayList("%", "$"));

    private final VBox cashChangeBox = new VBox(6);
    private final TextField cashPaidField = new TextField();
    private final Label changeValueLabel = new Label("Vuelto: $ 0,00");

    private final Label activeMethodLabel = new Label("Efectivo");
    private final Label processSaleBtnLabel = new Label("Procesar Venta (F2)");
    private final Button processSaleBtn = new Button();
    private final Button mixedPayBtn = new Button("Pago Mixto (2 medios)");

    // ARCA quick billing & Padrón A5 lookup controls
    private ArcaConfig arcaConfig = new ArcaConfig();
    private final TextField quickCuitField = new TextField();
    private final Button lookupCuitBtn = new Button("ARCA");
    private final HBox quickCuitRow = new HBox(6);
    private final Label clientFiscalMetaLabel = new Label("");
    private final CheckBox emitArcaCheck = new CheckBox("Emitir Factura ARCA");
    private final Label arcaComprobanteBadge = new Label("Factura C");
    private final HBox arcaToggleRow = new HBox(8);
    private final VBox buyerDocBox = new VBox(4);
    private final TextField buyerDocField = new TextField();

    private final Map<String, Button> paymentButtons = new LinkedHashMap<>();
    private final Map<String, BigDecimal> configuredSurcharges = new LinkedHashMap<>();
    private String selectedPaymentMethod = PaymentMethod.EFECTIVO.getValue();
    private long lastEmptyEnterMillis = 0;

    private String lastTicketText;
    private String lastTicketInvoice;
    private String lastTicketPhone;
    private Image lastTicketQrImage;

    public PosView(AppStateController controller) {
        this.controller = controller;
        setSpacing(10);

        cartTabs.add(new PosCartTabSession(nextCartTabNumber++, true));
        HBox chromeTabStrip = buildChromeTabBar();

        VBox leftColumn = buildLeftColumn();
        HBox.setHgrow(leftColumn, Priority.ALWAYS);

        VBox rightColumn = buildRightColumn();

        HBox workspaceRow = new HBox(16, leftColumn, rightColumn);
        VBox.setVgrow(workspaceRow, Priority.ALWAYS);

        getChildren().addAll(chromeTabStrip, workspaceRow);
        rebuildChromeTabs();
        refreshCartUi();
    }

    private HBox buildChromeTabBar() {
        chromeTabsBox.setAlignment(Pos.BOTTOM_LEFT);

        Button addTabBtn = new Button("+");
        addTabBtn.getStyleClass().add("chrome-tab-add");
        addTabBtn.setTooltip(new Tooltip("Nueva pestaña de venta paralela"));
        addTabBtn.setOnAction(e -> addNewCartTab());
        HBox.setMargin(addTabBtn, new Insets(0, 0, 4, 6));

        HBox tabStripContent = new HBox(2, chromeTabsBox, addTabBtn);
        tabStripContent.setAlignment(Pos.BOTTOM_LEFT);

        ScrollPane tabScroll = new ScrollPane(tabStripContent);
        tabScroll.setFitToHeight(true);
        tabScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        tabScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        tabScroll.setPannable(true);
        tabScroll.setMinHeight(42);
        tabScroll.setPrefHeight(42);
        tabScroll.setMaxHeight(42);
        HBox.setHgrow(tabScroll, Priority.ALWAYS);

        HBox strip = new HBox(tabScroll);
        strip.getStyleClass().add("chrome-tab-strip");
        strip.setAlignment(Pos.BOTTOM_LEFT);
        return strip;
    }

    private void rebuildChromeTabs() {
        chromeTabsBox.getChildren().clear();
        boolean showClose = cartTabs.size() > 1;

        for (int i = 0; i < cartTabs.size(); i++) {
            final int tabIdx = i;
            PosCartTabSession session = cartTabs.get(i);
            boolean isActive = (i == activeCartTabIndex);
            int itemCount = isActive ? cartItems.size() : session.getItems().size();

            Label titleLbl = new Label(session.getTitle());
            titleLbl.getStyleClass().add("chrome-tab-label");
            titleLbl.setMinWidth(Region.USE_PREF_SIZE);

            HBox tabNode = new HBox(7, titleLbl);
            tabNode.setAlignment(Pos.CENTER_LEFT);
            tabNode.getStyleClass().add("chrome-tab");
            if (isActive) {
                tabNode.getStyleClass().add("chrome-tab-active");
            }

            if (itemCount > 0) {
                Label countBadge = new Label(String.valueOf(itemCount));
                countBadge.getStyleClass().add("chrome-tab-count");
                countBadge.setMinWidth(Region.USE_PREF_SIZE);
                tabNode.getChildren().add(countBadge);
            }

            if (showClose) {
                Button closeTabBtn = new Button("\u00D7");
                closeTabBtn.getStyleClass().add("chrome-tab-close");
                closeTabBtn.setTooltip(new Tooltip("Cerrar " + session.getTitle()));
                closeTabBtn.setOnAction(ev -> {
                    ev.consume();
                    closeCartTab(tabIdx);
                });
                tabNode.getChildren().add(closeTabBtn);
            }

            tabNode.setOnMouseClicked(ev -> {
                if (tabIdx != activeCartTabIndex) {
                    switchToCartTab(tabIdx);
                }
            });

            chromeTabsBox.getChildren().add(tabNode);
        }
    }

    private void addNewCartTab() {
        saveActiveCartTabState();
        boolean defaultArca = arcaConfig != null && arcaConfig.isConfiguredForBilling() && arcaConfig.isFacturarPorDefecto();
        PosCartTabSession created = new PosCartTabSession(nextCartTabNumber++, defaultArca);
        cartTabs.add(created);
        activeCartTabIndex = cartTabs.size() - 1;
        loadCartTabState(created);
        rebuildChromeTabs();
        controller.setStatus(created.getTitle() + " abierta.");
        focusSearchField();
    }

    private void switchToCartTab(int targetIndex) {
        if (targetIndex < 0 || targetIndex >= cartTabs.size() || targetIndex == activeCartTabIndex) {
            return;
        }
        saveActiveCartTabState();
        activeCartTabIndex = targetIndex;
        PosCartTabSession target = cartTabs.get(targetIndex);
        loadCartTabState(target);
        rebuildChromeTabs();
        focusSearchField();
    }

    private void closeCartTab(int index) {
        if (index < 0 || index >= cartTabs.size()) {
            return;
        }
        if (cartTabs.size() <= 1) {
            clearCart();
            return;
        }
        if (index == activeCartTabIndex) {
            cartTabs.remove(index);
            activeCartTabIndex = Math.min(index, cartTabs.size() - 1);
            loadCartTabState(cartTabs.get(activeCartTabIndex));
        } else {
            saveActiveCartTabState();
            cartTabs.remove(index);
            if (index < activeCartTabIndex) {
                activeCartTabIndex--;
            }
        }
        rebuildChromeTabs();
        focusSearchField();
    }

    private void saveActiveCartTabState() {
        if (activeCartTabIndex < 0 || activeCartTabIndex >= cartTabs.size()) {
            return;
        }
        PosCartTabSession session = cartTabs.get(activeCartTabIndex);
        session.getItems().clear();
        session.getItems().addAll(cartItems);
        session.setSelectedClient(selectedClient);
        session.setPaymentMethod(selectedPaymentMethod);
        session.setDiscountText(discountField.getText());
        session.setDiscountType(discountTypeCombo.getValue());
        session.setSurchargeText(surchargeField.getText());
        session.setSurchargeType(surchargeTypeCombo.getValue());
        session.setCashPaidText(cashPaidField.getText());
        session.setBuyerDocText(buyerDocField.getText());
        session.setEmitArca(emitArcaCheck.isSelected());
    }

    private void loadCartTabState(PosCartTabSession session) {
        switchingCartTab = true;
        try {
            cartItems.clear();
            cartItems.addAll(session.getItems());
            setSelectedClient(session.getSelectedClient());
            discountTypeCombo.setValue(session.getDiscountType());
            discountField.setText(session.getDiscountText());
            surchargeTypeCombo.setValue(session.getSurchargeType());
            surchargeField.setText(session.getSurchargeText());
            cashPaidField.setText(session.getCashPaidText());
            buyerDocField.setText(session.getBuyerDocText());
            boolean arcaActive = arcaConfig != null && arcaConfig.isConfiguredForBilling();
            emitArcaCheck.setSelected(arcaActive && session.isEmitArca());
            selectPaymentMethodInternal(session.getPaymentMethod(), false);
            searchField.clear();
            searchResults.clear();
            resultsTable.setVisible(false);
            resultsTable.setManaged(false);
            clientSearchField.clear();
            filteredClients.clear();
            clientResultsList.setVisible(false);
            clientResultsList.setManaged(false);
        } finally {
            switchingCartTab = false;
        }
        refreshCartUi();
    }

    public void focusSearchField() {
        Platform.runLater(searchField::requestFocus);
    }

    public void handleShortcut(KeyCode code) {
        switch (code) {
            case F2 -> confirmSingleMethodSale();
            case F4 -> openCustomAmountModal();
            case F6 -> clearCart();
            case F8 -> openPriceCheckModal();
            case F9 -> pauseCurrentSale();
            default -> { }
        }
    }

    public void reloadPaymentConfigs() {
        try {
            Map<String, BigDecimal> map = controller.getServices().getPaymentConfigService().getRecargoMap();
            configuredSurcharges.clear();
            configuredSurcharges.putAll(map);
            applyConfiguredSurchargeForMethod(selectedPaymentMethod);
        } catch (Exception ignored) {
        }
    }

    public void reloadArcaConfig() {
        try {
            this.arcaConfig = controller.getServices().getArcaBillingService().getConfig();
            boolean active = arcaConfig != null && arcaConfig.isConfiguredForBilling();
            arcaToggleRow.setVisible(active);
            arcaToggleRow.setManaged(active);
            quickCuitRow.setVisible(active);
            quickCuitRow.setManaged(active);
            emitArcaCheck.setSelected(active && arcaConfig.isFacturarPorDefecto());
            updateArcaUiState();
        } catch (Exception ignored) {
        }
    }

    public void reloadClients() {
        try {
            List<Client> loaded = controller.getServices().getClientService().getAllClients();
            allClients.clear();
            allClients.add(new Client(0, "Consumidor Final"));
            allClients.addAll(loaded);

            if (selectedClient != null && selectedClient.getId() > 0) {
                int currentId = selectedClient.getId();
                allClients.stream()
                        .filter(c -> c.getId() == currentId)
                        .findFirst()
                        .ifPresentOrElse(this::setSelectedClient, () -> setSelectedClient(allClients.get(0)));
            } else {
                setSelectedClient(allClients.get(0));
            }
        } catch (Exception ex) {
            controller.setStatus("Error al cargar clientes del POS: " + ex.getMessage());
        }
    }

    private void setSelectedClient(Client client) {
        this.selectedClient = client != null ? client : new Client(0, "Consumidor Final");
        selectedClientLabel.setText(this.selectedClient.getNombre());
        boolean isCustom = this.selectedClient.getId() > 0;
        clearClientBtn.setVisible(isCustom);
        clearClientBtn.setManaged(isCustom);

        String cuit = this.selectedClient.getCuit();
        if (cuit != null && !cuit.isBlank()) {
            clientFiscalMetaLabel.setText("CUIT " + cuit + " • " + this.selectedClient.getCondicionIvaLabel());
            clientFiscalMetaLabel.setVisible(true);
            clientFiscalMetaLabel.setManaged(true);
        } else {
            clientFiscalMetaLabel.setText("");
            clientFiscalMetaLabel.setVisible(false);
            clientFiscalMetaLabel.setManaged(false);
        }
        updateArcaUiState();
    }

    private void filterPosClients(String query) {
        String q = query == null ? "" : query.trim().toLowerCase();
        if (q.isEmpty()) {
            filteredClients.clear();
            clientResultsList.setVisible(false);
            clientResultsList.setManaged(false);
            return;
        }
        List<Client> matches = allClients.stream()
                .filter(c -> c.getNombre().toLowerCase().contains(q)
                        || (c.getTelefono() != null && c.getTelefono().toLowerCase().contains(q))
                        || (c.getCuit() != null && c.getCuit().toLowerCase().contains(q)))
                .limit(8)
                .toList();
        filteredClients.setAll(matches);
        boolean hasMatches = !matches.isEmpty();
        clientResultsList.setVisible(hasMatches);
        clientResultsList.setManaged(hasMatches);
        clientResultsList.setPrefHeight(Math.min(130, matches.size() * 32 + 6));
    }

    private void chooseClientFromSearch(Client client) {
        if (client == null) {
            return;
        }
        setSelectedClient(client);
        clientSearchField.clear();
        filteredClients.clear();
        clientResultsList.setVisible(false);
        clientResultsList.setManaged(false);
    }

    private VBox buildLeftColumn() {
        VBox searchCard = new VBox(8);
        searchCard.getStyleClass().add("pos-panel");
        searchCard.setPadding(new Insets(14, 18, 14, 18));

        Label searchTitle = new Label("Buscar Producto");
        searchTitle.getStyleClass().add("section-title");
        Label searchSub = new Label("Escaneá código o escribí nombre • Atajos: F2 Cobrar | F4 Manual | F6 Vaciar | F8 Precio | F9 Pausar");
        searchSub.getStyleClass().add("muted-text");
        searchSub.setStyle("-fx-font-size: 11px;");
        searchSub.setWrapText(true);

        HBox searchInputBox = new HBox(8);
        searchInputBox.getStyleClass().add("search-box-container");
        Label searchIcon = GlyphFactory.create("\uE721", 14, "#B6B6C3");
        searchField.setPromptText("Buscar producto... (Enter para agregar)");
        searchField.getStyleClass().add("transparent-input");
        HBox.setHgrow(searchField, Priority.ALWAYS);
        searchInputBox.getChildren().addAll(searchIcon, searchField);

        Button priceBtn = new Button("$ Consultar Precio (F8)");
        priceBtn.getStyleClass().add("pos-secondary-button");
        priceBtn.setOnAction(e -> openPriceCheckModal());

        Button customBtn = new Button("+ Monto Manual (F4)");
        customBtn.getStyleClass().add("pos-secondary-button");
        customBtn.setOnAction(e -> openCustomAmountModal());

        FlowPane quickActionsBar = UiButtonHelper.createActionBar(8, 6, priceBtn, customBtn);
        VBox searchControls = new VBox(8, searchInputBox, quickActionsBar);
        VBox.setMargin(searchControls, new Insets(4, 0, 0, 0));

        resultsTable.setMaxHeight(200);
        resultsTable.setPrefHeight(180);
        resultsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        resultsTable.setVisible(false);
        resultsTable.setManaged(false);

        TableColumn<Product, Number> idCol = new TableColumn<>("Id");
        idCol.setPrefWidth(48);
        idCol.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getId()));

        TableColumn<Product, String> nameCol = new TableColumn<>("Producto");
        nameCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDisplayNameWithBadge()));

        TableColumn<Product, String> barcodeCol = new TableColumn<>("Barras");
        barcodeCol.setPrefWidth(115);
        barcodeCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getBarcode()));

        TableColumn<Product, String> stockCol = new TableColumn<>("Stock");
        stockCol.setPrefWidth(60);
        stockCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStockDisplay()));

        TableColumn<Product, Void> actionCol = new TableColumn<>("");
        actionCol.setPrefWidth(95);
        actionCol.setMinWidth(90);
        actionCol.setCellFactory(col -> new AddProductButtonCell(this::addProductToCart));

        resultsTable.getColumns().addAll(List.of(idCol, nameCol, barcodeCol, stockCol, actionCol));

        searchField.textProperty().addListener((obs, o, text) -> performLiveSearch(text));
        searchField.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                if (searchField.getText().isBlank()) {
                    handleDoubleEnterSale();
                } else {
                    addSearchResultToCart();
                }
            }
        });

        searchCard.getChildren().addAll(searchTitle, searchSub, searchControls, resultsTable);

        // Cart panel
        VBox cartCard = new VBox(8);
        cartCard.getStyleClass().add("pos-panel");
        cartCard.setPadding(new Insets(14, 18, 14, 18));
        VBox.setVgrow(cartCard, Priority.ALWAYS);

        Label cartTitle = new Label("Carrito");
        cartTitle.getStyleClass().add("section-title");
        cartTopTotalLabel.getStyleClass().add("muted-text");
        cartTopTotalLabel.setStyle("-fx-font-size: 12px;");
        HBox cartTitleRow = new HBox(10, cartTitle, cartTopTotalLabel);
        cartTitleRow.setAlignment(Pos.BASELINE_LEFT);

        Button pauseBtn = new Button("Pausar (F9)");
        pauseBtn.getStyleClass().add("pos-secondary-button");
        pauseBtn.setStyle("-fx-padding: 5 10 5 10; -fx-min-height: 30; -fx-font-size: 12px;");
        pauseBtn.setOnAction(e -> pauseCurrentSale());

        heldListBtn.getStyleClass().add("pos-secondary-button");
        heldListBtn.setStyle("-fx-padding: 5 10 5 10; -fx-min-height: 30; -fx-font-size: 12px;");
        heldListBtn.setOnAction(e -> openHeldSalesModal());

        lastTicketBtn.getStyleClass().add("pos-secondary-button");
        lastTicketBtn.setStyle("-fx-padding: 5 10 5 10; -fx-min-height: 30; -fx-font-size: 12px;");
        lastTicketBtn.setDisable(true);
        lastTicketBtn.setOnAction(e -> showLastTicket());

        FlowPane cartActions = UiButtonHelper.createActionBar(6, 6, pauseBtn, heldListBtn, lastTicketBtn);
        VBox cartHeader = new VBox(6, cartTitleRow, cartActions);

        ScrollPane cartScroll = new ScrollPane(cartListBox);
        cartScroll.setFitToWidth(true);
        cartScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(cartScroll, Priority.ALWAYS);

        cartCard.getChildren().addAll(cartHeader, cartScroll);

        return new VBox(12, searchCard, cartCard);
    }

    private VBox buildRightColumn() {
        VBox rightContent = new VBox(12);
        rightContent.setPadding(new Insets(14, 16, 14, 16));

        // Client searchable selector (no dropdown)
        Label clientIcon = GlyphFactory.create("\uE77B", 13, "#5E42A6");
        Label clientTitle = new Label("Cliente");
        clientTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 13px;");
        HBox clientHeader = new HBox(6, clientIcon, clientTitle);
        clientHeader.setAlignment(Pos.CENTER_LEFT);

        selectedClientLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 12px; -fx-text-fill: #E8EAED;");
        Region clientBadgeSpacer = new Region();
        HBox.setHgrow(clientBadgeSpacer, Priority.ALWAYS);
        clearClientBtn.getStyleClass().add("ghost-icon-button");
        clearClientBtn.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-padding: 0 4 0 4;");
        clearClientBtn.setVisible(false);
        clearClientBtn.setManaged(false);
        clearClientBtn.setOnAction(e -> setSelectedClient(new Client(0, "Consumidor Final")));

        HBox selectedClientPill = new HBox(6, selectedClientLabel, clientBadgeSpacer, clearClientBtn);
        selectedClientPill.getStyleClass().add("pos-inner-card");
        selectedClientPill.setPadding(new Insets(7, 10, 7, 10));
        selectedClientPill.setAlignment(Pos.CENTER_LEFT);

        clientSearchField.setPromptText("Buscar cliente por nombre o tel...");
        clientSearchField.setStyle("-fx-min-height: 34; -fx-pref-height: 34; -fx-padding: 5 10 5 10; -fx-font-size: 12px;");
        clientSearchField.textProperty().addListener((o, a, text) -> filterPosClients(text));
        clientSearchField.setOnAction(e -> {
            if (!filteredClients.isEmpty()) {
                chooseClientFromSearch(filteredClients.get(0));
            }
        });

        clientResultsList.getStyleClass().add("client-results-list");
        clientResultsList.setVisible(false);
        clientResultsList.setManaged(false);
        clientResultsList.setOnMouseClicked(e -> {
            Client chosen = clientResultsList.getSelectionModel().getSelectedItem();
            if (chosen != null) {
                chooseClientFromSearch(chosen);
            }
        });

        clientFiscalMetaLabel.getStyleClass().add("muted-text");
        clientFiscalMetaLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #38BDF8;");
        clientFiscalMetaLabel.setVisible(false);
        clientFiscalMetaLabel.setManaged(false);

        quickCuitField.setPromptText("CUIT para Factura A (Enter)");
        quickCuitField.setStyle("-fx-min-height: 32; -fx-pref-height: 32; -fx-padding: 4 8 4 8; -fx-font-size: 12px;");
        HBox.setHgrow(quickCuitField, Priority.ALWAYS);
        quickCuitField.setOnAction(e -> lookupClientByCuitInArca());

        lookupCuitBtn.getStyleClass().add("pos-secondary-button");
        lookupCuitBtn.setStyle("-fx-min-height: 32; -fx-pref-height: 32; -fx-padding: 4 10 4 10; -fx-font-size: 11.5px;");
        UiButtonHelper.noTruncate(lookupCuitBtn);
        lookupCuitBtn.setOnAction(e -> lookupClientByCuitInArca());

        quickCuitRow.getChildren().setAll(quickCuitField, lookupCuitBtn);
        quickCuitRow.setAlignment(Pos.CENTER_LEFT);
        quickCuitRow.setVisible(false);
        quickCuitRow.setManaged(false);

        VBox clientSection = new VBox(5, clientHeader, selectedClientPill, clientFiscalMetaLabel, clientSearchField, clientResultsList, quickCuitRow);

        // Discounts & Surcharges
        discountField.setPromptText("Desc.");
        discountField.setStyle("-fx-min-height: 32; -fx-pref-height: 32; -fx-padding: 4 8 4 8; -fx-font-size: 12px;");
        discountTypeCombo.setValue("%");
        discountTypeCombo.getStyleClass().add("compact-combo");
        discountTypeCombo.setPrefWidth(56);

        surchargeField.setPromptText("Rec.");
        surchargeField.setStyle("-fx-min-height: 32; -fx-pref-height: 32; -fx-padding: 4 8 4 8; -fx-font-size: 12px;");
        surchargeTypeCombo.setValue("%");
        surchargeTypeCombo.getStyleClass().add("compact-combo");
        surchargeTypeCombo.setPrefWidth(56);

        discountField.textProperty().addListener((o, a, b) -> refreshTotalsOnly());
        discountTypeCombo.valueProperty().addListener((o, a, b) -> refreshTotalsOnly());
        surchargeField.textProperty().addListener((o, a, b) -> refreshTotalsOnly());
        surchargeTypeCombo.valueProperty().addListener((o, a, b) -> refreshTotalsOnly());
        NumericFieldHelper.enableAutoSelect(discountField, surchargeField, cashPaidField);

        HBox discRow = new HBox(4, discountField, discountTypeCombo);
        HBox.setHgrow(discountField, Priority.ALWAYS);
        HBox surRow = new HBox(4, surchargeField, surchargeTypeCombo);
        HBox.setHgrow(surchargeField, Priority.ALWAYS);

        HBox adjustmentsRow = new HBox(8, discRow, surRow);
        HBox.setHgrow(discRow, Priority.ALWAYS);
        HBox.setHgrow(surRow, Priority.ALWAYS);

        // Summary card
        VBox summaryCard = new VBox(7);
        summaryCard.getStyleClass().add("pos-inner-card");
        summaryCard.setPadding(new Insets(12, 14, 12, 14));

        Label summaryTitle = new Label("Resumen");
        summaryTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");
        Region sumSpacer = new Region();
        HBox.setHgrow(sumSpacer, Priority.ALWAYS);

        itemsBadgeLabel.getStyleClass().addAll("items-count-badge", "muted-text");
        itemsBadgeLabel.setStyle("-fx-font-size: 11px;");
        HBox sumHeader = new HBox(summaryTitle, sumSpacer, itemsBadgeLabel);
        sumHeader.setAlignment(Pos.CENTER_LEFT);

        Label subLbl = new Label("Subtotal:");
        subLbl.getStyleClass().add("muted-text");
        subLbl.setStyle("-fx-font-size: 12px;");
        Region subSpacer = new Region();
        HBox.setHgrow(subSpacer, Priority.ALWAYS);
        subtotalValueLabel.setStyle("-fx-font-size: 12px;");
        HBox subRow = new HBox(subLbl, subSpacer, subtotalValueLabel);

        adjustmentsLabel.getStyleClass().add("muted-text");
        adjustmentsLabel.setStyle("-fx-font-size: 11px;");
        adjustmentsLabel.setVisible(false);
        adjustmentsLabel.setManaged(false);

        Separator divider = new Separator();
        divider.setStyle("-fx-opacity: 0.25;");

        Label totLbl = new Label("Total:");
        totLbl.setStyle("-fx-font-weight: bold; -fx-font-size: 15px;");
        Region totSpacer = new Region();
        HBox.setHgrow(totSpacer, Priority.ALWAYS);
        totalValueLabel.getStyleClass().add("total-text");
        totalValueLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        HBox totRow = new HBox(totLbl, totSpacer, totalValueLabel);
        totRow.setAlignment(Pos.CENTER_LEFT);

        summaryCard.getChildren().addAll(sumHeader, subRow, adjustmentsLabel, adjustmentsRow, divider, totRow);

        // Payment methods 2x3 grid (wider buttons so labels never truncate)
        Label pmTitle = new Label("Método de Pago");
        pmTitle.getStyleClass().add("muted-text");
        pmTitle.setStyle("-fx-font-size: 12px; -fx-font-weight: bold;");

        GridPane pmGrid = new GridPane();
        pmGrid.setHgap(6);
        pmGrid.setVgap(6);
        for (int c = 0; c < 2; c++) {
            ColumnConstraints col = new ColumnConstraints();
            col.setPercentWidth(50);
            col.setHgrow(Priority.ALWAYS);
            pmGrid.getColumnConstraints().add(col);
        }

        PaymentMethod[] methods = PaymentMethod.values();
        for (int i = 0; i < methods.length; i++) {
            PaymentMethod method = methods[i];
            Button btn = new Button(method.getButtonText());
            btn.getStyleClass().add("mp-button");
            btn.setMaxWidth(Double.MAX_VALUE);
            UiButtonHelper.enableWrapping(btn);
            GridPane.setHgrow(btn, Priority.ALWAYS);
            btn.setOnAction(e -> selectPaymentMethod(method.getValue()));
            paymentButtons.put(method.getValue(), btn);
            pmGrid.add(btn, i % 2, i / 2);
        }

        // Cash change calculator (visible when Efectivo is active)
        cashChangeBox.getStyleClass().add("pos-inner-card");
        cashChangeBox.setPadding(new Insets(8, 10, 8, 10));
        Label paidLbl = new Label("Paga con ($):");
        paidLbl.getStyleClass().add("muted-text");
        paidLbl.setStyle("-fx-font-size: 11px;");
        cashPaidField.setPromptText("Ej. 10000");
        cashPaidField.setStyle("-fx-min-height: 32; -fx-pref-height: 32; -fx-padding: 4 8 4 8; -fx-font-size: 13px;");
        cashPaidField.textProperty().addListener((o, a, b) -> updateChangeCalculation());
        changeValueLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #00E676;");
        cashChangeBox.getChildren().addAll(paidLbl, cashPaidField, changeValueLabel);

        // Selected method pill
        Label selectedPrefix = new Label("Método:");
        selectedPrefix.getStyleClass().add("muted-text");
        selectedPrefix.setStyle("-fx-font-size: 12px;");
        activeMethodLabel.getStyleClass().add("accent-text");
        activeMethodLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: bold;");
        HBox methodPill = new HBox(6, selectedPrefix, activeMethodLabel);
        methodPill.setAlignment(Pos.CENTER);
        methodPill.getStyleClass().add("pos-inner-card");
        methodPill.setPadding(new Insets(6, 10, 6, 10));

        // ARCA quick billing toggle & threshold DNI/CUIT box
        emitArcaCheck.setStyle("-fx-font-size: 12px; -fx-font-weight: bold;");
        emitArcaCheck.selectedProperty().addListener((o, a, b) -> updateArcaUiState());

        arcaComprobanteBadge.setStyle("-fx-background-color: #2A2442; -fx-text-fill: #C4B5FD; -fx-background-radius: 6; -fx-padding: 3 8 3 8; -fx-font-size: 11px; -fx-font-weight: bold;");
        Region arcaSpacer = new Region();
        HBox.setHgrow(arcaSpacer, Priority.ALWAYS);
        arcaToggleRow.getChildren().setAll(emitArcaCheck, arcaSpacer, arcaComprobanteBadge);
        arcaToggleRow.setAlignment(Pos.CENTER_LEFT);
        arcaToggleRow.getStyleClass().add("pos-inner-card");
        arcaToggleRow.setPadding(new Insets(7, 10, 7, 10));
        arcaToggleRow.setVisible(false);
        arcaToggleRow.setManaged(false);

        Label buyerDocLbl = new Label("DNI o CUIT obligatorio (supera tope Consumidor Final):");
        buyerDocLbl.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #FBBF24;");
        buyerDocLbl.setWrapText(true);
        buyerDocField.setPromptText("Ingresá DNI (8 dígitos) o CUIT (11 dígitos)");
        buyerDocField.setStyle("-fx-min-height: 32; -fx-pref-height: 32; -fx-padding: 4 8 4 8; -fx-font-size: 12px;");
        buyerDocBox.getStyleClass().add("pos-inner-card");
        buyerDocBox.setPadding(new Insets(8, 10, 8, 10));
        buyerDocBox.getChildren().setAll(buyerDocLbl, buyerDocField);
        buyerDocBox.setVisible(false);
        buyerDocBox.setManaged(false);

        // Process sale button
        HBox procContent = new HBox(8,
                GlyphFactory.create("\uE8C3", 14, "#FFFFFF"),
                processSaleBtnLabel);
        procContent.setAlignment(Pos.CENTER);
        processSaleBtn.setGraphic(procContent);
        processSaleBtn.getStyleClass().add("primary-button");
        processSaleBtn.setMaxWidth(Double.MAX_VALUE);
        processSaleBtn.setPrefHeight(46);
        processSaleBtn.setOnAction(e -> confirmSingleMethodSale());

        // Mixed payment button
        mixedPayBtn.getStyleClass().add("rounded-button");
        mixedPayBtn.setMaxWidth(Double.MAX_VALUE);
        mixedPayBtn.setStyle("-fx-min-height: 36; -fx-font-size: 12px;");
        UiButtonHelper.enableWrapping(mixedPayBtn);
        mixedPayBtn.setOnAction(e -> openMixedPaymentModal());

        // Clear cart button
        Button clearBtn = new Button("Vaciar Carrito (F6)");
        clearBtn.getStyleClass().add("pos-secondary-button");
        clearBtn.setMaxWidth(Double.MAX_VALUE);
        clearBtn.setMinHeight(34);
        UiButtonHelper.enableWrapping(clearBtn);
        clearBtn.setOnAction(e -> clearCart());

        selectPaymentMethod(PaymentMethod.EFECTIVO.getValue());

        rightContent.getChildren().addAll(
                clientSection,
                summaryCard,
                pmTitle,
                pmGrid,
                cashChangeBox,
                methodPill,
                arcaToggleRow,
                buyerDocBox,
                processSaleBtn,
                mixedPayBtn,
                clearBtn
        );

        ScrollPane rightScroll = new ScrollPane(rightContent);
        rightScroll.setFitToWidth(true);
        rightScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(rightScroll, Priority.ALWAYS);

        VBox wrapper = new VBox(rightScroll);
        wrapper.getStyleClass().add("pos-panel");
        wrapper.setPrefWidth(320);
        wrapper.setMinWidth(320);
        wrapper.setMaxWidth(320);
        return wrapper;
    }

    private void performLiveSearch(String query) {
        if (query == null || query.isBlank()) {
            searchResults.clear();
            resultsTable.setVisible(false);
            resultsTable.setManaged(false);
            return;
        }
        try {
            List<Product> rows = controller.getServices().getProductService().searchProducts(query);
            searchResults.setAll(rows);
            boolean hasItems = !rows.isEmpty();
            resultsTable.setVisible(hasItems);
            resultsTable.setManaged(hasItems);
        } catch (Exception ex) {
            controller.setStatus("Error al buscar producto: " + ex.getMessage());
        }
    }

    private void addSearchResultToCart() {
        String search = searchField.getText().trim();
        if (search.isEmpty()) {
            return;
        }
        try {
            Optional<Product> byCode = controller.getServices().getProductService().findByCode(search);
            Product target = byCode.orElse(searchResults.size() == 1 ? searchResults.get(0) : null);
            if (target == null) {
                controller.setStatus("Buscá por id, nombre o código y seleccioná un producto.");
                return;
            }
            addProductToCart(target);
            searchField.clear();
            searchResults.clear();
            resultsTable.setVisible(false);
            resultsTable.setManaged(false);
            focusSearchField();
        } catch (Exception ex) {
            controller.setStatus("Error al agregar producto: " + ex.getMessage());
        }
    }

    private void addProductToCart(Product product) {
        if (product == null) {
            return;
        }
        if (!"Unidad".equals(product.getUnitType())) {
            WeightQuantityDialog dialog = new WeightQuantityDialog(
                    product,
                    qty -> {
                        cartItems.add(createCartItem(product, qty));
                        refreshCartUi();
                        controller.closeModal();
                        searchField.clear();
                        searchResults.clear();
                        resultsTable.setVisible(false);
                        resultsTable.setManaged(false);
                        controller.setStatus(product.getName() + " agregado al carrito.");
                        focusSearchField();
                    },
                    controller::closeModal,
                    controller::setStatus
            );
            controller.showModal(dialog, true);
            return;
        }

        Optional<CartItem> existing = cartItems.stream()
                .filter(i -> i.getProductId() == product.getId())
                .findFirst();

        if (existing.isPresent()) {
            CartItem item = existing.get();
            item.setQuantity(item.getQuantity().add(BigDecimal.ONE));
        } else {
            cartItems.add(createCartItem(product, BigDecimal.ONE));
        }
        refreshCartUi();
        controller.setStatus(product.getName() + " agregado al carrito.");
        focusSearchField();
    }

    private CartItem createCartItem(Product product, BigDecimal quantity) {
        CartItem item = new CartItem();
        item.setProductId(product.getId());
        item.setCode(!product.getBarcode().isBlank() ? product.getBarcode() : ("#" + product.getId()));
        item.setName(product.isPromo() ? "[PROMO] " + product.getName() : product.getName());
        item.setUnitPrice(product.getSalePrice());
        item.setCostPrice(product.getCostPrice());
        item.setUnitType(product.isPromo() ? "Unidad" : product.getUnitType());
        item.setQuantity(quantity);
        item.setStockAvailable(product.getStock());
        item.setPromo(product.isPromo());
        return item;
    }

    private void openPriceCheckModal() {
        PriceCheckDialog dialog = new PriceCheckDialog(controller, searchField.getText(), this::addProductToCart);
        controller.showModal(dialog, true);
    }

    private void openCustomAmountModal() {
        CustomAmountDialog dialog = new CustomAmountDialog(
                (name, price) -> {
                    CartItem item = new CartItem();
                    item.setProductId(0);
                    item.setCode("MANUAL");
                    item.setName(name);
                    item.setUnitPrice(price);
                    item.setCostPrice(BigDecimal.ZERO);
                    item.setUnitType("Unidad");
                    item.setQuantity(BigDecimal.ONE);
                    item.setStockAvailable(new BigDecimal("999999"));
                    cartItems.add(item);
                    refreshCartUi();
                    controller.closeModal();
                    controller.setStatus(name + " agregado al carrito.");
                    focusSearchField();
                },
                controller::closeModal
        );
        controller.showModal(dialog, true);
    }

    private void pauseCurrentSale() {
        if (cartItems.isEmpty()) {
            controller.setStatus("No hay productos en el carrito para pausar.");
            return;
        }
        HeldSale held = new HeldSale(
                UUID.randomUUID().toString(),
                LocalDateTime.now(),
                "Venta pausada",
                cartItems,
                selectedClient,
                selectedPaymentMethod,
                discountField.getText(),
                "%".equals(discountTypeCombo.getValue()),
                surchargeField.getText(),
                "%".equals(surchargeTypeCombo.getValue())
        );
        heldSales.add(held);
        cartItems.clear();
        discountField.clear();
        surchargeField.clear();
        cashPaidField.clear();
        refreshCartUi();
        updateHeldButton();
        controller.setStatus("Venta puesta en espera (" + heldSales.size() + " pendiente(s)).");
        focusSearchField();
    }

    private void openHeldSalesModal() {
        HeldSalesDialog dialog = new HeldSalesDialog(
                heldSales,
                sale -> {
                    heldSales.remove(sale);
                    cartItems.clear();
                    cartItems.addAll(sale.getItems());
                    if (sale.getClient() != null) {
                        setSelectedClient(sale.getClient());
                    }
                    selectPaymentMethod(sale.getPaymentMethod());
                    discountField.setText(sale.getDiscountText());
                    discountTypeCombo.setValue(sale.isDiscountIsPercent() ? "%" : "$");
                    surchargeField.setText(sale.getSurchargeText());
                    surchargeTypeCombo.setValue(sale.isSurchargeIsPercent() ? "%" : "$");
                    refreshCartUi();
                    updateHeldButton();
                    controller.closeModal();
                    controller.setStatus("Venta retomada al carrito.");
                    focusSearchField();
                },
                sale -> {
                    heldSales.remove(sale);
                    updateHeldButton();
                    controller.setStatus("Venta en espera descartada.");
                },
                controller::closeModal
        );
        controller.showModal(dialog, true);
    }

    private void updateHeldButton() {
        heldListBtn.setText("En espera (" + heldSales.size() + ")");
    }

    private void openMixedPaymentModal() {
        if (cartItems.isEmpty()) {
            return;
        }
        BigDecimal finalTotal = computeFinalTotal();
        MixedPaymentDialog dialog = new MixedPaymentDialog(
                finalTotal,
                payments -> {
                    controller.closeModal();
                    String label = "Mixto (" + payments.get(0).metodoPago() + " + " + payments.get(1).metodoPago() + ")";
                    executeSaleConfirmation(payments, label);
                },
                controller::closeModal
        );
        controller.showModal(dialog, true);
    }

    private void confirmSingleMethodSale() {
        if (cartItems.isEmpty()) {
            return;
        }
        BigDecimal total = computeFinalTotal();
        List<PaymentEntry> payments = List.of(new PaymentEntry(selectedPaymentMethod, total));
        executeSaleConfirmation(payments, selectedPaymentMethod);
    }

    private void executeSaleConfirmation(List<PaymentEntry> payments, String metodoLabel) {
        BigDecimal subtotal = computeSubtotal();
        BigDecimal discount = computeDiscount(subtotal);
        BigDecimal surcharge = computeSurcharge(subtotal.subtract(discount));
        BigDecimal total = computeFinalTotal();
        Client chosenClient = selectedClient;
        List<CartItem> itemsSnapshot = new ArrayList<>(cartItems);

        boolean shouldBillArca = arcaConfig != null
                && arcaConfig.isConfiguredForBilling()
                && emitArcaCheck.isSelected();
        String manualDoc = buyerDocField.getText() != null ? buyerDocField.getText().trim() : "";

        if (shouldBillArca
                && controller.getServices().getArcaBillingService().requiresBuyerIdentification(arcaConfig, total, chosenClient)
                && manualDoc.replaceAll("[^0-9]", "").length() < 7) {
            controller.setStatus("Supera el tope de Consumidor Final. Ingresá DNI o CUIT del comprador antes de facturar.");
            buyerDocBox.setVisible(true);
            buyerDocBox.setManaged(true);
            buyerDocField.requestFocus();
            return;
        }

        SaleConfirmationRequest request = new SaleConfirmationRequest(
                itemsSnapshot,
                payments,
                metodoLabel,
                subtotal,
                discount,
                surcharge,
                total,
                chosenClient,
                "Isabel"
        );

        try {
            SaleConfirmationResult result = controller.getServices().getVentaService().confirmSale(request);
            Venta saleSnapshot = buildSaleSnapshot(result, request);
            List<VentaDetalle> detallesSnapshot = buildDetallesSnapshot(request);
            prepareLastTicket(saleSnapshot, detallesSnapshot, request.payments(), chosenClient, null);

            cartItems.clear();
            discountField.clear();
            surchargeField.clear();
            cashPaidField.clear();
            buyerDocField.clear();
            quickCuitField.clear();
            selectPaymentMethod(PaymentMethod.EFECTIVO.getValue());
            setSelectedClient(new Client(0, "Consumidor Final"));
            refreshCartUi();
            controller.refreshCajaTotal();
            controller.notifyDataChanged();
            focusSearchField();

            if (shouldBillArca) {
                controller.setStatus("Venta " + result.invoiceNumber() + " guardada. Solicitando CAE a ARCA...");
                ArcaConfig cfgSnapshot = this.arcaConfig;
                AsyncRunner.run(
                        () -> controller.getServices().getArcaBillingService().billSale(saleSnapshot, chosenClient, manualDoc),
                        (ArcaFiscalOutcome outcome) -> {
                            Image qr = null;
                            if (outcome.isAutorizada()) {
                                String qrUrl = controller.getServices().getArcaBillingService()
                                        .getQrService().buildQrUrl(cfgSnapshot, saleSnapshot);
                                qr = controller.getServices().getArcaBillingService()
                                        .getQrService().generateQrImage(qrUrl, 180);
                                controller.setStatus(saleSnapshot.getComprobanteTipoLabel() + " "
                                        + saleSnapshot.getComprobanteNumeroFormatted()
                                        + " aprobada | CAE: " + outcome.cae());
                            } else {
                                controller.setStatus(outcome.mensaje());
                            }
                            prepareLastTicket(saleSnapshot, detallesSnapshot, request.payments(), chosenClient, qr);
                            controller.getServices().getArcaRetryScheduler().notifyPendingCountNow();
                        },
                        ex -> {
                            controller.setStatus("Venta guardada. Error ARCA: " + ex.getMessage());
                            controller.getServices().getArcaRetryScheduler().notifyPendingCountNow();
                        }
                );
            } else {
                controller.setStatus("Venta " + result.invoiceNumber() + " confirmada (" + CurrencyFormatter.format(total) + ").");
            }
        } catch (Exception ex) {
            controller.setStatus("No se pudo confirmar la venta: " + ex.getMessage());
        }
    }

    private Venta buildSaleSnapshot(SaleConfirmationResult result, SaleConfirmationRequest req) {
        Venta venta = new Venta();
        venta.setId(result.ventaId());
        venta.setInvoiceNumber(result.invoiceNumber());
        venta.setFecha(result.fecha());
        venta.setCliente(req.client() != null && req.client().getId() > 0 ? req.client().getNombre() : "Consumidor Final");
        venta.setMetodoPago(req.metodoPagoLabel());
        venta.setSubtotal(req.subtotal());
        venta.setDescuento(req.descuento());
        venta.setRecargo(req.recargo());
        venta.setTotal(req.total());
        venta.setEstado("Completada");
        return venta;
    }

    private List<VentaDetalle> buildDetallesSnapshot(SaleConfirmationRequest req) {
        List<VentaDetalle> detalles = new ArrayList<>();
        for (CartItem ci : req.cartItems()) {
            VentaDetalle d = new VentaDetalle();
            d.setProductoNombre(ci.getName());
            d.setCantidad(ci.getQuantity());
            d.setPrecioUnitario(ci.getUnitPrice());
            d.setSubtotal(ci.getLineTotal());
            detalles.add(d);
        }
        return detalles;
    }

    private void prepareLastTicket(
            Venta venta,
            List<VentaDetalle> detalles,
            List<PaymentEntry> payments,
            Client chosenClient,
            Image qrImage) {
        lastTicketText = controller.getServices().getTicketService()
                .formatSaleTicket(venta, detalles, payments, arcaConfig);
        lastTicketInvoice = venta.hasCae() ? venta.getComprobanteNumeroFormatted() : venta.getInvoiceNumber();
        lastTicketPhone = chosenClient != null ? chosenClient.getTelefono() : "";
        lastTicketQrImage = qrImage;
        lastTicketBtn.setDisable(false);
    }

    private void showLastTicket() {
        if (lastTicketText == null) {
            return;
        }
        TicketPreviewDialog dialog = new TicketPreviewDialog(
                controller, lastTicketText, "ticket_" + lastTicketInvoice + ".txt", lastTicketPhone, lastTicketQrImage);
        controller.showModal(dialog, true);
    }

    private void lookupClientByCuitInArca() {
        String rawCuit = quickCuitField.getText();
        if (rawCuit == null || rawCuit.isBlank()) {
            controller.setStatus("Ingresá un CUIT de 11 dígitos para consultar en ARCA.");
            return;
        }
        lookupCuitBtn.setDisable(true);
        controller.setStatus("Consultando Padrón ARCA para CUIT " + rawCuit.trim() + "...");
        AsyncRunner.run(
                () -> controller.getServices().getArcaBillingService().lookupAndCacheClientByCuit(rawCuit, false),
                client -> {
                    lookupCuitBtn.setDisable(false);
                    quickCuitField.clear();
                    reloadClients();
                    setSelectedClient(client);
                    controller.setStatus("Cliente autocompletado: " + client.getNombre()
                            + " (" + client.getCondicionIvaLabel() + ").");
                },
                ex -> {
                    lookupCuitBtn.setDisable(false);
                    controller.setStatus("Padrón ARCA: " + ex.getMessage());
                }
        );
    }

    private void updateArcaUiState() {
        boolean active = arcaConfig != null && arcaConfig.isConfiguredForBilling();
        boolean willBill = active && emitArcaCheck.isSelected();
        processSaleBtnLabel.setText(willBill ? "Cobrar / Facturar (F2)" : "Procesar Venta (F2)");
        if (active) {
            String expected = controller.getServices().getArcaBillingService()
                    .getExpectedComprobanteLabel(arcaConfig, selectedClient);
            arcaComprobanteBadge.setText(expected);
        }
        boolean needsDoc = willBill && controller.getServices().getArcaBillingService()
                .requiresBuyerIdentification(arcaConfig, computeFinalTotal(), selectedClient);
        buyerDocBox.setVisible(needsDoc);
        buyerDocBox.setManaged(needsDoc);
    }

    private void clearCart() {
        cartItems.clear();
        discountField.clear();
        surchargeField.clear();
        cashPaidField.clear();
        refreshCartUi();
        controller.setStatus("Carrito vaciado.");
        focusSearchField();
    }

    private void incrementItem(CartItem item) {
        if (item == null || !item.isUnitType()) {
            return;
        }
        item.setQuantity(item.getQuantity().add(BigDecimal.ONE));
        refreshCartUi();
    }

    private void decrementItem(CartItem item) {
        if (item == null) {
            return;
        }
        if (!item.isUnitType() || item.getQuantity().compareTo(BigDecimal.ONE) <= 0) {
            removeItem(item);
            return;
        }
        item.setQuantity(item.getQuantity().subtract(BigDecimal.ONE));
        refreshCartUi();
    }

    private void removeItem(CartItem item) {
        cartItems.remove(item);
        refreshCartUi();
        controller.setStatus(item.getName() + " eliminado del carrito.");
    }

    private void selectPaymentMethod(String method) {
        selectPaymentMethodInternal(method, !switchingCartTab);
    }

    private void selectPaymentMethodInternal(String method, boolean applyDefaultSurcharge) {
        this.selectedPaymentMethod = method;
        activeMethodLabel.setText(method);
        for (Map.Entry<String, Button> entry : paymentButtons.entrySet()) {
            entry.getValue().getStyleClass().remove("mp-button-active");
            if (entry.getKey().equals(method)) {
                entry.getValue().getStyleClass().add("mp-button-active");
            }
        }
        boolean isCash = PaymentMethod.EFECTIVO.getValue().equals(method);
        cashChangeBox.setVisible(isCash);
        cashChangeBox.setManaged(isCash);
        if (applyDefaultSurcharge) {
            applyConfiguredSurchargeForMethod(method);
        } else {
            refreshTotalsOnly();
        }
        updateChangeCalculation();
    }

    private void applyConfiguredSurchargeForMethod(String method) {
        BigDecimal configured = configuredSurcharges.getOrDefault(method, BigDecimal.ZERO);
        if (configured != null && configured.compareTo(BigDecimal.ZERO) > 0) {
            surchargeTypeCombo.setValue("%");
            String text = configured.stripTrailingZeros().scale() <= 0
                    ? configured.toBigInteger().toString()
                    : configured.stripTrailingZeros().toPlainString();
            surchargeField.setText(text);
        } else {
            surchargeField.clear();
        }
        refreshTotalsOnly();
    }

    private void handleDoubleEnterSale() {
        if (cartItems.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastEmptyEnterMillis <= 700) {
            lastEmptyEnterMillis = 0;
            confirmSingleMethodSale();
        } else {
            lastEmptyEnterMillis = now;
            controller.setStatus("Presioná Enter nuevamente para confirmar la venta.");
        }
    }

    private void refreshCartUi() {
        cartListBox.getChildren().clear();
        for (CartItem item : cartItems) {
            cartListBox.getChildren().add(new CartItemRow(
                    item,
                    this::decrementItem,
                    this::incrementItem,
                    this::removeItem
            ));
        }
        if (activeCartTabIndex >= 0 && activeCartTabIndex < cartTabs.size()) {
            PosCartTabSession current = cartTabs.get(activeCartTabIndex);
            current.getItems().clear();
            current.getItems().addAll(cartItems);
        }
        rebuildChromeTabs();
        refreshTotalsOnly();
    }

    private void refreshTotalsOnly() {
        BigDecimal subtotal = computeSubtotal();
        BigDecimal discount = computeDiscount(subtotal);
        BigDecimal surcharge = computeSurcharge(subtotal.subtract(discount));
        BigDecimal total = computeFinalTotal();

        subtotalValueLabel.setText(CurrencyFormatter.format(subtotal));
        totalValueLabel.setText(CurrencyFormatter.format(total));
        cartTopTotalLabel.setText("Total: " + CurrencyFormatter.format(total));
        itemsBadgeLabel.setText(cartItems.size() + " items");

        StringBuilder adj = new StringBuilder();
        if (discount.compareTo(BigDecimal.ZERO) > 0) {
            adj.append("Desc: -").append(CurrencyFormatter.format(discount));
        }
        if (surcharge.compareTo(BigDecimal.ZERO) > 0) {
            if (!adj.isEmpty()) {
                adj.append("  |  ");
            }
            adj.append("Rec: +").append(CurrencyFormatter.format(surcharge));
        }
        boolean showAdj = !adj.isEmpty();
        adjustmentsLabel.setText(adj.toString());
        adjustmentsLabel.setVisible(showAdj);
        adjustmentsLabel.setManaged(showAdj);

        boolean empty = cartItems.isEmpty();
        processSaleBtn.setDisable(empty);
        mixedPayBtn.setDisable(empty);
        updateChangeCalculation();
        updateArcaUiState();
    }

    private void updateChangeCalculation() {
        BigDecimal total = computeFinalTotal();
        BigDecimal paid = CurrencyFormatter.parseDecimal(cashPaidField.getText());
        if (paid == null || paid.compareTo(BigDecimal.ZERO) <= 0) {
            changeValueLabel.setText("Vuelto: $ 0,00");
            changeValueLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #B6B6C3;");
            return;
        }
        BigDecimal diff = paid.subtract(total);
        if (diff.compareTo(BigDecimal.ZERO) < 0) {
            changeValueLabel.setText("Faltan: " + CurrencyFormatter.format(diff.abs()));
            changeValueLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #F87171;");
        } else {
            changeValueLabel.setText("Vuelto: " + CurrencyFormatter.format(diff));
            changeValueLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #00E676;");
        }
    }

    private BigDecimal computeSubtotal() {
        return cartItems.stream()
                .map(CartItem::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal computeDiscount(BigDecimal subtotal) {
        BigDecimal raw = CurrencyFormatter.parseDecimal(discountField.getText());
        if (raw == null || raw.compareTo(BigDecimal.ZERO) <= 0 || subtotal.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal disc = "%".equals(discountTypeCombo.getValue())
                ? subtotal.multiply(raw).divide(HUNDRED, 2, RoundingMode.HALF_UP)
                : raw.setScale(2, RoundingMode.HALF_UP);
        return disc.compareTo(subtotal) > 0 ? subtotal : disc;
    }

    private BigDecimal computeSurcharge(BigDecimal baseAfterDiscount) {
        BigDecimal raw = CurrencyFormatter.parseDecimal(surchargeField.getText());
        if (raw == null || raw.compareTo(BigDecimal.ZERO) <= 0 || baseAfterDiscount.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        return "%".equals(surchargeTypeCombo.getValue())
                ? baseAfterDiscount.multiply(raw).divide(HUNDRED, 2, RoundingMode.HALF_UP)
                : raw.setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal computeFinalTotal() {
        BigDecimal subtotal = computeSubtotal();
        BigDecimal discount = computeDiscount(subtotal);
        BigDecimal afterDiscount = subtotal.subtract(discount);
        BigDecimal surcharge = computeSurcharge(afterDiscount);
        return afterDiscount.add(surcharge).setScale(2, RoundingMode.HALF_UP);
    }
}
