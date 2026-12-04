package com.despensaisabel.pos.dao;

import com.despensaisabel.pos.model.PagoCuentaCorriente;
import com.despensaisabel.pos.model.PaymentEntry;
import com.despensaisabel.pos.model.SaleConfirmationRequest;
import com.despensaisabel.pos.model.SaleConfirmationResult;
import com.despensaisabel.pos.model.SalesFilter;
import com.despensaisabel.pos.model.Venta;
import com.despensaisabel.pos.model.VentaDetalle;

import java.math.BigDecimal;
import java.util.List;

public interface VentaDao {

    SaleConfirmationResult confirmSale(SaleConfirmationRequest request);

    void cancelarVenta(String ventaId);

    void eliminarVenta(String ventaId);

    void aceptarTransferencia(String ventaId);

    void registrarPagoCuentaCorriente(String ventaId, int clientId, BigDecimal monto, String metodoPago, String observaciones);

    List<PagoCuentaCorriente> findPagosCuentaCorriente(int clientId);

    List<VentaDetalle> findDetallesByVentaId(String ventaId);

    List<PaymentEntry> findPagosByVentaId(String ventaId);

    List<Venta> findPendingDebtsByClientId(int clientId);

    boolean hasPendingSales(int clientId);

    List<Venta> findVentas(SalesFilter filter);
}
