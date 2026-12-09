package com.despensaisabel.pos.dao.sqlite;

import com.despensaisabel.pos.config.DatabaseConfig;
import com.despensaisabel.pos.dao.ClientDao;
import com.despensaisabel.pos.dao.DataAccessException;
import com.despensaisabel.pos.model.Client;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SqliteClientDao implements ClientDao {

    private final DatabaseConfig databaseConfig;

    public SqliteClientDao(DatabaseConfig databaseConfig) {
        this.databaseConfig = databaseConfig;
    }

    @Override
    public List<Client> search(String searchText) {
        String search = searchText == null ? "" : searchText.trim();
        String term = "%" + search + "%";
        String sql = """
                SELECT Id, Nombre, Telefono, Cuit, CondicionIvaId, DomicilioFiscal, FechaRegistro, TotalCompras, DeudaTotal
                FROM Clients
                WHERE ? = ''
                   OR Nombre LIKE ?
                   OR Telefono LIKE ?
                   OR Cuit LIKE ?
                ORDER BY Nombre COLLATE NOCASE;
                """;
        List<Client> list = new ArrayList<>();
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, search);
            ps.setString(2, term);
            ps.setString(3, term);
            ps.setString(4, term);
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
        String sql = """
                SELECT Id, Nombre, Telefono, Cuit, CondicionIvaId, DomicilioFiscal, FechaRegistro, TotalCompras, DeudaTotal
                FROM Clients ORDER BY Nombre COLLATE NOCASE;
                """;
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
    public Optional<Client> findByCuit(String cuit) {
        String digits = cuit == null ? "" : cuit.replaceAll("[^0-9]", "");
        if (digits.isBlank()) {
            return Optional.empty();
        }
        String sql = """
                SELECT Id, Nombre, Telefono, Cuit, CondicionIvaId, DomicilioFiscal, FechaRegistro, TotalCompras, DeudaTotal
                FROM Clients
                WHERE REPLACE(REPLACE(Cuit, '-', ''), ' ', '') = ?
                LIMIT 1;
                """;
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, digits);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapClient(rs));
                }
            }
            return Optional.empty();
        } catch (SQLException ex) {
            throw new DataAccessException("Error al buscar cliente por CUIT: " + ex.getMessage(), ex);
        }
    }

    @Override
    public int saveAndReturnId(Client client) {
        if (client.getId() == 0) {
            String sql = "INSERT INTO Clients (Nombre, Telefono, Cuit, CondicionIvaId, DomicilioFiscal) VALUES (?, ?, ?, ?, ?);";
            try (Connection conn = databaseConfig.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, client.getNombre());
                ps.setString(2, client.getTelefono());
                ps.setString(3, client.getCuit());
                ps.setInt(4, client.getCondicionIvaId());
                ps.setString(5, client.getDomicilioFiscal());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        int generated = keys.getInt(1);
                        client.setId(generated);
                        return generated;
                    }
                }
                return 0;
            } catch (SQLException ex) {
                throw new DataAccessException("Error al crear el cliente: " + ex.getMessage(), ex);
            }
        }

        String sql = "UPDATE Clients SET Nombre = ?, Telefono = ?, Cuit = ?, CondicionIvaId = ?, DomicilioFiscal = ? WHERE Id = ?;";
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, client.getNombre());
            ps.setString(2, client.getTelefono());
            ps.setString(3, client.getCuit());
            ps.setInt(4, client.getCondicionIvaId());
            ps.setString(5, client.getDomicilioFiscal());
            ps.setInt(6, client.getId());
            ps.executeUpdate();
            return client.getId();
        } catch (SQLException ex) {
            throw new DataAccessException("Error al actualizar el cliente: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void save(Client client) {
        saveAndReturnId(client);
    }

    @Override
    public void deleteById(int clientId) {
        String unlinkSql = "UPDATE Ventas SET ClientId = NULL WHERE ClientId = ?;";
        String deletePagosSql = "DELETE FROM PagosCuentaCorriente WHERE ClientId = ?;";
        String deleteSql = "DELETE FROM Clients WHERE Id = ?;";
        try (Connection conn = databaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(unlinkSql)) {
                    ps.setInt(1, clientId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(deletePagosSql)) {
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
        c.setCuit(rs.getString("Cuit"));
        c.setCondicionIvaId(rs.getInt("CondicionIvaId"));
        c.setDomicilioFiscal(rs.getString("DomicilioFiscal"));
        c.setFechaRegistro(SqliteDateUtil.parseDateTime(rs.getString("FechaRegistro")));
        c.setTotalCompras(rs.getInt("TotalCompras"));
        c.setDeudaTotal(SqliteDateUtil.getDecimal(rs, "DeudaTotal"));
        return c;
    }
}
