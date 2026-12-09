package com.despensaisabel.pos.dao.sqlite;

import com.despensaisabel.pos.config.DatabaseConfig;
import com.despensaisabel.pos.dao.BrandDao;
import com.despensaisabel.pos.dao.DataAccessException;
import com.despensaisabel.pos.model.Brand;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class SqliteBrandDao implements BrandDao {

    private final DatabaseConfig databaseConfig;

    public SqliteBrandDao(DatabaseConfig databaseConfig) {
        this.databaseConfig = databaseConfig;
    }

    @Override
    public List<Brand> findAll() {
        String sql = "SELECT Id, Name FROM Brands ORDER BY Name COLLATE NOCASE;";
        List<Brand> list = new ArrayList<>();
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Brand(rs.getInt("Id"), rs.getString("Name")));
            }
            return list;
        } catch (SQLException ex) {
            throw new DataAccessException("Error al obtener marcas: " + ex.getMessage(), ex);
        }
    }

    @Override
    public Brand findOrCreateByName(String name) {
        String normalized = name.trim();
        String findSql = "SELECT Id, Name FROM Brands WHERE Name = ? COLLATE NOCASE;";
        String insertSql = "INSERT INTO Brands (Name) VALUES (?);";

        try (Connection conn = databaseConfig.getConnection()) {
            try (PreparedStatement findPs = conn.prepareStatement(findSql)) {
                findPs.setString(1, normalized);
                try (ResultSet rs = findPs.executeQuery()) {
                    if (rs.next()) {
                        return new Brand(rs.getInt("Id"), rs.getString("Name"));
                    }
                }
            }
            try (PreparedStatement insertPs = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                insertPs.setString(1, normalized);
                insertPs.executeUpdate();
                try (ResultSet keys = insertPs.getGeneratedKeys()) {
                    if (keys.next()) {
                        return new Brand(keys.getInt(1), normalized);
                    }
                }
            }
            throw new DataAccessException("No se pudo recuperar el ID de la marca.");
        } catch (SQLException ex) {
            throw new DataAccessException("Error al crear la marca: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void deleteById(int brandId) {
        String unlinkSql = "UPDATE Products SET BrandId = NULL WHERE BrandId = ?;";
        String deleteSql = "DELETE FROM Brands WHERE Id = ?;";
        try (Connection conn = databaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(unlinkSql)) {
                    ps.setInt(1, brandId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(deleteSql)) {
                    ps.setInt(1, brandId);
                    ps.executeUpdate();
                }
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Error al eliminar la marca: " + ex.getMessage(), ex);
        }
    }
}
