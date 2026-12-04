package com.despensaisabel.pos.dao.sqlite;

import com.despensaisabel.pos.config.DatabaseConfig;
import com.despensaisabel.pos.dao.AuditDao;
import com.despensaisabel.pos.dao.DataAccessException;
import com.despensaisabel.pos.model.AuditLog;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class SqliteAuditDao implements AuditDao {

    private final DatabaseConfig databaseConfig;

    public SqliteAuditDao(DatabaseConfig databaseConfig) {
        this.databaseConfig = databaseConfig;
    }

    @Override
    public void log(String accion, String entidad, String detalle, String usuario) {
        String sql = "INSERT INTO AuditLog (Fecha, Accion, Entidad, Detalle, Usuario) VALUES (?, ?, ?, ?, ?);";
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, SqliteDateUtil.formatDateTime(LocalDateTime.now()));
            ps.setString(2, accion);
            ps.setString(3, entidad);
            ps.setString(4, detalle);
            ps.setString(5, usuario != null ? usuario : "Isabel");
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessException("Error al guardar auditoría: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<AuditLog> findRecent(int limit) {
        String sql = "SELECT Id, Fecha, Accion, Entidad, Detalle, Usuario FROM AuditLog ORDER BY Fecha DESC LIMIT ?;";
        List<AuditLog> list = new ArrayList<>();
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, Math.max(1, limit));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    AuditLog log = new AuditLog();
                    log.setId(rs.getInt("Id"));
                    log.setFecha(SqliteDateUtil.parseDateTime(rs.getString("Fecha")));
                    log.setAccion(rs.getString("Accion"));
                    log.setEntidad(rs.getString("Entidad"));
                    log.setDetalle(rs.getString("Detalle"));
                    log.setUsuario(rs.getString("Usuario"));
                    list.add(log);
                }
            }
            return list;
        } catch (SQLException ex) {
            throw new DataAccessException("Error al leer auditoría: " + ex.getMessage(), ex);
        }
    }
}
