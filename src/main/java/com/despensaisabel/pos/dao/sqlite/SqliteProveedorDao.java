package com.despensaisabel.pos.dao.sqlite;

import com.despensaisabel.pos.config.DatabaseConfig;
import com.despensaisabel.pos.dao.DataAccessException;
import com.despensaisabel.pos.dao.ProveedorDao;
import com.despensaisabel.pos.model.Proveedor;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class SqliteProveedorDao implements ProveedorDao {

    private final DatabaseConfig databaseConfig;

    public SqliteProveedorDao(DatabaseConfig databaseConfig) {
        this.databaseConfig = databaseConfig;
    }

    @Override
    public List<Proveedor> findAll() {
        String sql = "SELECT Id, Nombre, Telefono, Email, Notas FROM Proveedores ORDER BY Nombre COLLATE NOCASE;";
        List<Proveedor> list = new ArrayList<>();
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Proveedor p = new Proveedor();
                p.setId(rs.getInt("Id"));
                p.setNombre(rs.getString("Nombre"));
                p.setTelefono(rs.getString("Telefono"));
                p.setEmail(rs.getString("Email"));
                p.setNotas(rs.getString("Notas"));
                list.add(p);
            }
            return list;
        } catch (SQLException ex) {
            throw new DataAccessException("Error al listar proveedores: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void save(Proveedor proveedor) {
        if (proveedor.getId() == 0) {
            String sql = "INSERT INTO Proveedores (Nombre, Telefono, Email, Notas) VALUES (?, ?, ?, ?);";
            try (Connection conn = databaseConfig.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, proveedor.getNombre());
                ps.setString(2, proveedor.getTelefono());
                ps.setString(3, proveedor.getEmail());
                ps.setString(4, proveedor.getNotas());
                ps.executeUpdate();
            } catch (SQLException ex) {
                throw new DataAccessException("Error al crear proveedor: " + ex.getMessage(), ex);
            }
            return;
        }

        String sql = "UPDATE Proveedores SET Nombre = ?, Telefono = ?, Email = ?, Notas = ? WHERE Id = ?;";
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, proveedor.getNombre());
            ps.setString(2, proveedor.getTelefono());
            ps.setString(3, proveedor.getEmail());
            ps.setString(4, proveedor.getNotas());
            ps.setInt(5, proveedor.getId());
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessException("Error al actualizar proveedor: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void deleteById(int id) {
        try (Connection conn = databaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement("UPDATE Compras SET ProveedorId = NULL WHERE ProveedorId = ?;")) {
                    ps.setInt(1, id);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM Proveedores WHERE Id = ?;")) {
                    ps.setInt(1, id);
                    ps.executeUpdate();
                }
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Error al eliminar proveedor: " + ex.getMessage(), ex);
        }
    }
}
