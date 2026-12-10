package com.despensaisabel.pos.service.arca;

import com.despensaisabel.pos.config.AppPaths;
import com.despensaisabel.pos.model.ArcaConfig;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.IntConsumer;

public class ArcaRetryScheduler {

    private final ArcaBillingService billingService;
    private ScheduledExecutorService executor;
    private IntConsumer pendingCountListener;

    public ArcaRetryScheduler(ArcaBillingService billingService) {
        this.billingService = billingService;
    }

    public void setPendingCountListener(IntConsumer listener) {
        this.pendingCountListener = listener;
    }

    public synchronized void start() {
        if (executor != null && !executor.isShutdown()) {
            return;
        }
        executor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "arca-offline-retry");
            t.setDaemon(true);
            return t;
        });
        executor.scheduleWithFixedDelay(this::runCycleSafe, 20, 180, TimeUnit.SECONDS);
    }

    public void notifyPendingCountNow() {
        IntConsumer listener = this.pendingCountListener;
        if (listener != null) {
            try {
                ArcaConfig cfg = billingService.getConfig();
                if (cfg == null || !cfg.isHabilitado()) {
                    listener.accept(0);
                    return;
                }
                listener.accept(billingService.countPendingInvoices());
            } catch (Exception ignored) {
            }
        }
    }

    public synchronized void shutdown() {
        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }
    }

    private void runCycleSafe() {
        try {
            ArcaConfig cfg = billingService.getConfig();
            if (cfg == null || !cfg.isConfiguredForBilling()) {
                notifyPendingCountNow();
                return;
            }
            int pendingBefore = billingService.countPendingInvoices();
            if (pendingBefore > 0) {
                int synced = billingService.processPendingQueue(false);
                if (synced > 0) {
                    AppPaths.appendLog("INFO", "Cola offline ARCA: se autorizaron " + synced + " comprobante(s).");
                }
            }
            notifyPendingCountNow();
        } catch (Exception ex) {
            AppPaths.appendLog("WARN", "Error en ciclo de reintentos ARCA: " + ex.getMessage());
        }
    }
}
