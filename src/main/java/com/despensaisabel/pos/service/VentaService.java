package com.despensaisabel.pos.service;

import com.despensaisabel.pos.dao.VentaDao;
import com.despensaisabel.pos.model.ArcaInvoiceResult;
import com.despensaisabel.pos.model.PaymentEntry;
import com.despensaisabel.pos.model.SaleConfirmationRequest;
import com.despensaisabel.pos.model.SaleConfirmationResult;
import com.despensaisabel.pos.model.SalesFilter;
import com.despensaisabel.pos.model.Venta;
import com.despensaisabel.pos.model.VentaDetalle;
import com.despensaisabel.pos.service.arca.ArcaBillingService;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public class VentaService {

    private final VentaDao ventaDao;
    private final AuditService auditService;
    private final ArcaBillingService arcaBillingService;

    public VentaService(VentaDao ventaDao, AuditService auditService, ArcaBillingService arcaBillingService) {
        this.ventaDao = ventaDao;
        this.auditService = auditService;
        this.arcaBillingService = arcaBillingService;
    }

    public SaleConfirmationResult confirmSale(SaleConfirmationRequest request) {
        if (request == null || request.cartItems() == null || request.cartItems().isEmpty()) {
            throw new ServiceException("El carrito está vacío.");
        }
        if (request.payments() == null || request.payments().isEmpty()) {
            throw new ServiceException("Seleccioná al menos un método de pago.");
        }

        boolean usesCtaCte = request.payments().stream()
                .anyMatch(p -> "Cuenta Corriente".equals(p.metodoPago()) && p.monto().compareTo(BigDecimal.ZERO) > 0);
        if (usesCtaCte && (request.client() == null || request.client().getId() <= 0)) {
            throw new ServiceException("Debe seleccionar un cliente registrado para vender a cuenta corriente.");
        }

        BigDecimal sumPayments = request.payments().stream()
                .map(PaymentEntry::monto)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (sumPayments.subtract(request.total()).abs().compareTo(new BigDecimal("0.05")) > 0) {
            throw new ServiceException("La suma de los pagos debe coincidir con el total de la venta.");
        }

        return ventaDao.confirmSale(request);
    }

    public Optional<Venta> getVentaById(String ventaId) {
        return ventaDao.findById(ventaId);
    }

    public List<Venta> getVentas(SalesFilter filter) {
        return ventaDao.findVentas(filter);
    }

    public List<VentaDetalle> getVentaDetalles(String ventaId) {
        return ventaDao.findDetallesByVentaId(ventaId);
    }

    public List<PaymentEntry> getPagosByVentaId(String ventaId) {
        return ventaDao.findPagosByVentaId(ventaId);
    }

    public String cancelarVenta(Venta venta) {
        if (venta == null) {
            throw new ServiceException("Seleccioná una venta válida.");
        }
        if ("Cancelada".equals(venta.getEstado())) {
            throw new ServiceException("Esta venta ya está cancelada.");
        }

        String ncSummary = "";
        if (venta.hasCae() && !venta.isAnuladaConNc()) {
            ArcaInvoiceResult nc = arcaBillingService.emitNotaCreditoForVenta(venta);
            ncSummary = " | Nota de Crédito " + String.format("%04d-%08d", nc.ptoVta(), nc.cbteNro())
                    + " (CAE: " + nc.cae() + ")";
        }

        ventaDao.cancelarVenta(venta.getId());
        auditService.record("VENTA_CANCELADA", "Ventas",
                "Factura " + venta.getInvoiceNumber() + " | Total: $" + venta.getTotal()
                        + " | Cliente: " + venta.getCliente() + ncSummary);

        return ncSummary.isBlank()
                ? "Venta " + venta.getInvoiceNumber() + " cancelada."
                : "Venta anulada con Nota de Crédito ARCA" + ncSummary;
    }

    public void aceptarTransferencia(Venta venta) {
        if (venta == null) {
            throw new ServiceException("Seleccioná una venta válida.");
        }
        if (!"Pendiente".equals(venta.getEstado()) || !venta.getMetodoPago().contains("Transferencia")) {
            throw new ServiceException("Solo se pueden confirmar transferencias pendientes.");
        }
        ventaDao.aceptarTransferencia(venta.getId());
        auditService.record("TRANSFERENCIA_CONFIRMADA", "Ventas", "Factura " + venta.getInvoiceNumber());
    }

    public void eliminarVenta(Venta venta) {
        if (venta == null) {
            throw new ServiceException("Seleccioná una venta válida.");
        }
        if (!"Cancelada".equals(venta.getEstado())) {
            throw new ServiceException("Solo se pueden eliminar ventas que ya estén canceladas.");
        }
        if (venta.hasCae()) {
            throw new ServiceException("Las facturas aprobadas por ARCA no se pueden borrar físicamente (ya quedó anulada con Nota de Crédito).");
        }
        ventaDao.eliminarVenta(venta.getId());
        auditService.record("VENTA_ELIMINADA", "Ventas", "Factura " + venta.getInvoiceNumber() + " eliminada físicamente.");
    }
}
