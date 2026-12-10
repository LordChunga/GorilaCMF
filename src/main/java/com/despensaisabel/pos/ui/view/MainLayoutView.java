package com.despensaisabel.pos.ui.view;

import com.despensaisabel.pos.ui.AppServices;
import com.despensaisabel.pos.ui.AppStateController;
import com.despensaisabel.pos.ui.dialog.CajaInicialDialog;
import com.despensaisabel.pos.ui.dialog.CajaManagementDialog;
import com.despensaisabel.pos.ui.dialog.ModalOverlayHost;
import com.despensaisabel.pos.ui.util.AsyncRunner;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;

import java.math.BigDecimal;
import java.util.Optional;

public class MainLayoutView extends StackPane {

    private final AppStateController controller;
    private final SidebarView sidebarView;
    private final StackPane contentContainer;

    private final PosView posView;
    private final ProductsView productsView;
    private final ComprasView comprasView;
    private final MetricasView metricasView;
    private final ClientsView clientsView;
    private final AjustesView ajustesView;
    private int activeTabIndex = 0;
    private String pendingUpdateUrl = "";

    public MainLayoutView(AppServices services) {
        ModalOverlayHost modalHost = new ModalOverlayHost();
        this.controller = new AppStateController(services, modalHost);

        this.sidebarView = new SidebarView(
                this::switchTab,
                this::openEditCajaModal,
                this::openCajaManagementModal,
                this::openAvailableUpdate,
                this::openArcaSettings);
        this.controller.setStatusListener(sidebarView::setStatusMessage);
        this.controller.setCajaTotalListener(sidebarView::setCajaTotal);

        this.posView = new PosView(controller);
        this.productsView = new ProductsView(controller);
        this.comprasView = new ComprasView(controller);
        this.metricasView = new MetricasView(controller);
        this.clientsView = new ClientsView(controller);
        this.ajustesView = new AjustesView(controller);

        this.controller.setOnDataChanged(this::refreshSharedViews);

        this.contentContainer = new StackPane(posView);
        this.contentContainer.setPadding(new Insets(18));

        BorderPane mainShell = new BorderPane();
        mainShell.setLeft(sidebarView);
        mainShell.setCenter(contentContainer);

        getChildren().addAll(mainShell, modalHost);
        addEventFilter(KeyEvent.KEY_PRESSED, this::handleGlobalKeyPressed);
    }

    public void loadInitialData() {
        try {
            posView.reloadClients();
            posView.reloadPaymentConfigs();
            posView.reloadArcaConfig();
            productsView.refresh();
            comprasView.refresh();
            clientsView.refresh();
            initCajaDiaria();
            triggerDailyAutoBackup();
            checkForGithubUpdates();
            startArcaOfflineRetry();
            controller.setStatus("Datos cargados.");
            posView.focusSearchField();
        } catch (Exception ex) {
            controller.setStatus("Error de base de datos: " + ex.getMessage());
        }
    }

    public void setStatusMessage(String message) {
        controller.setStatus(message);
    }

    private void handleGlobalKeyPressed(KeyEvent event) {
        if (event.getCode() == KeyCode.ESCAPE && controller.isModalOpen()) {
            controller.closeModalIfClosable();
            event.consume();
            return;
        }
        if (controller.isModalOpen()) {
            return;
        }
        if (activeTabIndex == 0) {
            KeyCode code = event.getCode();
            if (code == KeyCode.F2 || code == KeyCode.F4 || code == KeyCode.F6 || code == KeyCode.F8 || code == KeyCode.F9) {
                posView.handleShortcut(code);
                event.consume();
            }
        }
    }

    private void switchTab(int index) {
        this.activeTabIndex = index;
        Node target = switch (index) {
            case 1 -> {
                productsView.refresh();
                yield productsView;
            }
            case 2 -> {
                comprasView.refresh();
                yield comprasView;
            }
            case 3 -> {
                metricasView.refresh();
                yield metricasView;
            }
            case 4 -> {
                clientsView.refresh();
                yield clientsView;
            }
            case 5 -> {
                ajustesView.refresh();
                yield ajustesView;
            }
            default -> {
                posView.reloadClients();
                posView.reloadPaymentConfigs();
                posView.reloadArcaConfig();
                posView.focusSearchField();
                yield posView;
            }
        };
        contentContainer.getChildren().setAll(target);
    }

    private void refreshSharedViews() {
        posView.reloadClients();
        posView.reloadPaymentConfigs();
        posView.reloadArcaConfig();
        productsView.refresh();
        comprasView.refresh();
        clientsView.refresh();
    }

    private void openArcaSettings() {
        sidebarView.setActiveTab(5);
        switchTab(5);
        ajustesView.openArcaTab();
    }

    private void startArcaOfflineRetry() {
        controller.getServices().getArcaRetryScheduler().setPendingCountListener(
                count -> Platform.runLater(() -> sidebarView.setArcaPendingCount(count)));
        controller.getServices().getArcaRetryScheduler().start();
        controller.getServices().getArcaRetryScheduler().notifyPendingCountNow();
    }

    private void initCajaDiaria() {
        Optional<BigDecimal> initial = controller.getServices().getCajaDiariaService().getMontoInicialHoy();
        if (initial.isEmpty()) {
            CajaInicialDialog dialog = new CajaInicialDialog(null, this::saveCajaInicial);
            controller.showModal(dialog, false);
        } else {
            controller.refreshCajaTotal();
        }
    }

    private void openEditCajaModal() {
        BigDecimal current = null;
        try {
            current = controller.getServices().getCajaDiariaService().getMontoInicialHoy().orElse(BigDecimal.ZERO);
        } catch (Exception ignored) {
        }
        CajaInicialDialog dialog = new CajaInicialDialog(current, this::saveCajaInicial);
        controller.showModal(dialog, true);
    }

    private void openCajaManagementModal() {
        controller.showModal(new CajaManagementDialog(controller), true);
    }

    private void saveCajaInicial(BigDecimal monto) {
        try {
            controller.getServices().getCajaDiariaService().saveMontoInicialHoy(monto);
            controller.closeModal();
            controller.refreshCajaTotal();
            controller.setStatus("Caja inicial actualizada.");
        } catch (Exception ex) {
            controller.setStatus("Error al guardar caja: " + ex.getMessage());
        }
    }

    private void triggerDailyAutoBackup() {
        AsyncRunner.run(
                () -> controller.getServices().getBackupService().ensureDailyAutoBackup(),
                path -> { },
                ex -> { }
        );
    }

    private void checkForGithubUpdates() {
        AsyncRunner.run(
                () -> controller.getServices().getUpdateCheckService().checkForUpdates(),
                info -> {
                    if (info.updateAvailable()) {
                        pendingUpdateUrl = info.releaseUrl();
                        sidebarView.showUpdateAvailable(info.latestVersion());
                    }
                },
                ex -> { }
        );
    }

    private void openAvailableUpdate() {
        try {
            controller.getServices().getUpdateCheckService().openReleasePage(pendingUpdateUrl);
        } catch (Exception ex) {
            controller.setStatus(ex.getMessage());
        }
    }
}
