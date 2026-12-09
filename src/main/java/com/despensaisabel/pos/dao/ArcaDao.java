package com.despensaisabel.pos.dao;

import com.despensaisabel.pos.model.ArcaConfig;
import com.despensaisabel.pos.model.ArcaPendingInvoice;
import com.despensaisabel.pos.model.ArcaToken;

import java.util.List;
import java.util.Optional;

public interface ArcaDao {

    ArcaConfig getConfig();

    void saveConfig(ArcaConfig config);

    Optional<ArcaToken> findToken(String serviceName, String ambiente);

    void saveToken(ArcaToken token);

    void clearTokenCache();

    void enqueuePendingInvoice(ArcaPendingInvoice pending);

    List<ArcaPendingInvoice> findPendingInvoices(boolean includeErrors);

    Optional<ArcaPendingInvoice> findPendingByVentaId(String ventaId);

    void updatePendingAttempt(String ventaId, String nuevoEstado, String ultimoError);

    void markPendingCompleted(String ventaId);

    int countPendingInvoices();
}
