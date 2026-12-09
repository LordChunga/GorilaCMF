package com.despensaisabel.pos.dao.sqlserver;

import com.despensaisabel.pos.config.DatabaseConfig;
import com.despensaisabel.pos.dao.CategoryDao;
import com.despensaisabel.pos.dao.DataAccessException;
import com.despensaisabel.pos.model.Category;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class SqlServerCategoryDao implements CategoryDao {

    private final DatabaseConfig databaseConfig;

    public SqlServerCategoryDao(DatabaseConfig databaseConfig) {
        this.databaseConfig = databaseConfig;
    }

    @Override
    public List<Category> findAll() {
        String sql = "SELECT Id, Name FROM dbo.Categories ORDER BY Name;";
        List<Category> list = new ArrayList<>();
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Category(rs.getInt("Id"), rs.getString("Name")));
            }
            return list;
        } catch (SQLException ex) {
            throw new DataAccessException("Error al obtener categorías: " + ex.getMessage(), ex);
        }
    }

    @Override
    public Category findOrCreateByName(String name) {
        String normalized = name.trim();
        String findSql = "SELECT Id, Name FROM dbo.Categories WHERE LOWER(Name) = LOWER(?);";
        String insertSql = "INSERT INTO dbo.Categories (Name) OUTPUT INSERTED.Id VALUES (?);";

        try (Connection conn = databaseConfig.getConnection()) {
            try (PreparedStatement findPs = conn.prepareStatement(findSql)) {
                findPs.setString(1, normalized);
                try (ResultSet rs = findPs.executeQuery()) {
                    if (rs.next()) {
                        return new Category(rs.getInt("Id"), rs.getString("Name"));
                    }
                }
            }

            try (PreparedStatement insertPs = conn.prepareStatement(insertSql)) {
                insertPs.setString(1, normalized);
                try (ResultSet rs = insertPs.executeQuery()) {
                    if (rs.next()) {
                        return new Category(rs.getInt(1), normalized);
                    }
                }
            }
            throw new DataAccessException("No se pudo recuperar el ID de la nueva categoría.");
        } catch (SQLException ex) {
            throw new DataAccessException("Error al crear la categoría: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void deleteById(int categoryId) {
        String countSql = "SELECT COUNT(*) FROM dbo.Products WHERE CategoryId = ?;";
        String deleteSql = "DELETE FROM dbo.Categories WHERE Id = ?;";
        try (Connection conn = databaseConfig.getConnection()) {
            try (PreparedStatement countPs = conn.prepareStatement(countSql)) {
                countPs.setInt(1, categoryId);
                try (ResultSet rs = countPs.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        throw new DataAccessException("No se puede eliminar la categoría porque tiene productos asociados.", null);
                    }
                }
            }
            try (PreparedStatement delPs = conn.prepareStatement(deleteSql)) {
                delPs.setInt(1, categoryId);
                delPs.executeUpdate();
            }
        } catch (DataAccessException ex) {
            throw ex;
        } catch (SQLException ex) {
            throw new DataAccessException("Error al eliminar la categoría: " + ex.getMessage(), ex);
        }
    }
}
