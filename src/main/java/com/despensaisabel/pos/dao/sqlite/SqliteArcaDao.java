package com.despensaisabel.pos.dao.sqlite;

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
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SqliteArcaDao implements ArcaDao {

    private final DatabaseConfig databaseConfig;

    public SqliteArcaDao(DatabaseConfig databaseConfig) {
        this.databaseConfig = databaseConfig;
    }

    @Override
    public ArcaConfig getConfig() {
        String sql = """
                SELECT Habilitado, Ambiente, CuitEmisor, RazonSocial, DomicilioComercial,
                       CondicionIvaEmisor, PuntoVenta, CertificadoPath, ClavePrivadaPath,
                       CertificadoPassword, TopeConsumidorFinal, FacturarPorDefecto, AlicuotaIvaDefault
                FROM ArcaConfig WHERE Id = 1;
                """;
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                ArcaConfig cfg = new ArcaConfig();
                cfg.setHabilitado(rs.getInt("Habilitado") != 0);
                cfg.setAmbiente(ArcaEnvironment.fromCode(rs.getString("Ambiente")));
                cfg.setCuitEmisor(rs.getString("CuitEmisor"));
                cfg.setRazonSocial(rs.getString("RazonSocial"));
                cfg.setDomicilioComercial(rs.getString("DomicilioComercial"));
                cfg.setCondicionIvaEmisor(ArcaCondicionIvaEmisor.fromCode(rs.getString("CondicionIvaEmisor")));
                cfg.setPuntoVenta(rs.getInt("PuntoVenta"));
                cfg.setCertificadoPath(rs.getString("CertificadoPath"));
                cfg.setClavePrivadaPath(rs.getString("ClavePrivadaPath"));
                cfg.setCertificadoPassword(rs.getString("CertificadoPassword"));
                cfg.setTopeConsumidorFinal(SqliteDateUtil.getDecimal(rs, "TopeConsumidorFinal"));
                cfg.setFacturarPorDefecto(rs.getInt("FacturarPorDefecto") != 0);
                cfg.setAlicuotaIvaDefault(SqliteDateUtil.getDecimal(rs, "AlicuotaIvaDefault"));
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
                INSERT INTO ArcaConfig (
                    Id, Habilitado, Ambiente, CuitEmisor, RazonSocial, DomicilioComercial,
                    CondicionIvaEmisor, PuntoVenta, CertificadoPath, ClavePrivadaPath,
                    CertificadoPassword, TopeConsumidorFinal, FacturarPorDefecto, AlicuotaIvaDefault
                ) VALUES (1, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT(Id) DO UPDATE SET
                    Habilitado = excluded.Habilitado,
                    Ambiente = excluded.Ambiente,
                    CuitEmisor = excluded.CuitEmisor,
                    RazonSocial = excluded.RazonSocial,
                    DomicilioComercial = excluded.DomicilioComercial,
                    CondicionIvaEmisor = excluded.CondicionIvaEmisor,
                    PuntoVenta = excluded.PuntoVenta,
                    CertificadoPath = excluded.CertificadoPath,
                    ClavePrivadaPath = excluded.ClavePrivadaPath,
                    CertificadoPassword = excluded.CertificadoPassword,
                    TopeConsumidorFinal = excluded.TopeConsumidorFinal,
                    FacturarPorDefecto = excluded.FacturarPorDefecto,
                    AlicuotaIvaDefault = excluded.AlicuotaIvaDefault;
                """;
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, config.isHabilitado() ? 1 : 0);
            ps.setString(2, config.getAmbiente().getCode());
            ps.setString(3, config.getCuitEmisor());
            ps.setString(4, config.getRazonSocial());
            ps.setString(5, config.getDomicilioComercial());
            ps.setString(6, config.getCondicionIvaEmisor().getCode());
            ps.setInt(7, config.getPuntoVenta());
            ps.setString(8, config.getCertificadoPath());
            ps.setString(9, config.getClavePrivadaPath());
            ps.setString(10, config.getCertificadoPassword());
            ps.setDouble(11, config.getTopeConsumidorFinal().doubleValue());
            ps.setInt(12, config.isFacturarPorDefecto() ? 1 : 0);
            ps.setDouble(13, config.getAlicuotaIvaDefault().doubleValue());
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessException("Error al guardar configuración ARCA: " + ex.getMessage(), ex);
        }
    }

    @Override
    public Optional<ArcaToken> findToken(String serviceName, String ambiente) {
        String sql = """
                SELECT ServiceName, Ambiente, Token, Sign, GenerationTime, ExpirationTime
                FROM ArcaTokenCache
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
                INSERT INTO ArcaTokenCache (ServiceName, Ambiente, Token, Sign, GenerationTime, ExpirationTime)
                VALUES (?, ?, ?, ?, ?, ?)
                ON CONFLICT(ServiceName, Ambiente) DO UPDATE SET
                    Token = excluded.Token,
                    Sign = excluded.Sign,
                    GenerationTime = excluded.GenerationTime,
                    ExpirationTime = excluded.ExpirationTime;
                """;
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, token.serviceName());
            ps.setString(2, token.ambiente());
            ps.setString(3, token.token());
            ps.setString(4, token.sign());
            ps.setString(5, token.generationTime().toString());
            ps.setString(6, token.expirationTime().toString());
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessException("Error al guardar token ARCA: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void clearTokenCache() {
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM ArcaTokenCache;")) {
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessException("Error al limpiar caché de tokens ARCA: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void enqueuePendingInvoice(ArcaPendingInvoice pending) {
        String sql = """
                INSERT INTO FacturaColaPendiente (
                    VentaId, CuitReceptor, DocTipoReceptor, CondicionIvaReceptorId,
                    ClienteNombre, ImporteTotal, Intentos, UltimoError, Estado, FechaCreacion, UltimoIntento
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT(VentaId) DO UPDATE SET
                    Intentos = excluded.Intentos,
                    UltimoError = excluded.UltimoError,
                    Estado = excluded.Estado,
                    UltimoIntento = excluded.UltimoIntento;
                """;
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            String now = SqliteDateUtil.formatDateTime(LocalDateTime.now());
            ps.setString(1, pending.getVentaId());
            ps.setString(2, pending.getCuitReceptor());
            ps.setInt(3, pending.getDocTipoReceptor());
            ps.setInt(4, pending.getCondicionIvaReceptorId());
            ps.setString(5, pending.getClienteNombre());
            ps.setDouble(6, pending.getImporteTotal().doubleValue());
            ps.setInt(7, pending.getIntentos());
            ps.setString(8, pending.getUltimoError());
            ps.setString(9, pending.getEstado());
            ps.setString(10, pending.getFechaCreacion() != null ? SqliteDateUtil.formatDateTime(pending.getFechaCreacion()) : now);
            ps.setString(11, now);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessException("Error al encolar factura pendiente: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<ArcaPendingInvoice> findPendingInvoices(boolean includeErrors) {
        String sql = includeErrors
                ? "SELECT * FROM FacturaColaPendiente WHERE Estado IN ('PENDIENTE', 'ERROR_FISCAL') ORDER BY Id ASC;"
                : "SELECT * FROM FacturaColaPendiente WHERE Estado = 'PENDIENTE' ORDER BY Id ASC;";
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
        String sql = "SELECT * FROM FacturaColaPendiente WHERE VentaId = ?;";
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
                UPDATE FacturaColaPendiente
                SET Intentos = Intentos + 1, Estado = ?, UltimoError = ?, UltimoIntento = ?
                WHERE VentaId = ?;
                """;
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nuevoEstado);
            ps.setString(2, ultimoError != null ? ultimoError : "");
            ps.setString(3, SqliteDateUtil.formatDateTime(LocalDateTime.now()));
            ps.setString(4, ventaId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessException("Error al actualizar intento de factura pendiente: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void markPendingCompleted(String ventaId) {
        String sql = "UPDATE FacturaColaPendiente SET Estado = 'COMPLETADA', UltimoError = '', UltimoIntento = ? WHERE VentaId = ?;";
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, SqliteDateUtil.formatDateTime(LocalDateTime.now()));
            ps.setString(2, ventaId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessException("Error al completar factura pendiente: " + ex.getMessage(), ex);
        }
    }

    @Override
    public int countPendingInvoices() {
        String sql = "SELECT COUNT(*) FROM FacturaColaPendiente WHERE Estado IN ('PENDIENTE', 'ERROR_FISCAL');";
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
        p.setImporteTotal(SqliteDateUtil.getDecimal(rs, "ImporteTotal"));
        p.setIntentos(rs.getInt("Intentos"));
        p.setUltimoError(rs.getString("UltimoError"));
        p.setEstado(rs.getString("Estado"));
        p.setFechaCreacion(SqliteDateUtil.parseDateTime(rs.getString("FechaCreacion")));
        p.setUltimoIntento(SqliteDateUtil.parseDateTime(rs.getString("UltimoIntento")));
        return p;
    }
}
