package com.despensaisabel.pos.dao.sqlite;

import com.despensaisabel.pos.config.DatabaseConfig;
import com.despensaisabel.pos.dao.CompraDao;
import com.despensaisabel.pos.dao.DataAccessException;
import com.despensaisabel.pos.model.CompraHistorial;
import com.despensaisabel.pos.model.CompraHistorialDetalle;
import com.despensaisabel.pos.model.Product;
import com.despensaisabel.pos.model.Proveedor;
import com.despensaisabel.pos.model.PurchaseCartItem;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class SqliteCompraDao implements CompraDao {

    private final DatabaseConfig databaseConfig;

    public SqliteCompraDao(DatabaseConfig databaseConfig) {
        this.databaseConfig = databaseConfig;
    }

    @Override
    public List<CompraHistorial> findHistorial() {
        String sql = """
                SELECT
                    c.Id, c.Fecha, c.Total, c.ProveedorId, c.ProveedorNombre, c.MetodoPago,
                    COALESCE(
                        (SELECT GROUP_CONCAT(d.ProductoNombre || ' x' || d.Cantidad, ', ')
                         FROM ComprasDetalle d WHERE d.CompraId = c.Id),
                        ''
                    ) AS ProductosResumen
                FROM Compras c
                ORDER BY c.Fecha DESC;
                """;
        List<CompraHistorial> list = new ArrayList<>();
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                CompraHistorial item = new CompraHistorial();
                item.setId(rs.getString("Id"));
                item.setFecha(SqliteDateUtil.parseDateTime(rs.getString("Fecha")));
                item.setTotal(SqliteDateUtil.getDecimal(rs, "Total"));
                int pid = rs.getInt("ProveedorId");
                item.setProveedorId(rs.wasNull() ? null : pid);
                item.setProveedorNombre(rs.getString("ProveedorNombre"));
                item.setMetodoPago(rs.getString("MetodoPago"));
                item.setProductosResumen(rs.getString("ProductosResumen"));
                list.add(item);
            }
            return list;
        } catch (SQLException ex) {
            throw new DataAccessException("Error al obtener historial de compras: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<CompraHistorialDetalle> findDetallesByCompraId(String compraId) {
        String sql = "SELECT Id, CompraId, ProductoNombre, Cantidad, CostoUnitario, Subtotal FROM ComprasDetalle WHERE CompraId = ?;";
        List<CompraHistorialDetalle> list = new ArrayList<>();
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, compraId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    CompraHistorialDetalle d = new CompraHistorialDetalle();
                    d.setId(rs.getInt("Id"));
                    d.setCompraId(rs.getString("CompraId"));
                    d.setProductoNombre(rs.getString("ProductoNombre"));
                    d.setCantidad(SqliteDateUtil.getDecimalQty(rs, "Cantidad"));
                    d.setCostoUnitario(SqliteDateUtil.getDecimal(rs, "CostoUnitario"));
                    d.setSubtotal(SqliteDateUtil.getDecimal(rs, "Subtotal"));
                    list.add(d);
                }
            }
            return list;
        } catch (SQLException ex) {
            throw new DataAccessException("Error al obtener detalle de compra: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<Product> findSuggestedProductsByProveedor(int proveedorId) {
        String sql = """
                SELECT
                    p.Id, p.Barcode, p.InternalCode, p.Name, p.SalePrice, p.CostPrice,
                    p.Stock, p.MinStock, p.CategoryId, cat.Name AS CategoryName, p.UnitType,
                    COUNT(cd.Id) AS VecesComprado,
                    MAX(c.Fecha) AS UltimaCompra
                FROM Compras c
                INNER JOIN ComprasDetalle cd ON cd.CompraId = c.Id
                INNER JOIN Products p
                    ON (cd.ProductoId IS NOT NULL AND p.Id = cd.ProductoId)
                    OR (cd.ProductoId IS NULL AND LOWER(p.Name) = LOWER(cd.ProductoNombre))
                INNER JOIN Categories cat ON cat.Id = p.CategoryId
                WHERE c.ProveedorId = ?
                GROUP BY p.Id
                ORDER BY VecesComprado DESC, UltimaCompra DESC
                LIMIT 15;
                """;
        List<Product> list = new ArrayList<>();
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, proveedorId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Product p = new Product();
                    p.setId(rs.getInt("Id"));
                    p.setBarcode(rs.getString("Barcode"));
                    p.setInternalCode(rs.getString("InternalCode"));
                    p.setName(rs.getString("Name"));
                    p.setSalePrice(SqliteDateUtil.getDecimal(rs, "SalePrice"));
                    p.setCostPrice(SqliteDateUtil.getDecimal(rs, "CostPrice"));
                    p.setStock(SqliteDateUtil.getDecimalQty(rs, "Stock"));
                    p.setMinStock(SqliteDateUtil.getDecimalQty(rs, "MinStock"));
                    p.setCategoryId(rs.getInt("CategoryId"));
                    p.setCategoryName(rs.getString("CategoryName"));
                    p.setUnitType(rs.getString("UnitType"));
                    list.add(p);
                }
            }
            return list;
        } catch (SQLException ex) {
            throw new DataAccessException("Error al obtener productos sugeridos del proveedor: " + ex.getMessage(), ex);
        }
    }

    @Override
    public String confirmPurchaseCart(List<PurchaseCartItem> cartItems, Proveedor proveedor, String metodoPago) {
        String compraId = UUID.randomUUID().toString();
        String nowStr = SqliteDateUtil.formatDateTime(LocalDateTime.now());
        BigDecimal total = cartItems.stream()
                .map(PurchaseCartItem::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Integer provId = (proveedor != null && proveedor.getId() > 0) ? proveedor.getId() : null;
        String provName = (proveedor != null && proveedor.getId() > 0) ? proveedor.getNombre() : "Sin proveedor";
        String finalMetodo = (metodoPago != null && !metodoPago.isBlank()) ? metodoPago.trim() : "Efectivo";

        String insertCompraSql = "INSERT INTO Compras (Id, Fecha, Total, ProveedorId, ProveedorNombre, MetodoPago) VALUES (?, ?, ?, ?, ?, ?);";
        String insertDetailSql = "INSERT INTO ComprasDetalle (CompraId, ProductoId, ProductoNombre, Cantidad, CostoUnitario, Subtotal) VALUES (?, ?, ?, ?, ?, ?);";
        String updateWithSalePriceSql = "UPDATE Products SET Stock = Stock + ?, CostPrice = ?, SalePrice = ? WHERE Id = ?;";
        String updateCostOnlySql = "UPDATE Products SET Stock = Stock + ?, CostPrice = ? WHERE Id = ?;";
        String insertCajaEgresoSql = "INSERT INTO CajaMovimientos (Fecha, Tipo, Concepto, Monto, Usuario) VALUES (?, 'Egreso', ?, ?, 'Isabel');";

        try (Connection conn = databaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(insertCompraSql)) {
                    ps.setString(1, compraId);
                    ps.setString(2, nowStr);
                    ps.setDouble(3, total.doubleValue());
                    if (provId != null) {
                        ps.setInt(4, provId);
                    } else {
                        ps.setNull(4, Types.INTEGER);
                    }
                    ps.setString(5, provName);
                    ps.setString(6, finalMetodo);
                    ps.executeUpdate();
                }

                for (PurchaseCartItem item : cartItems) {
                    try (PreparedStatement ps = conn.prepareStatement(insertDetailSql)) {
                        ps.setString(1, compraId);
                        ps.setInt(2, item.getProductId());
                        ps.setString(3, item.getName());
                        ps.setDouble(4, item.getQuantity().doubleValue());
                        ps.setDouble(5, item.getCostPrice().doubleValue());
                        ps.setDouble(6, item.getLineTotal().doubleValue());
                        ps.executeUpdate();
                    }

                    if (item.isModifySalePrice()) {
                        try (PreparedStatement ps = conn.prepareStatement(updateWithSalePriceSql)) {
                            ps.setDouble(1, item.getQuantity().doubleValue());
                            ps.setDouble(2, item.getCostPrice().doubleValue());
                            ps.setDouble(3, item.getNewSalePrice().doubleValue());
                            ps.setInt(4, item.getProductId());
                            ps.executeUpdate();
                        }
                    } else {
                        try (PreparedStatement ps = conn.prepareStatement(updateCostOnlySql)) {
                            ps.setDouble(1, item.getQuantity().doubleValue());
                            ps.setDouble(2, item.getCostPrice().doubleValue());
                            ps.setInt(3, item.getProductId());
                            ps.executeUpdate();
                        }
                    }
                }

                if ("Efectivo".equalsIgnoreCase(finalMetodo) && total.compareTo(BigDecimal.ZERO) > 0) {
                    try (PreparedStatement ps = conn.prepareStatement(insertCajaEgresoSql)) {
                        ps.setString(1, nowStr);
                        ps.setString(2, "Compra mercadería (" + provName + ")");
                        ps.setDouble(3, total.doubleValue());
                        ps.executeUpdate();
                    }
                }

                conn.commit();
                return compraId;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Error al confirmar compra: " + ex.getMessage(), ex);
        }
    }
}
