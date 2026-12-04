package com.despensaisabel.pos.dao;

import com.despensaisabel.pos.model.CompraHistorial;
import com.despensaisabel.pos.model.CompraHistorialDetalle;
import com.despensaisabel.pos.model.Product;
import com.despensaisabel.pos.model.Proveedor;
import com.despensaisabel.pos.model.PurchaseCartItem;

import java.util.List;

public interface CompraDao {

    List<CompraHistorial> findHistorial();

    List<CompraHistorialDetalle> findDetallesByCompraId(String compraId);

    List<Product> findSuggestedProductsByProveedor(int proveedorId);

    String confirmPurchaseCart(List<PurchaseCartItem> cartItems, Proveedor proveedor, String metodoPago);
}
