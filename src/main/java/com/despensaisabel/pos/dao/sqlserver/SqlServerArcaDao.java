package com.despensaisabel.pos.dao.sqlserver;

import com.despensaisabel.pos.config.DatabaseConfig;
import com.despensaisabel.pos.dao.ArcaDao;
import com.despensaisabel.pos.dao.DataAccessException;
import com.despensaisabel.pos.model.ArcaCondicionIvaEmisor;
import com.despensaisabel.pos.model.ArcaConfig;
import com.despensaisabel.pos.model.ArcaEnvironment;
import com.despensaisabel.pos.model.ArcaPendingInvoice;
import com.despensaisabel.pos.model.ArcaToken;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SqlServerArcaDao implements ArcaDao {

    private final DatabaseConfig databaseConfig;

    public SqlServerArcaDao(DatabaseConfig databaseConfig) {
        this.databaseConfig = databaseConfig;
    }

    @Override
    public ArcaConfig getConfig() {
        String sql = """
                SELECT Habilitado, Ambiente, CuitEmisor, RazonSocial, DomicilioComercial,
                       CondicionIvaEmisor, PuntoVenta, CertificadoPath, ClavePrivadaPath,
                       CertificadoPassword, TopeConsumidorFinal, FacturarPorDefecto, AlicuotaIvaDefault
                FROM dbo.ArcaConfig WHERE Id = 1;
                """;
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                ArcaConfig cfg = new ArcaConfig();
                cfg.setHabilitado(rs.getBoolean("Habilitado"));
                cfg.setAmbiente(ArcaEnvironment.fromCode(rs.getString("Ambiente")));
                cfg.setCuitEmisor(rs.getString("CuitEmisor"));
                cfg.setRazonSocial(rs.getString("RazonSocial"));
                cfg.setDomicilioComercial(rs.getString("DomicilioComercial"));
                cfg.setCondicionIvaEmisor(ArcaCondicionIvaEmisor.fromCode(rs.getString("CondicionIvaEmisor")));
                cfg.setPuntoVenta(rs.getInt("PuntoVenta"));
                cfg.setCertificadoPath(rs.getString("CertificadoPath"));
                cfg.setClavePrivadaPath(rs.getString("ClavePrivadaPath"));
                cfg.setCertificadoPassword(rs.getString("CertificadoPassword"));
                cfg.setTopeConsumidorFinal(rs.getBigDecimal("TopeConsumidorFinal"));
                cfg.setFacturarPorDefecto(rs.getBoolean("FacturarPorDefecto"));
                cfg.setAlicuotaIvaDefault(rs.getBigDecimal("AlicuotaIvaDefault"));
                return cfg;
            }
            return new ArcaConfig();
        } catch (SQLException ex) {
            throw new DataAccessException("Error al leer configuración ARCA: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void saveConfig(ArcaConfig config) {
        String sql = """
                MERGE dbo.ArcaConfig AS target
                USING (SELECT 1 AS Id) AS src ON target.Id = src.Id
                WHEN MATCHED THEN UPDATE SET
                    Habilitado = ?, Ambiente = ?, CuitEmisor = ?, RazonSocial = ?, DomicilioComercial = ?,
                    CondicionIvaEmisor = ?, PuntoVenta = ?, CertificadoPath = ?, ClavePrivadaPath = ?,
                    CertificadoPassword = ?, TopeConsumidorFinal = ?, FacturarPorDefecto = ?, AlicuotaIvaDefault = ?
                WHEN NOT MATCHED THEN INSERT (
                    Id, Habilitado, Ambiente, CuitEmisor, RazonSocial, DomicilioComercial,
                    CondicionIvaEmisor, PuntoVenta, CertificadoPath, ClavePrivadaPath,
                    CertificadoPassword, TopeConsumidorFinal, FacturarPorDefecto, AlicuotaIvaDefault
                ) VALUES (1, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?);
                """;
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            int idx = 1;
            for (int pass = 0; pass < 2; pass++) {
                ps.setBoolean(idx++, config.isHabilitado());
                ps.setString(idx++, config.getAmbiente().getCode());
                ps.setString(idx++, config.getCuitEmisor());
                ps.setString(idx++, config.getRazonSocial());
                ps.setString(idx++, config.getDomicilioComercial());
                ps.setString(idx++, config.getCondicionIvaEmisor().getCode());
                ps.setInt(idx++, config.getPuntoVenta());
                ps.setString(idx++, config.getCertificadoPath());
                ps.setString(idx++, config.getClavePrivadaPath());
                ps.setString(idx++, config.getCertificadoPassword());
                ps.setBigDecimal(idx++, config.getTopeConsumidorFinal());
                ps.setBoolean(idx++, config.isFacturarPorDefecto());
                ps.setBigDecimal(idx++, config.getAlicuotaIvaDefault());
            }
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessException("Error al guardar configuración ARCA: " + ex.getMessage(), ex);
        }
    }

    @Override
    public Optional<ArcaToken> findToken(String serviceName, String ambiente) {
        String sql = """
                SELECT ServiceName, Ambiente, Token, Sign, GenerationTime, ExpirationTime
                FROM dbo.ArcaTokenCache
                WHERE ServiceName = ? AND Ambiente = ?;
                """;
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, serviceName);
            ps.setString(2, ambiente);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(new ArcaToken(
                            rs.getString("ServiceName"),
                            rs.getString("Ambiente"),
                            rs.getString("Token"),
                            rs.getString("Sign"),
                            Instant.parse(rs.getString("GenerationTime")),
                            Instant.parse(rs.getString("ExpirationTime"))
                    ));
                }
            }
            return Optional.empty();
        } catch (Exception ex) {
            return Optional.empty();
        }
    }

    @Override
    public void saveToken(ArcaToken token) {
        String sql = """
                MERGE dbo.ArcaTokenCache AS target
                USING (SELECT ? AS ServiceName, ? AS Ambiente) AS src
                ON target.ServiceName = src.ServiceName AND target.Ambiente = src.Ambiente
                WHEN MATCHED THEN UPDATE SET Token = ?, Sign = ?, GenerationTime = ?, ExpirationTime = ?
                WHEN NOT MATCHED THEN INSERT (ServiceName, Ambiente, Token, Sign, GenerationTime, ExpirationTime)
                VALUES (?, ?, ?, ?, ?, ?);
                """;
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, token.serviceName());
            ps.setString(2, token.ambiente());
            ps.setString(3, token.token());
            ps.setString(4, token.sign());
            ps.setString(5, token.generationTime().toString());
            ps.setString(6, token.expirationTime().toString());
            ps.setString(7, token.serviceName());
            ps.setString(8, token.ambiente());
            ps.setString(9, token.token());
            ps.setString(10, token.sign());
            ps.setString(11, token.generationTime().toString());
            ps.setString(12, token.expirationTime().toString());
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessException("Error al guardar token ARCA: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void clearTokenCache() {
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM dbo.ArcaTokenCache;")) {
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessException("Error al limpiar caché de tokens ARCA: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void enqueuePendingInvoice(ArcaPendingInvoice pending) {
        String sql = """
                MERGE dbo.FacturaColaPendiente AS target
                USING (SELECT ? AS VentaId) AS src ON target.VentaId = src.VentaId
                WHEN MATCHED THEN UPDATE SET
                    Intentos = ?, UltimoError = ?, Estado = ?, UltimoIntento = SYSDATETIME()
                WHEN NOT MATCHED THEN INSERT (
                    VentaId, CuitReceptor, DocTipoReceptor, CondicionIvaReceptorId,
                    ClienteNombre, ImporteTotal, Intentos, UltimoError, Estado, FechaCreacion, UltimoIntento
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, SYSDATETIME(), SYSDATETIME());
                """;
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, pending.getVentaId());
            ps.setInt(2, pending.getIntentos());
            ps.setString(3, pending.getUltimoError());
            ps.setString(4, pending.getEstado());
            ps.setString(5, pending.getVentaId());
            ps.setString(6, pending.getCuitReceptor());
            ps.setInt(7, pending.getDocTipoReceptor());
            ps.setInt(8, pending.getCondicionIvaReceptorId());
            ps.setString(9, pending.getClienteNombre());
            ps.setBigDecimal(10, pending.getImporteTotal());
            ps.setInt(11, pending.getIntentos());
            ps.setString(12, pending.getUltimoError());
            ps.setString(13, pending.getEstado());
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessException("Error al encolar factura pendiente: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<ArcaPendingInvoice> findPendingInvoices(boolean includeErrors) {
        String sql = includeErrors
                ? "SELECT * FROM dbo.FacturaColaPendiente WHERE Estado IN (N'PENDIENTE', N'ERROR_FISCAL') ORDER BY Id ASC;"
                : "SELECT * FROM dbo.FacturaColaPendiente WHERE Estado = N'PENDIENTE' ORDER BY Id ASC;";
        List<ArcaPendingInvoice> list = new ArrayList<>();
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapPending(rs));
            }
            return list;
        } catch (SQLException ex) {
            throw new DataAccessException("Error al leer cola de facturas pendientes: " + ex.getMessage(), ex);
        }
    }

    @Override
    public Optional<ArcaPendingInvoice> findPendingByVentaId(String ventaId) {
        String sql = "SELECT * FROM dbo.FacturaColaPendiente WHERE VentaId = ?;";
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, ventaId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapPending(rs));
                }
            }
            return Optional.empty();
        } catch (SQLException ex) {
            throw new DataAccessException("Error al buscar factura pendiente: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void updatePendingAttempt(String ventaId, String nuevoEstado, String ultimoError) {
        String sql = """
                UPDATE dbo.FacturaColaPendiente
                SET Intentos = Intentos + 1, Estado = ?, UltimoError = ?, UltimoIntento = SYSDATETIME()
                WHERE VentaId = ?;
                """;
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nuevoEstado);
            ps.setString(2, ultimoError != null ? ultimoError : "");
            ps.setString(3, ventaId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessException("Error al actualizar intento de factura pendiente: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void markPendingCompleted(String ventaId) {
        String sql = "UPDATE dbo.FacturaColaPendiente SET Estado = N'COMPLETADA', UltimoError = N'', UltimoIntento = SYSDATETIME() WHERE VentaId = ?;";
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, ventaId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessException("Error al completar factura pendiente: " + ex.getMessage(), ex);
        }
    }

    @Override
    public int countPendingInvoices() {
        String sql = "SELECT COUNT(*) FROM dbo.FacturaColaPendiente WHERE Estado IN (N'PENDIENTE', N'ERROR_FISCAL');";
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException ex) {
            return 0;
        }
    }

    private ArcaPendingInvoice mapPending(ResultSet rs) throws SQLException {
        ArcaPendingInvoice p = new ArcaPendingInvoice();
        p.setId(rs.getInt("Id"));
        p.setVentaId(rs.getString("VentaId"));
        p.setCuitReceptor(rs.getString("CuitReceptor"));
        p.setDocTipoReceptor(rs.getInt("DocTipoReceptor"));
        p.setCondicionIvaReceptorId(rs.getInt("CondicionIvaReceptorId"));
        p.setClienteNombre(rs.getString("ClienteNombre"));
        p.setImporteTotal(rs.getBigDecimal("ImporteTotal"));
        p.setIntentos(rs.getInt("Intentos"));
        p.setUltimoError(rs.getString("UltimoError"));
        p.setEstado(rs.getString("Estado"));
        Timestamp fc = rs.getTimestamp("FechaCreacion");
        if (fc != null) {
            p.setFechaCreacion(fc.toLocalDateTime());
        }
        Timestamp ui = rs.getTimestamp("UltimoIntento");
        if (ui != null) {
            p.setUltimoIntento(ui.toLocalDateTime());
        }
        return p;
    }
}
