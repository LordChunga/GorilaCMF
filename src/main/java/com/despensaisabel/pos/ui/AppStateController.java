package com.despensaisabel.pos.ui;

import com.despensaisabel.pos.ui.dialog.ModalOverlayHost;
import com.despensaisabel.pos.ui.util.AsyncRunner;
import javafx.scene.Node;

import java.math.BigDecimal;
import java.util.function.Consumer;

public class AppStateController {

    private final AppServices services;
    private final ModalOverlayHost modalHost;
    private Consumer<String> statusListener = s -> { };
    private Consumer<BigDecimal> cajaTotalListener = total -> { };
    private Runnable onDataChanged = () -> { };

    public AppStateController(AppServices services, ModalOverlayHost modalHost) {
        this.services = services;
        this.modalHost = modalHost;
    }

    public AppServices getServices() {
        return services;
    }

    public void setStatusListener(Consumer<String> statusListener) {
        this.statusListener = statusListener != null ? statusListener : s -> { };
    }

    public void setCajaTotalListener(Consumer<BigDecimal> cajaTotalListener) {
        this.cajaTotalListener = cajaTotalListener != null ? cajaTotalListener : total -> { };
    }

    public void setOnDataChanged(Runnable onDataChanged) {
        this.onDataChanged = onDataChanged != null ? onDataChanged : () -> { };
    }

    public void setStatus(String message) {
        statusListener.accept(message != null ? message : "");
    }

    public void refreshCajaTotal() {
        AsyncRunner.run(
                () -> services.getCajaDiariaService().getCajaActualTotalHoy(),
                cajaTotalListener,
                ex -> setStatus("Error al actualizar caja: " + ex.getMessage())
        );
    }

    public void notifyDataChanged() {
        onDataChanged.run();
    }

    public void showModal(Node content, boolean closableByBackdrop) {
        modalHost.show(content, closableByBackdrop);
    }

    public void closeModal() {
        modalHost.close();
    }

    public boolean isModalOpen() {
        return modalHost.isVisible();
    }

    public void closeModalIfClosable() {
        modalHost.closeIfClosable();
    }
}
