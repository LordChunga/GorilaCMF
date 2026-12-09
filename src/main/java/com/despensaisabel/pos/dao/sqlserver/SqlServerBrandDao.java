package com.despensaisabel.pos.dao.sqlserver;

import com.despensaisabel.pos.config.DatabaseConfig;
import com.despensaisabel.pos.dao.BrandDao;
import com.despensaisabel.pos.dao.DataAccessException;
import com.despensaisabel.pos.model.Brand;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class SqlServerBrandDao implements BrandDao {

    private final DatabaseConfig databaseConfig;

    public SqlServerBrandDao(DatabaseConfig databaseConfig) {
        this.databaseConfig = databaseConfig;
    }

    @Override
    public List<Brand> findAll() {
        String sql = "SELECT Id, Name FROM dbo.Brands ORDER BY Name;";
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
        String findSql = "SELECT Id, Name FROM dbo.Brands WHERE LOWER(Name) = LOWER(?);";
        String insertSql = "INSERT INTO dbo.Brands (Name) OUTPUT INSERTED.Id VALUES (?);";

        try (Connection conn = databaseConfig.getConnection()) {
            try (PreparedStatement findPs = conn.prepareStatement(findSql)) {
                findPs.setString(1, normalized);
                try (ResultSet rs = findPs.executeQuery()) {
                    if (rs.next()) {
                        return new Brand(rs.getInt("Id"), rs.getString("Name"));
                    }
                }
            }
            try (PreparedStatement insertPs = conn.prepareStatement(insertSql)) {
                insertPs.setString(1, normalized);
                try (ResultSet rs = insertPs.executeQuery()) {
                    if (rs.next()) {
                        return new Brand(rs.getInt(1), normalized);
                    }
                }
            }
            throw new DataAccessException("No se pudo recuperar el ID de la nueva marca.");
        } catch (SQLException ex) {
            throw new DataAccessException("Error al crear la marca: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void deleteById(int brandId) {
        String unlinkSql = "UPDATE dbo.Products SET BrandId = NULL WHERE BrandId = ?;";
        String deleteSql = "DELETE FROM dbo.Brands WHERE Id = ?;";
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
