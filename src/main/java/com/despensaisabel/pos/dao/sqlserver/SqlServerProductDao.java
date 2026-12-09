package com.despensaisabel.pos.dao.sqlserver;

import com.despensaisabel.pos.config.DatabaseConfig;
import com.despensaisabel.pos.dao.DataAccessException;
import com.despensaisabel.pos.dao.ProductDao;
import com.despensaisabel.pos.model.Product;
import com.despensaisabel.pos.model.ProductImportResult;
import com.despensaisabel.pos.model.ProductImportRow;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SqlServerProductDao implements ProductDao {

    private final DatabaseConfig databaseConfig;

    public SqlServerProductDao(DatabaseConfig databaseConfig) {
        this.databaseConfig = databaseConfig;
    }

    @Override
    public List<Product> search(String searchText) {
        String search = searchText == null ? "" : searchText.trim();
        String term = "%" + search + "%";
        String sql = """
                SELECT
                    p.Id,
                    p.Barcode,
                    p.InternalCode,
                    p.Name,
                    p.SalePrice,
                    p.CostPrice,
                    p.Stock,
                    p.MinStock,
                    p.CategoryId,
                    c.Name AS CategoryName,
                    p.BrandId,
                    ISNULL(b.Name, N'') AS BrandName,
                    p.UnitType
                FROM dbo.Products p
                INNER JOIN dbo.Categories c ON c.Id = p.CategoryId
                LEFT JOIN dbo.Brands b ON b.Id = p.BrandId
                WHERE ? = N''
                   OR CAST(p.Id AS NVARCHAR(20)) LIKE ?
                   OR p.Name LIKE ?
                   OR p.Barcode LIKE ?
                   OR p.InternalCode LIKE ?
                   OR c.Name LIKE ?
                   OR ISNULL(b.Name, N'') LIKE ?
                ORDER BY p.Name;
                """;

        List<Product> results = new ArrayList<>();
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, search);
            ps.setString(2, term);
            ps.setString(3, term);
            ps.setString(4, term);
            ps.setString(5, term);
            ps.setString(6, term);
            ps.setString(7, term);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(mapProduct(rs));
                }
            }
            return results;
        } catch (SQLException ex) {
            throw new DataAccessException("Error al buscar productos: " + ex.getMessage(), ex);
        }
    }

    @Override
    public Optional<Product> findByCode(String code) {
        String trimmed = code == null ? "" : code.trim();
        String sql = """
                SELECT TOP 1
                    p.Id,
                    p.Barcode,
                    p.InternalCode,
                    p.Name,
                    p.SalePrice,
                    p.CostPrice,
                    p.Stock,
                    p.MinStock,
                    p.CategoryId,
                    c.Name AS CategoryName,
                    p.BrandId,
                    ISNULL(b.Name, N'') AS BrandName,
                    p.UnitType
                FROM dbo.Products p
                INNER JOIN dbo.Categories c ON c.Id = p.CategoryId
                LEFT JOIN dbo.Brands b ON b.Id = p.BrandId
                WHERE CAST(p.Id AS NVARCHAR(20)) = ?
                   OR LOWER(p.Barcode) = LOWER(?)
                   OR LOWER(p.InternalCode) = LOWER(?);
                """;

        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, trimmed);
            ps.setString(2, trimmed);
            ps.setString(3, trimmed);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapProduct(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Error al buscar producto por código: " + ex.getMessage(), ex);
        }
    }

    @Override
    public String getNextInternalCode() {
        String sql = "SELECT InternalCode, Id FROM dbo.Products;";
        int maxNum = 0;
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int idVal = rs.getInt("Id");
                if (idVal > maxNum) {
                    maxNum = idVal;
                }
                String code = rs.getString("InternalCode");
                if (code != null) {
                    String trimmed = code.trim();
                    if (trimmed.matches("\\d{1,8}")) {
                        int parsed = Integer.parseInt(trimmed);
                        if (parsed > maxNum) {
                            maxNum = parsed;
                        }
                    }
                }
            }
            return String.format("%04d", maxNum + 1);
        } catch (SQLException ex) {
            return "0001";
        }
    }

    @Override
    public void save(Product product) {
        if (product.getId() == 0) {
            String insertSql = """
                    INSERT INTO dbo.Products (Barcode, InternalCode, Name, SalePrice, CostPrice, Stock, MinStock, CategoryId, BrandId, UnitType)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?);
                    """;
            try (Connection conn = databaseConfig.getConnection();
                 PreparedStatement ps = conn.prepareStatement(insertSql)) {
                ps.setString(1, product.getBarcode());
                ps.setString(2, product.getInternalCode());
                ps.setString(3, product.getName());
                ps.setBigDecimal(4, product.getSalePrice());
                ps.setBigDecimal(5, product.getCostPrice());
                ps.setBigDecimal(6, product.getStock());
                ps.setBigDecimal(7, product.getMinStock());
                ps.setInt(8, product.getCategoryId());
                if (product.getBrandId() != null) {
                    ps.setInt(9, product.getBrandId());
                } else {
                    ps.setNull(9, Types.INTEGER);
                }
                ps.setString(10, product.getUnitType());
                ps.executeUpdate();
            } catch (SQLException ex) {
                throw new DataAccessException("Error al crear el producto: " + ex.getMessage(), ex);
            }
            return;
        }

        String updateSql = """
                UPDATE dbo.Products
                SET Barcode = ?,
                    InternalCode = ?,
                    Name = ?,
                    SalePrice = ?,
                    CostPrice = ?,
                    Stock = ?,
                    MinStock = ?,
                    CategoryId = ?,
                    BrandId = ?,
                    UnitType = ?
                WHERE Id = ?;
                """;
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(updateSql)) {
            ps.setString(1, product.getBarcode());
            ps.setString(2, product.getInternalCode());
            ps.setString(3, product.getName());
            ps.setBigDecimal(4, product.getSalePrice());
            ps.setBigDecimal(5, product.getCostPrice());
            ps.setBigDecimal(6, product.getStock());
            ps.setBigDecimal(7, product.getMinStock());
            ps.setInt(8, product.getCategoryId());
            if (product.getBrandId() != null) {
                ps.setInt(9, product.getBrandId());
            } else {
                ps.setNull(9, Types.INTEGER);
            }
            ps.setString(10, product.getUnitType());
            ps.setInt(11, product.getId());
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessException("Error al actualizar el producto: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void deleteById(int productId) {
        String sql = "DELETE FROM dbo.Products WHERE Id = ?;";
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessException("Error al eliminar el producto: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void addStock(int productId, BigDecimal quantity) {
        String sql = "UPDATE dbo.Products SET Stock = Stock + ? WHERE Id = ?;";
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, quantity);
            ps.setInt(2, productId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessException("Error al sumar stock: " + ex.getMessage(), ex);
        }
    }

    @Override
    public ProductImportResult importProducts(List<ProductImportRow> rows) {
        String findByBarcodeOrName = "SELECT TOP 1 Id FROM dbo.Products WHERE LOWER(Barcode) = LOWER(?) OR LOWER(Name) = LOWER(?);";
        String findByName = "SELECT TOP 1 Id FROM dbo.Products WHERE LOWER(Name) = LOWER(?);";
        String findCategory = "SELECT Id FROM dbo.Categories WHERE LOWER(Name) = LOWER(?);";
        String insertCategory = "INSERT INTO dbo.Categories (Name) OUTPUT INSERTED.Id VALUES (?);";
        String updateProduct = """
                UPDATE dbo.Products
                SET Barcode = ?, Name = ?, SalePrice = ?, CostPrice = ?, CategoryId = ?
                WHERE Id = ?;
                """;
        String insertProduct = """
                INSERT INTO dbo.Products (Barcode, InternalCode, Name, SalePrice, CostPrice, Stock, CategoryId, UnitType)
                VALUES (?, ?, ?, ?, ?, 0, ?, N'Unidad');
                """;

        int importedProducts = 0;
        int skippedProducts = 0;
        int createdCategories = 0;

        try (Connection conn = databaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                for (ProductImportRow row : rows) {
                    Integer existingId = findExistingProductId(conn, row, findByBarcodeOrName, findByName);
                    int categoryId = findCategoryId(conn, row.categoryName().trim(), findCategory);
                    if (categoryId == -1) {
                        categoryId = insertCategory(conn, row.categoryName().trim(), insertCategory);
                        createdCategories++;
                    }

                    if (existingId != null) {
                        try (PreparedStatement ps = conn.prepareStatement(updateProduct)) {
                            ps.setString(1, row.barcode() == null ? "" : row.barcode());
                            ps.setString(2, row.name());
                            ps.setBigDecimal(3, row.salePrice());
                            ps.setBigDecimal(4, row.costPrice());
                            ps.setInt(5, categoryId);
                            ps.setInt(6, existingId);
                            ps.executeUpdate();
                        }
                        importedProducts++;
                    } else {
                        try (PreparedStatement ps = conn.prepareStatement(insertProduct)) {
                            ps.setString(1, row.barcode() == null ? "" : row.barcode());
                            ps.setString(2, String.valueOf(row.id()));
                            ps.setString(3, row.name());
                            ps.setBigDecimal(4, row.salePrice());
                            ps.setBigDecimal(5, row.costPrice());
                            ps.setInt(6, categoryId);
                            ps.executeUpdate();
                        }
                        importedProducts++;
                    }
                }
                conn.commit();
                return new ProductImportResult(importedProducts, skippedProducts, createdCategories, 0);
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Error al importar productos: " + ex.getMessage(), ex);
        }
    }

    @Override
    public int countForBulkAdjust(Integer categoryId, Integer brandId) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM dbo.Products WHERE 1 = 1");
        List<Integer> params = new ArrayList<>();
        if (categoryId != null) {
            sql.append(" AND CategoryId = ?");
            params.add(categoryId);
        }
        if (brandId != null) {
            sql.append(" AND BrandId = ?");
            params.add(brandId);
        }
        sql.append(";");
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setInt(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException ex) {
            return 0;
        }
    }

    @Override
    public int bulkAdjustPrices(Integer categoryId, Integer brandId, BigDecimal percent, int roundingStep, String motivo) {
        StringBuilder selectSql = new StringBuilder("SELECT Id, Name, SalePrice FROM dbo.Products WHERE 1 = 1");
        List<Integer> params = new ArrayList<>();
        if (categoryId != null) {
            selectSql.append(" AND CategoryId = ?");
            params.add(categoryId);
        }
        if (brandId != null) {
            selectSql.append(" AND BrandId = ?");
            params.add(brandId);
        }
        selectSql.append(";");
        String updateSql = "UPDATE dbo.Products SET SalePrice = ? WHERE Id = ?;";
        String historySql = """
                INSERT INTO dbo.PriceHistory (ProductId, ProductoNombre, OldSalePrice, NewSalePrice, ChangePercent, Motivo)
                VALUES (?, ?, ?, ?, ?, ?);
                """;

        BigDecimal factor = BigDecimal.ONE.add(percent.divide(new BigDecimal("100"), 6, RoundingMode.HALF_UP));
        int updated = 0;

        try (Connection conn = databaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                List<Product> targets = new ArrayList<>();
                try (PreparedStatement ps = conn.prepareStatement(selectSql.toString())) {
                    for (int i = 0; i < params.size(); i++) {
                        ps.setInt(i + 1, params.get(i));
                    }
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            Product p = new Product();
                            p.setId(rs.getInt("Id"));
                            p.setName(rs.getString("Name"));
                            p.setSalePrice(rs.getBigDecimal("SalePrice"));
                            targets.add(p);
                        }
                    }
                }

                try (PreparedStatement upPs = conn.prepareStatement(updateSql);
                     PreparedStatement histPs = conn.prepareStatement(historySql)) {
                    for (Product p : targets) {
                        BigDecimal oldPrice = p.getSalePrice();
                        BigDecimal rawNew = oldPrice.multiply(factor);
                        if (rawNew.compareTo(BigDecimal.ZERO) < 0) {
                            rawNew = BigDecimal.ZERO;
                        }
                        BigDecimal newPrice = applyRounding(rawNew, roundingStep);

                        upPs.setBigDecimal(1, newPrice);
                        upPs.setInt(2, p.getId());
                        upPs.addBatch();

                        histPs.setInt(1, p.getId());
                        histPs.setString(2, p.getName());
                        histPs.setBigDecimal(3, oldPrice);
                        histPs.setBigDecimal(4, newPrice);
                        histPs.setBigDecimal(5, percent);
                        histPs.setString(6, motivo != null ? motivo : "");
                        histPs.addBatch();
                        updated++;
                    }
                    upPs.executeBatch();
                    histPs.executeBatch();
                }

                conn.commit();
                return updated;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Error en ajuste masivo de precios: " + ex.getMessage(), ex);
        }
    }

    private BigDecimal applyRounding(BigDecimal amount, int roundingStep) {
        if (roundingStep <= 1) {
            return amount.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal step = BigDecimal.valueOf(roundingStep);
        BigDecimal divided = amount.divide(step, 0, RoundingMode.HALF_UP);
        return divided.multiply(step).setScale(2, RoundingMode.HALF_UP);
    }

    private Integer findExistingProductId(
            Connection conn,
            ProductImportRow row,
            String findByBarcodeOrName,
            String findByName) throws SQLException {
        if (row.barcode() != null && !row.barcode().isBlank()) {
            try (PreparedStatement ps = conn.prepareStatement(findByBarcodeOrName)) {
                ps.setString(1, row.barcode());
                ps.setString(2, row.name());
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? rs.getInt(1) : null;
                }
            }
        }
        try (PreparedStatement ps = conn.prepareStatement(findByName)) {
            ps.setString(1, row.name());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : null;
            }
        }
    }

    private int findCategoryId(Connection conn, String categoryName, String sql) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, categoryName);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : -1;
            }
        }
    }

    private int insertCategory(Connection conn, String categoryName, String sql) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, categoryName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        throw new SQLException("No se pudo crear la categoría durante la importación.");
    }

    private Product mapProduct(ResultSet rs) throws SQLException {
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
        int bid = rs.getInt("BrandId");
        p.setBrandId(rs.wasNull() ? null : bid);
        p.setBrandName(rs.getString("BrandName"));
        p.setUnitType(rs.getString("UnitType"));
        return p;
    }
}
