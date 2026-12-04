package com.despensaisabel.pos.dao.sqlserver;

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
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class SqlServerCompraDao implements CompraDao {

    private final DatabaseConfig databaseConfig;

    public SqlServerCompraDao(DatabaseConfig databaseConfig) {
        this.databaseConfig = databaseConfig;
    }

    @Override
    public List<CompraHistorial> findHistorial() {
        String sql = """
                SELECT
                    c.Id,
                    c.Fecha,
                    c.Total,
                    c.ProveedorId,
                    c.ProveedorNombre,
                    c.MetodoPago,
                    ISNULL(
                        (SELECT STRING_AGG(CONCAT(d.ProductoNombre, N' x', CAST(d.Cantidad AS NVARCHAR(30))), N', ')
                         FROM dbo.ComprasDetalle d WHERE d.CompraId = c.Id),
                        N''
                    ) AS ProductosResumen
                FROM dbo.Compras c
                ORDER BY c.Fecha DESC;
                """;
        List<CompraHistorial> list = new ArrayList<>();
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                CompraHistorial item = new CompraHistorial();
                item.setId(rs.getString("Id"));
                Timestamp ts = rs.getTimestamp("Fecha");
                if (ts != null) {
                    item.setFecha(ts.toLocalDateTime());
                }
                item.setTotal(rs.getBigDecimal("Total"));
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
        String sql = """
                SELECT Id, CompraId, ProductoNombre, Cantidad, CostoUnitario, Subtotal
                FROM dbo.ComprasDetalle
                WHERE CompraId = ?;
                """;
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
                    d.setCantidad(rs.getBigDecimal("Cantidad"));
                    d.setCostoUnitario(rs.getBigDecimal("CostoUnitario"));
                    d.setSubtotal(rs.getBigDecimal("Subtotal"));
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
                SELECT TOP 15
                    p.Id,
                    p.Barcode,
                    p.InternalCode,
                    p.Name,
                    p.SalePrice,
                    p.CostPrice,
                    p.Stock,
                    p.MinStock,
                    p.CategoryId,
                    cat.Name AS CategoryName,
                    p.UnitType,
                    COUNT(cd.Id) AS VecesComprado,
                    MAX(c.Fecha) AS UltimaCompra
                FROM dbo.Compras c
                INNER JOIN dbo.ComprasDetalle cd ON cd.CompraId = c.Id
                INNER JOIN dbo.Products p
                    ON (cd.ProductoId IS NOT NULL AND p.Id = cd.ProductoId)
                    OR (cd.ProductoId IS NULL AND LOWER(p.Name) = LOWER(cd.ProductoNombre))
                INNER JOIN dbo.Categories cat ON cat.Id = p.CategoryId
                WHERE c.ProveedorId = ?
                GROUP BY
                    p.Id, p.Barcode, p.InternalCode, p.Name, p.SalePrice, p.CostPrice,
                    p.Stock, p.MinStock, p.CategoryId, cat.Name, p.UnitType
                ORDER BY VecesComprado DESC, UltimaCompra DESC;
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
                    p.setSalePrice(rs.getBigDecimal("SalePrice"));
                    p.setCostPrice(rs.getBigDecimal("CostPrice"));
                    p.setStock(rs.getBigDecimal("Stock"));
                    p.setMinStock(rs.getBigDecimal("MinStock"));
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
        BigDecimal total = cartItems.stream()
                .map(PurchaseCartItem::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Integer provId = (proveedor != null && proveedor.getId() > 0) ? proveedor.getId() : null;
        String provName = (proveedor != null && proveedor.getId() > 0) ? proveedor.getNombre() : "Sin proveedor";
        String finalMetodo = (metodoPago != null && !metodoPago.isBlank()) ? metodoPago.trim() : "Efectivo";

        String insertCompraSql = """
                INSERT INTO dbo.Compras (Id, Fecha, Total, ProveedorId, ProveedorNombre, MetodoPago)
                VALUES (?, ?, ?, ?, ?, ?);
                """;
        String insertDetailSql = """
                INSERT INTO dbo.ComprasDetalle (CompraId, ProductoId, ProductoNombre, Cantidad, CostoUnitario, Subtotal)
                VALUES (?, ?, ?, ?, ?, ?);
                """;
        String updateWithSalePriceSql = """
                UPDATE dbo.Products
                SET Stock = Stock + ?, CostPrice = ?, SalePrice = ?
                WHERE Id = ?;
                """;
        String updateCostOnlySql = """
                UPDATE dbo.Products
                SET Stock = Stock + ?, CostPrice = ?
                WHERE Id = ?;
                """;
        String insertCajaEgresoSql = """
                INSERT INTO dbo.CajaMovimientos (Tipo, Concepto, Monto, Usuario)
                VALUES (N'Egreso', ?, ?, N'Isabel');
                """;

        try (Connection conn = databaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(insertCompraSql)) {
                    ps.setString(1, compraId);
                    ps.setTimestamp(2, Timestamp.valueOf(LocalDateTime.now()));
                    ps.setBigDecimal(3, total);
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
                        ps.setBigDecimal(4, item.getQuantity());
                        ps.setBigDecimal(5, item.getCostPrice());
                        ps.setBigDecimal(6, item.getLineTotal());
                        ps.executeUpdate();
                    }

                    if (item.isModifySalePrice()) {
                        try (PreparedStatement ps = conn.prepareStatement(updateWithSalePriceSql)) {
                            ps.setBigDecimal(1, item.getQuantity());
                            ps.setBigDecimal(2, item.getCostPrice());
                            ps.setBigDecimal(3, item.getNewSalePrice());
                            ps.setInt(4, item.getProductId());
                            ps.executeUpdate();
                        }
                    } else {
                        try (PreparedStatement ps = conn.prepareStatement(updateCostOnlySql)) {
                            ps.setBigDecimal(1, item.getQuantity());
                            ps.setBigDecimal(2, item.getCostPrice());
                            ps.setInt(3, item.getProductId());
                            ps.executeUpdate();
                        }
                    }
                }

                // Si la compra se pagó en Efectivo, impacta directamente como egreso en la caja diaria.
                // Si se pagó con otro método, no toca la caja física y queda registrada para Métricas.
                if ("Efectivo".equalsIgnoreCase(finalMetodo) && total.compareTo(BigDecimal.ZERO) > 0) {
                    try (PreparedStatement ps = conn.prepareStatement(insertCajaEgresoSql)) {
                        ps.setString(1, "Compra mercadería (" + provName + ")");
                        ps.setBigDecimal(2, total);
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
