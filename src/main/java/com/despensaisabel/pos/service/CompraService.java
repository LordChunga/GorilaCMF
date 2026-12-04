package com.despensaisabel.pos.service;

import com.despensaisabel.pos.dao.CompraDao;
import com.despensaisabel.pos.model.CompraHistorial;
import com.despensaisabel.pos.model.CompraHistorialDetalle;
import com.despensaisabel.pos.model.Product;
import com.despensaisabel.pos.model.Proveedor;
import com.despensaisabel.pos.model.PurchaseCartItem;

import java.util.List;

public class CompraService {

    private final CompraDao compraDao;
    private final AuditService auditService;

    public CompraService(CompraDao compraDao, AuditService auditService) {
        this.compraDao = compraDao;
        this.auditService = auditService;
    }

    public List<CompraHistorial> getHistorialCompras() {
        return compraDao.findHistorial();
    }

    public List<CompraHistorialDetalle> getDetalles(String compraId) {
        return compraDao.findDetallesByCompraId(compraId);
    }

    public List<Product> getSuggestedProductsByProveedor(int proveedorId) {
        if (proveedorId <= 0) {
            return List.of();
        }
        return compraDao.findSuggestedProductsByProveedor(proveedorId);
    }

    public String confirmPurchase(List<PurchaseCartItem> items, Proveedor proveedor, String metodoPago) {
        if (items == null || items.isEmpty()) {
            throw new ServiceException("Agregá al menos un producto al carrito de compra.");
        }
        String finalMetodo = (metodoPago == null || metodoPago.isBlank()) ? "Efectivo" : metodoPago.trim();
        String id = compraDao.confirmPurchaseCart(items, proveedor, finalMetodo);
        String provName = (proveedor != null && proveedor.getId() > 0) ? proveedor.getNombre() : "Sin proveedor";
        String impacto = "Efectivo".equalsIgnoreCase(finalMetodo) ? "Egreso en Caja" : "Solo Métricas";
        auditService.record("COMPRA_REGISTRADA", "Compras",
                "Proveedor: " + provName + " | Pago: " + finalMetodo + " (" + impacto + ") | Ítems: " + items.size());
        return id;
    }
}
