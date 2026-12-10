package com.despensaisabel.pos.ui.view;

import com.despensaisabel.pos.config.AppPaths;
import com.despensaisabel.pos.model.ArcaCondicionIvaEmisor;
import com.despensaisabel.pos.model.ArcaConfig;
import com.despensaisabel.pos.model.ArcaCsrBundle;
import com.despensaisabel.pos.model.ArcaEnvironment;
import com.despensaisabel.pos.model.ArcaPendingInvoice;
import com.despensaisabel.pos.ui.AppStateController;
import com.despensaisabel.pos.ui.util.AsyncRunner;
import com.despensaisabel.pos.ui.util.CurrencyFormatter;
import com.despensaisabel.pos.ui.util.FormLabelFactory;
import com.despensaisabel.pos.ui.util.NumericFieldHelper;
import com.despensaisabel.pos.ui.util.ToggleSwitch;
import com.despensaisabel.pos.ui.util.UiButtonHelper;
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
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.awt.Desktop;
import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;

public class ArcaConfigPane extends VBox {

    private final AppStateController controller;

    private final ToggleSwitch arcaMasterSwitch = new ToggleSwitch();
    private final Label switchBadgeLabel = new Label("DESACTIVADO");
    private final Label switchDescLabel = new Label("");
    private final CheckBox billByDefaultCheck = new CheckBox("Facturar automáticamente al presionar Cobrar en el POS");
    private final ComboBox<ArcaEnvironment> envCombo = new ComboBox<>(FXCollections.observableArrayList(ArcaEnvironment.values()));
    private final ComboBox<ArcaCondicionIvaEmisor> condIvaCombo = new ComboBox<>(FXCollections.observableArrayList(ArcaCondicionIvaEmisor.values()));

    private final TextField cuitField = new TextField();
    private final TextField razonSocialField = new TextField();
    private final TextField domicilioField = new TextField();
    private final TextField ptoVtaField = new TextField("1");
    private final TextField alicuotaField = new TextField("21");
    private final TextField topeCfField = new TextField("10000000");

    private final TextField certPathField = new TextField();
    private final TextField keyPathField = new TextField();
    private final PasswordField certPasswordField = new PasswordField();

    private final Button testBtn = new Button("Probar Conexión con ARCA");
    private final Button retryBtn = new Button("Reintentar Pendientes Ahora");

    private final Label feedbackLabel = new Label("");
    private final Label testResultLabel = new Label("");
    private final Label pendingHeaderLabel = new Label("Comprobantes pendientes de sincronización (0)");
    private final ObservableList<ArcaPendingInvoice> pendingItems = FXCollections.observableArrayList();
    private boolean suppressSwitchListener;

    public ArcaConfigPane(AppStateController controller) {
        this.controller = controller;
        setSpacing(12);
        setPadding(new Insets(4, 0, 0, 0));

        VBox content = new VBox(16,
                buildMasterSwitchCard(),
                buildConfigFormCard(),
                buildOfflineQueueCard(),
                buildOnboardingGuideCard()
        );
        content.setPadding(new Insets(2, 6, 12, 2));

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        getChildren().add(scroll);
        updateSwitchAppearance(false);
        arcaMasterSwitch.selectedProperty().addListener((obs, oldVal, newVal) -> {
            if (!suppressSwitchListener) {
                handleMasterSwitchToggled(Boolean.TRUE.equals(newVal));
            }
        });
    }

    private VBox buildMasterSwitchCard() {
        VBox card = new VBox(8);
        card.getStyleClass().add("pos-inner-card");
        card.setPadding(new Insets(16, 18, 16, 18));

        Label title = new Label("Integración con ARCA (Facturación Electrónica)");
        title.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        title.setWrapText(true);

        switchBadgeLabel.setMinWidth(Region.USE_PREF_SIZE);

        HBox titleRow = new HBox(10, title, switchBadgeLabel);
        titleRow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(titleRow, Priority.ALWAYS);

        switchDescLabel.getStyleClass().add("muted-text");
        switchDescLabel.setStyle("-fx-font-size: 12px;");
        switchDescLabel.setWrapText(true);

        VBox leftInfo = new VBox(4, titleRow, switchDescLabel);
        HBox.setHgrow(leftInfo, Priority.ALWAYS);

        HBox topRow = new HBox(16, leftInfo, arcaMasterSwitch);
        topRow.setAlignment(Pos.CENTER_LEFT);

        card.getChildren().add(topRow);
        return card;
    }

    private void updateSwitchAppearance(boolean enabled) {
        if (enabled) {
            switchBadgeLabel.setText("ACTIVADO");
            switchBadgeLabel.getStyleClass().setAll("badge-alert-ok");
            switchDescLabel.setText("Encendido: el Punto de Venta emite comprobantes electrónicos, solicita CAE y sincroniza con ARCA.");
        } else {
            switchBadgeLabel.setText("DESACTIVADO");
            switchBadgeLabel.getStyleClass().setAll("badge-stock-out");
            switchDescLabel.setText("Apagado: no se conecta con ARCA ni envía facturas. El Punto de Venta sigue funcionando normalmente sin emitir comprobantes fiscales.");
        }
        testBtn.setDisable(!enabled);
        retryBtn.setDisable(!enabled);
        billByDefaultCheck.setDisable(!enabled);
    }

    private void handleMasterSwitchToggled(boolean enabled) {
        updateSwitchAppearance(enabled);
        if (!enabled) {
            AsyncRunner.runVoid(
                    () -> controller.getServices().getArcaBillingService().setIntegrationEnabled(false),
                    () -> {
                        setFeedback("Integración con ARCA desactivada. El Punto de Venta seguirá operando normalmente sin enviar datos a ARCA.", false);
                        controller.setStatus("ARCA desactivado (modo ventas locales sin facturación).");
                        controller.getServices().getArcaRetryScheduler().notifyPendingCountNow();
                        controller.notifyDataChanged();
                    },
                    ex -> setFeedback("Error al desactivar ARCA: " + ex.getMessage(), true)
            );
        } else {
            AsyncRunner.runVoid(
                    () -> controller.getServices().getArcaBillingService().setIntegrationEnabled(true),
                    () -> {
                        setFeedback("Integración con ARCA activada. El Punto de Venta ya puede emitir facturas electrónicas.", false);
                        controller.setStatus("ARCA activado.");
                        controller.getServices().getArcaRetryScheduler().notifyPendingCountNow();
                        controller.notifyDataChanged();
                    },
                    ex -> setFeedback("Interruptor encendido: " + ex.getMessage()
                            + " Completá los datos abajo y tocá 'Guardar Configuración ARCA'.", true)
            );
        }
    }

    public void refresh() {
        AsyncRunner.run(
                () -> controller.getServices().getArcaBillingService().getConfig(),
                this::populateConfig,
                ex -> setFeedback("Error al cargar configuración ARCA: " + ex.getMessage(), true)
        );
        refreshPendingQueue();
    }

    private VBox buildOnboardingGuideCard() {
        VBox card = new VBox(10);
        card.getStyleClass().add("pos-inner-card");
        card.setPadding(new Insets(16, 18, 16, 18));

        Label title = new Label("Guía Paso a Paso — ¿Qué tenés que hacer una sola vez en ARCA?");
        title.setStyle("-fx-font-size: 15px; -fx-font-weight: bold;");
        title.setWrapText(true);
        HBox.setHgrow(title, Priority.ALWAYS);

        Label intro = new Label("La conexión es 100% gratuita y directa con los Web Services SOAP oficiales de ARCA (sin intermediarios pagos). Una vez configurado, el kiosquero solo cobra con un clic y GorillaCMF renueva los permisos cada 12 horas en segundo plano.");
        intro.getStyleClass().add("muted-text");
        intro.setWrapText(true);
        intro.setStyle("-fx-font-size: 12px;");

        VBox steps = new VBox(7,
                buildStepRow("1", "Completá tus datos fiscales abajo y generá tu pedido (.csr)",
                        "Cargá tu CUIT, Razón Social, si sos Monotributista o Responsable Inscripto y tu Punto de Venta. Tocá el botón 'Generar Clave (.key) y Pedido (.csr)' abajo: la app crea los archivos automáticamente en tu PC."),
                buildStepRow("2", "Subí el archivo .csr en el portal de ARCA y bajá el Certificado (.crt)",
                        "Ingresá a ARCA con Clave Fiscal → 'Administración de Certificados Digitales' (o 'WSASS' si primero querés probar gratis en Homologación). Subí el archivo .csr generado y descargá tu certificado .crt."),
                buildStepRow("3", "Habilitá un Punto de Venta para Web Services",
                        "En ARCA → 'Administración de Puntos de Venta y Domicilios', creá un Punto de Venta nuevo con el sistema 'RECE para Aplicativo y Web Services' (ej: Punto de Venta 2) y anotá ese número abajo."),
                buildStepRow("4", "Autorizá los 2 servicios gratuitos en Administrador de Relaciones",
                        "En ARCA → 'Administrador de Relaciones de Clave Fiscal' → 'Nueva Relación', asociá tu certificado a: (a) 'wsfe' (Facturación Electrónica) y (b) 'ws_sr_padron_a5' (Consulta de Padrón para autocompletar Factura A)."),
                buildStepRow("5", "Cargá el .crt abajo, guardá y probá la conexión",
                        "Elegí el archivo .crt descargado (o un archivo único .p12), tocá 'Guardar Configuración' y luego 'Probar Conexión con ARCA'. Recomendamos empezar en 'Homologación' para hacer pruebas sin emitir facturas reales.")
        );

        Button openFolderBtn = new Button("Abrir carpeta de certificados");
        openFolderBtn.getStyleClass().add("pos-secondary-button");
        openFolderBtn.setStyle("-fx-font-size: 12px; -fx-padding: 6 12 6 12; -fx-min-height: 32;");
        UiButtonHelper.noTruncate(openFolderBtn);
        openFolderBtn.setOnAction(e -> openArcaFolder());

        HBox headerRow = new HBox(10, title, openFolderBtn);
        headerRow.setAlignment(Pos.CENTER_LEFT);

        card.getChildren().addAll(headerRow, intro, steps);
        return card;
    }

    private HBox buildStepRow(String number, String stepTitle, String stepDetail) {
        Label numLbl = new Label(number);
        numLbl.setStyle("-fx-font-weight: bold; -fx-font-size: 12px; -fx-text-fill: #FFFFFF;");
        StackPane badge = new StackPane(numLbl);
        badge.setMinSize(24, 24);
        badge.setPrefSize(24, 24);
        badge.setMaxSize(24, 24);
        badge.setStyle("-fx-background-color: #5E42A6; -fx-background-radius: 12;");

        Label titleLbl = new Label(stepTitle);
        titleLbl.setStyle("-fx-font-weight: bold; -fx-font-size: 12.5px;");
        titleLbl.setWrapText(true);

        Label detailLbl = new Label(stepDetail);
        detailLbl.getStyleClass().add("muted-text");
        detailLbl.setStyle("-fx-font-size: 11.5px;");
        detailLbl.setWrapText(true);

        VBox texts = new VBox(2, titleLbl, detailLbl);
        HBox.setHgrow(texts, Priority.ALWAYS);

        HBox row = new HBox(10, badge, texts);
        row.setAlignment(Pos.TOP_LEFT);
        return row;
    }

    private VBox buildConfigFormCard() {
        VBox card = new VBox(14);
        card.getStyleClass().add("pos-inner-card");
        card.setPadding(new Insets(18));

        Label title = new Label("Datos que debés completar para Facturación ARCA");
        title.setStyle("-fx-font-size: 15px; -fx-font-weight: bold;");

        billByDefaultCheck.setStyle("-fx-font-size: 12.5px;");

        VBox togglesBox = new VBox(6, billByDefaultCheck);

        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(12);
        ColumnConstraints col1 = new ColumnConstraints();
        col1.setPercentWidth(50);
        ColumnConstraints col2 = new ColumnConstraints();
        col2.setPercentWidth(50);
        grid.getColumnConstraints().addAll(col1, col2);

        cuitField.setPromptText("Ej: 20-12345678-9 (11 dígitos)");
        razonSocialField.setPromptText("Ej: Kiosco GorillaCMF / Tu Nombre");
        domicilioField.setPromptText("Ej: Av. San Martín 1234, CABA");
        ptoVtaField.setPromptText("Ej: 2 (habilitado en ARCA como Web Services)");
        alicuotaField.setPromptText("21");
        topeCfField.setPromptText("10000000");
        NumericFieldHelper.enableAutoSelect(ptoVtaField, alicuotaField, topeCfField);

        envCombo.setMaxWidth(Double.MAX_VALUE);
        condIvaCombo.setMaxWidth(Double.MAX_VALUE);

        grid.add(buildFieldBlock("Entorno ARCA *", envCombo,
                "Usá 'Homologación' para probar gratis; cambiá a 'Producción' para emitir facturas reales."), 0, 0);
        grid.add(buildFieldBlock("Condición frente al IVA del comercio *", condIvaCombo,
                "Define automáticamente si GorillaCMF emite Factura C o Facturas A y B."), 1, 0);

        grid.add(buildFieldBlock("CUIT del comercio *", cuitField,
                "Tu CUIT de 11 dígitos registrado en ARCA."), 0, 1);
        grid.add(buildFieldBlock("Punto de Venta Web Service *", ptoVtaField,
                "Número del punto de venta habilitado como 'RECE para Aplicativo y Web Services'."), 1, 1);

        grid.add(buildFieldBlock("Razón Social / Nombre del negocio", razonSocialField,
                "Se imprime en el encabezado de tus tickets fiscales."), 0, 2);
        grid.add(buildFieldBlock("Domicilio Comercial", domicilioField,
                "Opcional. Aparece en el ticket fiscal junto a tu CUIT."), 1, 2);

        grid.add(buildFieldBlock("Tope Consumidor Final sin DNI/CUIT ($)", topeCfField,
                "Monto a partir del cual ARCA exige identificar al comprador (normativa vigente: $10.000.000)."), 0, 3);
        grid.add(buildFieldBlock("Alícuota IVA por defecto (%)", alicuotaField,
                "Solo aplica a Responsable Inscripto para calcular Factura A y B (generalmente 21%)."), 1, 3);

        // Certificados section
        Label certTitle = new Label("Certificado Digital y Clave Privada (para renovar tokens automáticamente cada 12 hs)");
        certTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 13px;");
        VBox.setMargin(certTitle, new Insets(6, 0, 0, 0));

        Button generateCsrBtn = new Button("Generar Clave (.key) y Pedido (.csr) automáticamente");
        generateCsrBtn.getStyleClass().add("rounded-button");
        UiButtonHelper.enableWrapping(generateCsrBtn);
        generateCsrBtn.setOnAction(e -> handleGenerateCsr());

        Label csrHint = new Label("¿Todavía no tenés certificado? Completá tu CUIT arriba y tocá este botón para crear el .key y el .csr listos para subir a ARCA.");
        csrHint.getStyleClass().add("muted-text");
        csrHint.setStyle("-fx-font-size: 11.5px;");
        csrHint.setWrapText(true);
        VBox csrRow = new VBox(6, generateCsrBtn, csrHint);

        certPathField.setPromptText("Seleccioná tu certificado .crt descargado de ARCA (o un archivo .p12 / .pfx)");
        HBox.setHgrow(certPathField, Priority.ALWAYS);
        Button browseCertBtn = new Button("Seleccionar .crt / .p12");
        browseCertBtn.getStyleClass().add("pos-secondary-button");
        UiButtonHelper.noTruncate(browseCertBtn);
        browseCertBtn.setOnAction(e -> pickCertificateFile());
        HBox certPickerRow = new HBox(8, certPathField, browseCertBtn);
        certPickerRow.setAlignment(Pos.CENTER_LEFT);

        keyPathField.setPromptText("Seleccioná tu clave privada .key (se completa sola al generar CSR; dejar vacío si usás .p12)");
        HBox.setHgrow(keyPathField, Priority.ALWAYS);
        Button browseKeyBtn = new Button("Seleccionar .key");
        browseKeyBtn.getStyleClass().add("pos-secondary-button");
        UiButtonHelper.noTruncate(browseKeyBtn);
        browseKeyBtn.setOnAction(e -> pickPrivateKeyFile());
        HBox keyPickerRow = new HBox(8, keyPathField, browseKeyBtn);
        keyPickerRow.setAlignment(Pos.CENTER_LEFT);

        certPasswordField.setPromptText("Opcional: solo si tu archivo .p12 o .key tiene contraseña");

        VBox certFields = new VBox(10,
                certTitle,
                csrRow,
                buildFieldBlock("Archivo de Certificado Digital (.crt o .p12) *", certPickerRow,
                        "Es el certificado que descargás desde ARCA luego de subir el .csr."),
                buildFieldBlock("Archivo de Clave Privada (.key)", keyPickerRow,
                        "Requerido si cargás un .crt. Si usás un archivo .p12/.pfx dejalo en blanco."),
                buildFieldBlock("Contraseña del certificado (opcional)", certPasswordField,
                        "Completar solo si protegiste tu .p12 o .key con contraseña.")
        );

        feedbackLabel.setWrapText(true);
        feedbackLabel.setStyle("-fx-font-size: 12px;");

        testResultLabel.setWrapText(true);
        testResultLabel.setStyle("-fx-font-size: 12px; -fx-font-family: 'Consolas', monospace;");
        testResultLabel.setVisible(false);
        testResultLabel.setManaged(false);

        Button saveBtn = new Button("Guardar Configuración ARCA");
        saveBtn.getStyleClass().add("primary-button");
        saveBtn.setOnAction(e -> handleSaveConfig());

        testBtn.getStyleClass().add("rounded-button");
        testBtn.setOnAction(e -> handleTestConnection());

        FlowPane actionRow = UiButtonHelper.createActionBar(10, 8, saveBtn, testBtn);

        card.getChildren().addAll(title, FormLabelFactory.requiredLegend(), togglesBox, grid, certFields, feedbackLabel, testResultLabel, actionRow);
        return card;
    }

    private VBox buildOfflineQueueCard() {
        VBox card = new VBox(10);
        card.getStyleClass().add("pos-inner-card");
        card.setPadding(new Insets(16, 18, 16, 18));

        pendingHeaderLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");
        pendingHeaderLabel.setWrapText(true);
        HBox.setHgrow(pendingHeaderLabel, Priority.ALWAYS);
        Label desc = new Label("Si se cae internet o ARCA no responde al momento de cobrar, GorillaCMF guarda la venta localmente, emite un ticket provisorio y reintenta automáticamente cada 3 minutos hasta obtener el CAE.");
        desc.getStyleClass().add("muted-text");
        desc.setStyle("-fx-font-size: 11.5px;");
        desc.setWrapText(true);

        retryBtn.getStyleClass().add("pos-secondary-button");
        UiButtonHelper.noTruncate(retryBtn);
        retryBtn.setOnAction(e -> handleRetryPendingQueue());

        HBox topRow = new HBox(10, pendingHeaderLabel, retryBtn);
        topRow.setAlignment(Pos.CENTER_LEFT);

        TableView<ArcaPendingInvoice> table = new TableView<>(pendingItems);
        table.setPrefHeight(150);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("No hay comprobantes pendientes de sincronización."));

        TableColumn<ArcaPendingInvoice, String> clientCol = new TableColumn<>("Cliente");
        clientCol.setPrefWidth(150);
        clientCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getClienteNombre()));

        TableColumn<ArcaPendingInvoice, String> totalCol = new TableColumn<>("Total");
        totalCol.setPrefWidth(100);
        totalCol.setCellValueFactory(d -> new SimpleStringProperty(CurrencyFormatter.format(d.getValue().getImporteTotal())));

        TableColumn<ArcaPendingInvoice, String> stateCol = new TableColumn<>("Estado");
        stateCol.setPrefWidth(110);
        stateCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getEstado()));

        TableColumn<ArcaPendingInvoice, Number> triesCol = new TableColumn<>("Intentos");
        triesCol.setPrefWidth(70);
        triesCol.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getIntentos()));

        TableColumn<ArcaPendingInvoice, String> errCol = new TableColumn<>("Último mensaje ARCA");
        errCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getUltimoError()));

        table.getColumns().addAll(List.of(clientCol, totalCol, stateCol, triesCol, errCol));

        card.getChildren().addAll(topRow, desc, table);
        return card;
    }

    private VBox buildFieldBlock(String labelText, javafx.scene.Node control, String helpText) {
        javafx.scene.Node lblNode;
        if (labelText != null && labelText.endsWith("*")) {
            lblNode = FormLabelFactory.requiredBold(labelText.substring(0, labelText.length() - 1).trim());
        } else {
            Label lbl = new Label(labelText);
            lbl.setStyle("-fx-font-weight: bold; -fx-font-size: 12px;");
            lblNode = lbl;
        }

        Label help = new Label(helpText);
        help.getStyleClass().add("muted-text");
        help.setStyle("-fx-font-size: 11px;");
        help.setWrapText(true);

        return new VBox(4, lblNode, control, help);
    }

    private void populateConfig(ArcaConfig cfg) {
        suppressSwitchListener = true;
        try {
            arcaMasterSwitch.setSelectedQuiet(cfg.isHabilitado());
            updateSwitchAppearance(cfg.isHabilitado());
        } finally {
            suppressSwitchListener = false;
        }
        billByDefaultCheck.setSelected(cfg.isFacturarPorDefecto());
        envCombo.setValue(cfg.getAmbiente());
        condIvaCombo.setValue(cfg.getCondicionIvaEmisor());
        cuitField.setText(cfg.getCuitEmisor());
        razonSocialField.setText(cfg.getRazonSocial());
        domicilioField.setText(cfg.getDomicilioComercial());
        ptoVtaField.setText(String.valueOf(cfg.getPuntoVenta()));
        alicuotaField.setText(cfg.getAlicuotaIvaDefault().stripTrailingZeros().toPlainString());
        topeCfField.setText(cfg.getTopeConsumidorFinal().stripTrailingZeros().toPlainString());
        certPathField.setText(cfg.getCertificadoPath());
        keyPathField.setText(cfg.getClavePrivadaPath());
        certPasswordField.setText(cfg.getCertificadoPassword());
    }

    private ArcaConfig readConfigFromForm() {
        ArcaConfig cfg = new ArcaConfig();
        cfg.setHabilitado(arcaMasterSwitch.isSelected());
        cfg.setFacturarPorDefecto(billByDefaultCheck.isSelected());
        cfg.setAmbiente(envCombo.getValue() != null ? envCombo.getValue() : ArcaEnvironment.HOMOLOGACION);
        cfg.setCondicionIvaEmisor(condIvaCombo.getValue() != null
                ? condIvaCombo.getValue()
                : ArcaCondicionIvaEmisor.MONOTRIBUTISTA);
        cfg.setCuitEmisor(cuitField.getText());
        cfg.setRazonSocial(razonSocialField.getText());
        cfg.setDomicilioComercial(domicilioField.getText());

        int ptoVta;
        try {
            ptoVta = Integer.parseInt(ptoVtaField.getText().trim());
        } catch (Exception ex) {
            throw new IllegalArgumentException("El Punto de Venta debe ser un número entero (ej: 1 o 2).");
        }
        cfg.setPuntoVenta(ptoVta);

        BigDecimal alic = CurrencyFormatter.parseDecimal(alicuotaField.getText());
        cfg.setAlicuotaIvaDefault(alic != null ? alic : new BigDecimal("21"));

        BigDecimal tope = CurrencyFormatter.parseDecimal(topeCfField.getText());
        cfg.setTopeConsumidorFinal(tope != null ? tope : new BigDecimal("10000000"));

        cfg.setCertificadoPath(certPathField.getText());
        cfg.setClavePrivadaPath(keyPathField.getText());
        cfg.setCertificadoPassword(certPasswordField.getText());
        return cfg;
    }

    private void handleGenerateCsr() {
        String cuit = cuitField.getText();
        String razon = razonSocialField.getText();
        AsyncRunner.run(
                () -> controller.getServices().getArcaBillingService().generateKeyAndCsr(cuit, razon),
                (ArcaCsrBundle bundle) -> {
                    keyPathField.setText(bundle.privateKeyPath().toString());
                    setFeedback("Clave privada (.key) y pedido (.csr) creados en: "
                            + bundle.csrPath()
                            + "\nSubí ese archivo .csr en el portal de ARCA para descargar tu certificado .crt.", false);
                    controller.setStatus("CSR de ARCA generado correctamente.");
                },
                ex -> setFeedback(ex.getMessage(), true)
        );
    }

    private void pickCertificateFile() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Seleccionar Certificado Digital de ARCA (.crt o .p12)");
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Certificados ARCA (*.crt, *.cer, *.pem, *.p12, *.pfx)", "*.crt", "*.cer", "*.pem", "*.p12", "*.pfx"),
                new FileChooser.ExtensionFilter("Todos los archivos", "*.*")
        );
        File file = chooser.showOpenDialog(getScene() != null ? getScene().getWindow() : null);
        if (file == null) {
            return;
        }
        try {
            Path copied = controller.getServices().getArcaBillingService().importFileToArcaDir(file.toPath(), "cert");
            certPathField.setText(copied.toString());
            setFeedback("Certificado copiado a la carpeta segura de GorillaCMF: " + copied.getFileName(), false);
        } catch (Exception ex) {
            setFeedback(ex.getMessage(), true);
        }
    }

    private void pickPrivateKeyFile() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Seleccionar Clave Privada (.key)");
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Clave privada (*.key, *.pem)", "*.key", "*.pem"),
                new FileChooser.ExtensionFilter("Todos los archivos", "*.*")
        );
        File file = chooser.showOpenDialog(getScene() != null ? getScene().getWindow() : null);
        if (file == null) {
            return;
        }
        try {
            Path copied = controller.getServices().getArcaBillingService().importFileToArcaDir(file.toPath(), "key");
            keyPathField.setText(copied.toString());
            setFeedback("Clave privada copiada a la carpeta segura de GorillaCMF: " + copied.getFileName(), false);
        } catch (Exception ex) {
            setFeedback(ex.getMessage(), true);
        }
    }

    private void handleSaveConfig() {
        ArcaConfig cfg;
        try {
            cfg = readConfigFromForm();
        } catch (Exception ex) {
            setFeedback(ex.getMessage(), true);
            return;
        }
        AsyncRunner.runVoid(
                () -> controller.getServices().getArcaBillingService().saveConfig(cfg),
                () -> {
                    setFeedback("Configuración de Facturación ARCA guardada correctamente.", false);
                    controller.setStatus("Configuración ARCA guardada.");
                    controller.getServices().getArcaRetryScheduler().notifyPendingCountNow();
                    controller.notifyDataChanged();
                },
                ex -> setFeedback(ex.getMessage(), true)
        );
    }

    private void handleTestConnection() {
        ArcaConfig cfg;
        try {
            cfg = readConfigFromForm();
        } catch (Exception ex) {
            setFeedback(ex.getMessage(), true);
            return;
        }
        setFeedback("Conectando con servidores SOAP de ARCA (" + cfg.getAmbiente().getDisplayName() + ")...", false);
        testResultLabel.setVisible(false);
        testResultLabel.setManaged(false);

        AsyncRunner.run(
                () -> controller.getServices().getArcaBillingService().testConnection(cfg),
                res -> {
                    boolean ok = res.wsaaOk() && res.wsfeOk();
                    setFeedback(ok
                            ? "Conexión con ARCA exitosa. Ya podés emitir comprobantes electrónicos."
                            : "No se pudo completar la conexión con ARCA. Revisá el detalle abajo.", !ok);
                    testResultLabel.setText(res.detalle());
                    testResultLabel.setStyle("-fx-font-size: 11.5px; -fx-font-family: 'Consolas', monospace; -fx-text-fill: "
                            + (ok ? "#4ADE80;" : "#FBBF24;"));
                    testResultLabel.setVisible(true);
                    testResultLabel.setManaged(true);
                },
                ex -> setFeedback("Error al probar conexión: " + ex.getMessage(), true)
        );
    }

    private void handleRetryPendingQueue() {
        setFeedback("Sincronizando comprobantes pendientes con ARCA...", false);
        AsyncRunner.run(
                () -> controller.getServices().getArcaBillingService().processPendingQueue(true),
                synced -> {
                    refreshPendingQueue();
                    controller.getServices().getArcaRetryScheduler().notifyPendingCountNow();
                    controller.notifyDataChanged();
                    setFeedback(synced > 0
                            ? "Se autorizaron " + synced + " comprobante(s) pendiente(s) con CAE."
                            : "Sincronización finalizada. Revisá si quedó algún comprobante con error.", false);
                },
                ex -> setFeedback("Error al reintentar pendientes: " + ex.getMessage(), true)
        );
    }

    private void refreshPendingQueue() {
        AsyncRunner.run(
                () -> controller.getServices().getArcaBillingService().getPendingInvoices(),
                list -> {
                    pendingItems.setAll(list);
                    pendingHeaderLabel.setText("Comprobantes pendientes de sincronización (" + list.size() + ")");
                },
                ex -> { }
        );
    }

    private void openArcaFolder() {
        try {
            Path dir = AppPaths.getArcaDir();
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(dir.toFile());
            }
        } catch (Exception ex) {
            setFeedback("Carpeta de certificados: " + AppPaths.getArcaDir(), false);
        }
    }

    private void setFeedback(String msg, boolean isError) {
        feedbackLabel.setText(msg != null ? msg : "");
        feedbackLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: " + (isError ? "#F87171;" : "#4ADE80;"));
    }

    private Region createSpacer() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        return r;
    }
}
