package com.despensaisabel.pos.dao.sqlserver;

import com.despensaisabel.pos.config.DatabaseConfig;
import com.despensaisabel.pos.dao.ClientDao;
import com.despensaisabel.pos.dao.DataAccessException;
import com.despensaisabel.pos.model.Client;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class SqlServerClientDao implements ClientDao {

    private final DatabaseConfig databaseConfig;

    public SqlServerClientDao(DatabaseConfig databaseConfig) {
        this.databaseConfig = databaseConfig;
    }

    @Override
    public List<Client> search(String searchText) {
        String search = searchText == null ? "" : searchText.trim();
        String term = "%" + search + "%";
        String sql = """
                SELECT Id, Nombre, Telefono, FechaRegistro, TotalCompras, DeudaTotal
                FROM dbo.Clients
                WHERE ? = N''
                   OR Nombre LIKE ?
                   OR Telefono LIKE ?
                ORDER BY Nombre;
                """;
        List<Client> list = new ArrayList<>();
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, search);
            ps.setString(2, term);
            ps.setString(3, term);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapClient(rs));
                }
            }
            return list;
        } catch (SQLException ex) {
            throw new DataAccessException("Error al buscar clientes: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<Client> findAll() {
        String sql = "SELECT Id, Nombre, Telefono, FechaRegistro, TotalCompras, DeudaTotal FROM dbo.Clients ORDER BY Nombre;";
        List<Client> list = new ArrayList<>();
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapClient(rs));
            }
            return list;
        } catch (SQLException ex) {
            throw new DataAccessException("Error al listar clientes: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void save(Client client) {
        if (client.getId() == 0) {
            String sql = "INSERT INTO dbo.Clients (Nombre, Telefono) VALUES (?, ?);";
            try (Connection conn = databaseConfig.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, client.getNombre());
                ps.setString(2, client.getTelefono());
                ps.executeUpdate();
            } catch (SQLException ex) {
                throw new DataAccessException("Error al crear el cliente: " + ex.getMessage(), ex);
            }
            return;
        }

        String sql = "UPDATE dbo.Clients SET Nombre = ?, Telefono = ? WHERE Id = ?;";
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, client.getNombre());
            ps.setString(2, client.getTelefono());
            ps.setInt(3, client.getId());
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessException("Error al actualizar el cliente: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void deleteById(int clientId) {
        String unlinkSql = "UPDATE dbo.Ventas SET ClientId = NULL WHERE ClientId = ?;";
        String deleteSql = "DELETE FROM dbo.Clients WHERE Id = ?;";

        try (Connection conn = databaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(unlinkSql)) {
                    ps.setInt(1, clientId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(deleteSql)) {
                    ps.setInt(1, clientId);
                    ps.executeUpdate();
                }
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Error al eliminar el cliente: " + ex.getMessage(), ex);
        }
    }

    private Client mapClient(ResultSet rs) throws SQLException {
        Client c = new Client();
        c.setId(rs.getInt("Id"));
        c.setNombre(rs.getString("Nombre"));
        c.setTelefono(rs.getString("Telefono"));
        Timestamp ts = rs.getTimestamp("FechaRegistro");
        if (ts != null) {
            c.setFechaRegistro(ts.toLocalDateTime());
        }
        c.setTotalCompras(rs.getInt("TotalCompras"));
        c.setDeudaTotal(rs.getBigDecimal("DeudaTotal"));
        return c;
    }
}
