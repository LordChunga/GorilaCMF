package com.despensaisabel.pos.dao.sqlite;

import com.despensaisabel.pos.config.DatabaseConfig;
import com.despensaisabel.pos.dao.CategoryDao;
import com.despensaisabel.pos.dao.DataAccessException;
import com.despensaisabel.pos.model.Category;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class SqliteCategoryDao implements CategoryDao {

    private final DatabaseConfig databaseConfig;

    public SqliteCategoryDao(DatabaseConfig databaseConfig) {
        this.databaseConfig = databaseConfig;
    }

    @Override
    public List<Category> findAll() {
        String sql = "SELECT Id, Name FROM Categories ORDER BY Name COLLATE NOCASE;";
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
        String findSql = "SELECT Id, Name FROM Categories WHERE Name = ? COLLATE NOCASE;";
        String insertSql = "INSERT INTO Categories (Name) VALUES (?);";

        try (Connection conn = databaseConfig.getConnection()) {
            try (PreparedStatement findPs = conn.prepareStatement(findSql)) {
                findPs.setString(1, normalized);
                try (ResultSet rs = findPs.executeQuery()) {
                    if (rs.next()) {
                        return new Category(rs.getInt("Id"), rs.getString("Name"));
                    }
                }
            }
            try (PreparedStatement insertPs = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                insertPs.setString(1, normalized);
                insertPs.executeUpdate();
                try (ResultSet keys = insertPs.getGeneratedKeys()) {
                    if (keys.next()) {
                        return new Category(keys.getInt(1), normalized);
                    }
                }
            }
            throw new DataAccessException("No se pudo recuperar el ID de la categoría.");
        } catch (SQLException ex) {
            throw new DataAccessException("Error al crear la categoría: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void deleteById(int categoryId) {
        String countSql = "SELECT COUNT(*) FROM Products WHERE CategoryId = ?;";
        String deleteSql = "DELETE FROM Categories WHERE Id = ?;";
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
