package com.despensaisabel.pos.dao.sqlserver;

import com.despensaisabel.pos.config.DatabaseConfig;
import com.despensaisabel.pos.dao.AuditDao;
import com.despensaisabel.pos.dao.DataAccessException;
import com.despensaisabel.pos.model.AuditLog;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class SqlServerAuditDao implements AuditDao {

    private final DatabaseConfig databaseConfig;

    public SqlServerAuditDao(DatabaseConfig databaseConfig) {
        this.databaseConfig = databaseConfig;
    }

    @Override
    public void log(String accion, String entidad, String detalle, String usuario) {
        String sql = "INSERT INTO dbo.AuditLog (Accion, Entidad, Detalle, Usuario) VALUES (?, ?, ?, ?);";
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, accion);
            ps.setString(2, entidad);
            ps.setString(3, detalle);
            ps.setString(4, usuario != null ? usuario : "Isabel");
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessException("Error al guardar auditoría: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<AuditLog> findRecent(int limit) {
        String sql = """
                SELECT TOP (?) Id, Fecha, Accion, Entidad, Detalle, Usuario
                FROM dbo.AuditLog
                ORDER BY Fecha DESC;
                """;
        List<AuditLog> list = new ArrayList<>();
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, Math.max(1, limit));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    AuditLog log = new AuditLog();
                    log.setId(rs.getInt("Id"));
                    Timestamp ts = rs.getTimestamp("Fecha");
                    if (ts != null) {
                        log.setFecha(ts.toLocalDateTime());
                    }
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
