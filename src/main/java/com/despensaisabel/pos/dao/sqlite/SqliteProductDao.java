package com.despensaisabel.pos.dao.sqlite;

import com.despensaisabel.pos.config.DatabaseConfig;
import com.despensaisabel.pos.dao.DataAccessException;
import com.despensaisabel.pos.dao.ProductDao;
import com.despensaisabel.pos.model.Product;
import com.despensaisabel.pos.model.ProductImportResult;
import com.despensaisabel.pos.model.ProductImportRow;
import com.despensaisabel.pos.model.PromoItem;
import com.despensaisabel.pos.model.PromoPriceSummary;
import com.despensaisabel.pos.model.PromoPricingMode;
import com.despensaisabel.pos.service.PromoPricingCalculator;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SqliteProductDao implements ProductDao {

    private final DatabaseConfig databaseConfig;

    public SqliteProductDao(DatabaseConfig databaseConfig) {
        this.databaseConfig = databaseConfig;
    }

    @Override
    public List<Product> search(String searchText) {
        String search = searchText == null ? "" : searchText.trim();
        String term = "%" + search + "%";
        String sql = """
                SELECT
                    p.Id, p.Barcode, p.Name, p.SalePrice, p.CostPrice,
                    p.Stock, p.MinStock, p.CategoryId, c.Name AS CategoryName,
                    p.BrandId, COALESCE(b.Name, '') AS BrandName, p.UnitType,
                    p.IsPromo, p.PromoPricingMode, p.PromoDiscountPercent, p.PromoRoundingStep
                FROM Products p
                INNER JOIN Categories c ON c.Id = p.CategoryId
                LEFT JOIN Brands b ON b.Id = p.BrandId
                WHERE ? = ''
                   OR CAST(p.Id AS TEXT) LIKE ?
                   OR p.Name LIKE ?
                   OR p.Barcode LIKE ?
                   OR c.Name LIKE ?
                   OR COALESCE(b.Name, '') LIKE ?
                ORDER BY p.IsPromo DESC, p.Name COLLATE NOCASE;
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
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(mapProduct(rs));
                }
            }
            hydratePromos(conn, results);
            return results;
        } catch (SQLException ex) {
            throw new DataAccessException("Error al buscar productos: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<Product> findNonPromoProducts(String searchText) {
        String search = searchText == null ? "" : searchText.trim();
        String term = "%" + search + "%";
        String sql = """
                SELECT
                    p.Id, p.Barcode, p.Name, p.SalePrice, p.CostPrice,
                    p.Stock, p.MinStock, p.CategoryId, c.Name AS CategoryName,
                    p.BrandId, COALESCE(b.Name, '') AS BrandName, p.UnitType,
                    p.IsPromo, p.PromoPricingMode, p.PromoDiscountPercent, p.PromoRoundingStep
                FROM Products p
                INNER JOIN Categories c ON c.Id = p.CategoryId
                LEFT JOIN Brands b ON b.Id = p.BrandId
                WHERE p.IsPromo = 0
                  AND (? = ''
                   OR CAST(p.Id AS TEXT) LIKE ?
                   OR p.Name LIKE ?
                   OR p.Barcode LIKE ?
                   OR c.Name LIKE ?
                   OR COALESCE(b.Name, '') LIKE ?)
                ORDER BY p.Name COLLATE NOCASE;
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
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(mapProduct(rs));
                }
            }
            return results;
        } catch (SQLException ex) {
            throw new DataAccessException("Error al listar productos simples: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<PromoItem> findPromoItems(int promoProductId) {
        try (Connection conn = databaseConfig.getConnection()) {
            return loadPromoItems(conn, promoProductId);
        } catch (SQLException ex) {
            throw new DataAccessException("Error al cargar componentes de la promoción: " + ex.getMessage(), ex);
        }
    }

    @Override
    public Optional<Product> findByCode(String code) {
        String trimmed = code == null ? "" : code.trim();
        String sql = """
                SELECT
                    p.Id, p.Barcode, p.Name, p.SalePrice, p.CostPrice,
                    p.Stock, p.MinStock, p.CategoryId, c.Name AS CategoryName,
                    p.BrandId, COALESCE(b.Name, '') AS BrandName, p.UnitType,
                    p.IsPromo, p.PromoPricingMode, p.PromoDiscountPercent, p.PromoRoundingStep
                FROM Products p
                INNER JOIN Categories c ON c.Id = p.CategoryId
                LEFT JOIN Brands b ON b.Id = p.BrandId
                WHERE CAST(p.Id AS TEXT) = ?
                   OR p.Barcode = ? COLLATE NOCASE
                LIMIT 1;
                """;
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, trimmed);
            ps.setString(2, trimmed);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Product found = mapProduct(rs);
                    if (found.isPromo()) {
                        hydratePromos(conn, List.of(found));
                    }
                    return Optional.of(found);
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Error al buscar producto por código: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void save(Product product) {
        try (Connection conn = databaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int productId = product.getId();
                if (productId == 0) {
                    String insertSql = """
                            INSERT INTO Products (
                                Barcode, Name, SalePrice, CostPrice, Stock, MinStock,
                                CategoryId, BrandId, UnitType, IsPromo, PromoPricingMode,
                                PromoDiscountPercent, PromoRoundingStep
                            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?);
                            """;
                    try (PreparedStatement ps = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                        ps.setString(1, product.getBarcode());
                        ps.setString(2, product.getName());
                        ps.setDouble(3, product.getSalePrice().doubleValue());
                        ps.setDouble(4, product.getCostPrice().doubleValue());
                        ps.setDouble(5, product.getStock().doubleValue());
                        ps.setDouble(6, product.getMinStock().doubleValue());
                        ps.setInt(7, product.getCategoryId());
                        if (product.getBrandId() != null) {
                            ps.setInt(8, product.getBrandId());
                        } else {
                            ps.setNull(8, Types.INTEGER);
                        }
                        ps.setString(9, product.getUnitType());
                        ps.setInt(10, product.isPromo() ? 1 : 0);
                        ps.setString(11, product.getPromoPricingMode().getCode());
                        ps.setDouble(12, product.getPromoDiscountPercent().doubleValue());
                        ps.setInt(13, product.getPromoRoundingStep());
                        ps.executeUpdate();
                        try (ResultSet keys = ps.getGeneratedKeys()) {
                            if (keys.next()) {
                                productId = keys.getInt(1);
                                product.setId(productId);
                            }
                        }
                    }
                } else {
                    String updateSql = """
                            UPDATE Products
                            SET Barcode = ?, Name = ?, SalePrice = ?, CostPrice = ?,
                                Stock = ?, MinStock = ?, CategoryId = ?, BrandId = ?, UnitType = ?,
                                IsPromo = ?, PromoPricingMode = ?, PromoDiscountPercent = ?, PromoRoundingStep = ?
                            WHERE Id = ?;
                            """;
                    try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                        ps.setString(1, product.getBarcode());
                        ps.setString(2, product.getName());
                        ps.setDouble(3, product.getSalePrice().doubleValue());
                        ps.setDouble(4, product.getCostPrice().doubleValue());
                        ps.setDouble(5, product.getStock().doubleValue());
                        ps.setDouble(6, product.getMinStock().doubleValue());
                        ps.setInt(7, product.getCategoryId());
                        if (product.getBrandId() != null) {
                            ps.setInt(8, product.getBrandId());
                        } else {
                            ps.setNull(8, Types.INTEGER);
                        }
                        ps.setString(9, product.getUnitType());
                        ps.setInt(10, product.isPromo() ? 1 : 0);
                        ps.setString(11, product.getPromoPricingMode().getCode());
                        ps.setDouble(12, product.getPromoDiscountPercent().doubleValue());
                        ps.setInt(13, product.getPromoRoundingStep());
                        ps.setInt(14, productId);
                        ps.executeUpdate();
                    }
                }

                if (product.isPromo() && productId > 0) {
                    try (PreparedStatement delPs = conn.prepareStatement("DELETE FROM ProductPromoItems WHERE PromoProductId = ?;")) {
                        delPs.setInt(1, productId);
                        delPs.executeUpdate();
                    }
                    String insertItemSql = "INSERT INTO ProductPromoItems (PromoProductId, ComponentProductId, Quantity) VALUES (?, ?, ?);";
                    try (PreparedStatement itemPs = conn.prepareStatement(insertItemSql)) {
                        for (PromoItem item : product.getPromoItems()) {
                            itemPs.setInt(1, productId);
                            itemPs.setInt(2, item.getComponentProductId());
                            itemPs.setDouble(3, item.getQuantity().doubleValue());
                            itemPs.addBatch();
                        }
                        itemPs.executeBatch();
                    }
                }

                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Error al guardar el producto: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void deleteById(int productId) {
        String checkUsedInPromoSql = """
                SELECT p.Name
                FROM ProductPromoItems pi
                INNER JOIN Products p ON p.Id = pi.PromoProductId
                WHERE pi.ComponentProductId = ?
                LIMIT 1;
                """;
        String deletePromoItemsSql = "DELETE FROM ProductPromoItems WHERE PromoProductId = ?;";
        String deleteProductSql = "DELETE FROM Products WHERE Id = ?;";
        try (Connection conn = databaseConfig.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(checkUsedInPromoSql)) {
                ps.setInt(1, productId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        throw new DataAccessException(
                                "No se puede eliminar este producto porque forma parte de la promoción '" + rs.getString(1) + "'.", null);
                    }
                }
            }
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(deletePromoItemsSql)) {
                    ps.setInt(1, productId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(deleteProductSql)) {
                    ps.setInt(1, productId);
                    ps.executeUpdate();
                }
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            }
        } catch (DataAccessException ex) {
            throw ex;
        } catch (SQLException ex) {
            throw new DataAccessException("Error al eliminar el producto: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void addStock(int productId, BigDecimal quantity) {
        String sql = "UPDATE Products SET Stock = Stock + ? WHERE Id = ?;";
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDouble(1, quantity.doubleValue());
            ps.setInt(2, productId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessException("Error al sumar stock: " + ex.getMessage(), ex);
        }
    }

    @Override
    public ProductImportResult importProducts(List<ProductImportRow> rows) {
        String findByBarcodeOrName = "SELECT Id FROM Products WHERE Barcode = ? COLLATE NOCASE OR Name = ? COLLATE NOCASE LIMIT 1;";
        String findByName = "SELECT Id FROM Products WHERE Name = ? COLLATE NOCASE LIMIT 1;";
        String findCategory = "SELECT Id FROM Categories WHERE Name = ? COLLATE NOCASE LIMIT 1;";
        String insertCategory = "INSERT INTO Categories (Name) VALUES (?);";
        String updateProduct = "UPDATE Products SET Barcode = ?, Name = ?, SalePrice = ?, CostPrice = ?, CategoryId = ? WHERE Id = ?;";
        String insertProduct = """
                INSERT INTO Products (Barcode, Name, SalePrice, CostPrice, Stock, CategoryId, UnitType)
                VALUES (?, ?, ?, ?, 0, ?, 'Unidad');
                """;

        int importedProducts = 0;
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
                            ps.setDouble(3, row.salePrice().doubleValue());
                            ps.setDouble(4, row.costPrice().doubleValue());
                            ps.setInt(5, categoryId);
                            ps.setInt(6, existingId);
                            ps.executeUpdate();
                        }
                    } else {
                        try (PreparedStatement ps = conn.prepareStatement(insertProduct)) {
                            ps.setString(1, row.barcode() == null ? "" : row.barcode());
                            ps.setString(2, row.name());
                            ps.setDouble(3, row.salePrice().doubleValue());
                            ps.setDouble(4, row.costPrice().doubleValue());
                            ps.setInt(5, categoryId);
                            ps.executeUpdate();
                        }
                    }
                    importedProducts++;
                }
                conn.commit();
                return new ProductImportResult(importedProducts, 0, createdCategories, 0);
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
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM Products WHERE IsPromo = 0");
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
        StringBuilder selectSql = new StringBuilder("SELECT Id, Name, SalePrice FROM Products WHERE IsPromo = 0");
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
        String updateSql = "UPDATE Products SET SalePrice = ? WHERE Id = ?;";
        String historySql = """
                INSERT INTO PriceHistory (ProductId, ProductoNombre, OldSalePrice, NewSalePrice, ChangePercent, Motivo)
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
                            p.setSalePrice(SqliteDateUtil.getDecimal(rs, "SalePrice"));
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

                        upPs.setDouble(1, newPrice.doubleValue());
                        upPs.setInt(2, p.getId());
                        upPs.addBatch();

                        histPs.setInt(1, p.getId());
                        histPs.setString(2, p.getName());
                        histPs.setDouble(3, oldPrice.doubleValue());
                        histPs.setDouble(4, newPrice.doubleValue());
                        histPs.setDouble(5, percent.doubleValue());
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
        return amount.divide(step, 0, RoundingMode.HALF_UP).multiply(step).setScale(2, RoundingMode.HALF_UP);
    }

    private Integer findExistingProductId(
            Connection conn, ProductImportRow row, String findByBarcodeOrName, String findByName) throws SQLException {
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
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, categoryName);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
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
        p.setName(rs.getString("Name"));
        p.setSalePrice(SqliteDateUtil.getDecimal(rs, "SalePrice"));
        p.setCostPrice(SqliteDateUtil.getDecimal(rs, "CostPrice"));
        p.setStock(SqliteDateUtil.getDecimalQty(rs, "Stock"));
        p.setMinStock(SqliteDateUtil.getDecimalQty(rs, "MinStock"));
        p.setCategoryId(rs.getInt("CategoryId"));
        p.setCategoryName(rs.getString("CategoryName"));
        int bid = rs.getInt("BrandId");
        p.setBrandId(rs.wasNull() ? null : bid);
        p.setBrandName(rs.getString("BrandName"));
        p.setUnitType(rs.getString("UnitType"));
        p.setPromo(rs.getInt("IsPromo") != 0);
        p.setPromoPricingMode(PromoPricingMode.fromCode(rs.getString("PromoPricingMode")));
        p.setPromoDiscountPercent(SqliteDateUtil.getDecimal(rs, "PromoDiscountPercent"));
        p.setPromoRoundingStep(rs.getInt("PromoRoundingStep"));
        return p;
    }

    private void hydratePromos(Connection conn, List<Product> products) throws SQLException {
        for (Product p : products) {
            if (!p.isPromo()) {
                continue;
            }
            List<PromoItem> items = loadPromoItems(conn, p.getId());
            p.setPromoItems(items);
            PromoPriceSummary summary = PromoPricingCalculator.calculate(
                    items,
                    p.getPromoPricingMode(),
                    p.getSalePrice(),
                    p.getPromoDiscountPercent(),
                    p.getPromoRoundingStep());
            p.setCostPrice(summary.costTotal());
            p.setPromoRegularPrice(summary.regularPriceTotal());
            p.setSalePrice(summary.finalSalePrice());
            p.setStock(summary.availableStock());
        }
    }

    private List<PromoItem> loadPromoItems(Connection conn, int promoProductId) throws SQLException {
        String sql = """
                SELECT pi.ComponentProductId, pi.Quantity,
                       c.Name, c.UnitType, c.CostPrice, c.SalePrice, c.Stock
                FROM ProductPromoItems pi
                INNER JOIN Products c ON c.Id = pi.ComponentProductId
                WHERE pi.PromoProductId = ?
                ORDER BY c.Name COLLATE NOCASE;
                """;
        List<PromoItem> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, promoProductId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new PromoItem(
                            rs.getInt("ComponentProductId"),
                            rs.getString("Name"),
                            rs.getString("UnitType"),
                            SqliteDateUtil.getDecimal(rs, "CostPrice"),
                            SqliteDateUtil.getDecimal(rs, "SalePrice"),
                            SqliteDateUtil.getDecimalQty(rs, "Stock"),
                            SqliteDateUtil.getDecimalQty(rs, "Quantity")
                    ));
                }
            }
        }
        return list;
    }
}
