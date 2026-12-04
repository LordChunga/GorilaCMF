package com.despensaisabel.pos.dao.sqlserver;

import com.despensaisabel.pos.config.DatabaseConfig;
import com.despensaisabel.pos.dao.CajaDiariaDao;
import com.despensaisabel.pos.dao.DataAccessException;
import com.despensaisabel.pos.model.CajaCierre;
import com.despensaisabel.pos.model.CajaMovimiento;
import com.despensaisabel.pos.model.CajaResumenDia;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SqlServerCajaDiariaDao implements CajaDiariaDao {

    private final DatabaseConfig databaseConfig;

    public SqlServerCajaDiariaDao(DatabaseConfig databaseConfig) {
        this.databaseConfig = databaseConfig;
    }

    @Override
    public Optional<BigDecimal> findMontoInicial(LocalDate fecha) {
        String sql = "SELECT MontoInicial FROM dbo.CajaDiaria WHERE Fecha = ?;";
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(fecha));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.ofNullable(rs.getBigDecimal("MontoInicial"));
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Error al consultar la caja inicial: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void saveMontoInicial(LocalDate fecha, BigDecimal monto) {
        String sql = """
                MERGE dbo.CajaDiaria AS target
                USING (SELECT ? AS Fecha, ? AS MontoInicial) AS source
                ON (target.Fecha = source.Fecha)
                WHEN MATCHED THEN
                    UPDATE SET MontoInicial = source.MontoInicial
                WHEN NOT MATCHED THEN
                    INSERT (Fecha, MontoInicial) VALUES (source.Fecha, source.MontoInicial);
                """;
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(fecha));
            ps.setBigDecimal(2, monto);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessException("Error al guardar el monto inicial de caja: " + ex.getMessage(), ex);
        }
    }

    @Override
    public BigDecimal getTotalVentasEfectivo(LocalDate fecha) {
        // Suma pagos en efectivo desde VentasPagos (soporta pago mixto) + ventas legacy sin filas en VentasPagos
        String sql = """
                SELECT
                    ISNULL((
                        SELECT SUM(vp.Monto)
                        FROM dbo.VentasPagos vp
                        INNER JOIN dbo.Ventas v ON v.Id = vp.VentaId
                        WHERE CAST(v.Fecha AS DATE) = ?
                          AND vp.MetodoPago = N'Efectivo'
                          AND v.Estado <> N'Cancelada'
                    ), 0)
                    +
                    ISNULL((
                        SELECT SUM(v.Total)
                        FROM dbo.Ventas v
                        WHERE CAST(v.Fecha AS DATE) = ?
                          AND v.MetodoPago = N'Efectivo'
                          AND v.Estado = N'Completada'
                          AND NOT EXISTS (SELECT 1 FROM dbo.VentasPagos vp WHERE vp.VentaId = v.Id)
                    ), 0);
                """;
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            Date d = Date.valueOf(fecha);
            ps.setDate(1, d);
            ps.setDate(2, d);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Error al calcular ventas en efectivo: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void addMovimiento(CajaMovimiento movimiento) {
        String sql = "INSERT INTO dbo.CajaMovimientos (Tipo, Concepto, Monto, Usuario) VALUES (?, ?, ?, ?);";
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, movimiento.getTipo());
            ps.setString(2, movimiento.getConcepto());
            ps.setBigDecimal(3, movimiento.getMonto());
            ps.setString(4, movimiento.getUsuario());
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessException("Error al registrar movimiento de caja: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<CajaMovimiento> findMovimientosByDate(LocalDate fecha) {
        String sql = """
                SELECT Id, Fecha, Tipo, Concepto, Monto, Usuario
                FROM dbo.CajaMovimientos
                WHERE CAST(Fecha AS DATE) = ?
                ORDER BY Fecha DESC;
                """;
        List<CajaMovimiento> list = new ArrayList<>();
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(fecha));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    CajaMovimiento m = new CajaMovimiento();
                    m.setId(rs.getInt("Id"));
                    Timestamp ts = rs.getTimestamp("Fecha");
                    if (ts != null) {
                        m.setFecha(ts.toLocalDateTime());
                    }
                    m.setTipo(rs.getString("Tipo"));
                    m.setConcepto(rs.getString("Concepto"));
                    m.setMonto(rs.getBigDecimal("Monto"));
                    m.setUsuario(rs.getString("Usuario"));
                    list.add(m);
                }
            }
            return list;
        } catch (SQLException ex) {
            throw new DataAccessException("Error al listar movimientos de caja: " + ex.getMessage(), ex);
        }
    }

    @Override
    public CajaResumenDia getResumenDia(LocalDate fecha) {
        BigDecimal montoInicial = findMontoInicial(fecha).orElse(BigDecimal.ZERO);
        BigDecimal ventasEfectivo = getTotalVentasEfectivo(fecha);
        BigDecimal ventasOtros = getTotalVentasOtrosMedios(fecha);
        BigDecimal ingresos = sumMovimientos(fecha, "Ingreso");
        BigDecimal egresos = sumMovimientos(fecha, "Egreso");
        return new CajaResumenDia(montoInicial, ventasEfectivo, ventasOtros, ingresos, egresos);
    }

    @Override
    public void saveCierre(CajaCierre cierre) {
        String sql = """
                INSERT INTO dbo.CajaCierres
                    (Fecha, MontoInicial, VentasEfectivo, VentasOtrosMedios, TotalIngresos, TotalEgresos,
                     EfectivoEsperado, EfectivoContado, Diferencia, Observaciones)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?);
                """;
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(cierre.getFecha()));
            ps.setBigDecimal(2, cierre.getMontoInicial());
            ps.setBigDecimal(3, cierre.getVentasEfectivo());
            ps.setBigDecimal(4, cierre.getVentasOtrosMedios());
            ps.setBigDecimal(5, cierre.getTotalIngresos());
            ps.setBigDecimal(6, cierre.getTotalEgresos());
            ps.setBigDecimal(7, cierre.getEfectivoEsperado());
            ps.setBigDecimal(8, cierre.getEfectivoContado());
            ps.setBigDecimal(9, cierre.getDiferencia());
            ps.setString(10, cierre.getObservaciones());
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessException("Error al guardar cierre de caja: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<CajaCierre> findHistorialCierres() {
        String sql = """
                SELECT TOP 60 Id, Fecha, FechaCierre, MontoInicial, VentasEfectivo, VentasOtrosMedios,
                       TotalIngresos, TotalEgresos, EfectivoEsperado, EfectivoContado, Diferencia, Observaciones
                FROM dbo.CajaCierres
                ORDER BY FechaCierre DESC;
                """;
        List<CajaCierre> list = new ArrayList<>();
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                CajaCierre c = new CajaCierre();
                c.setId(rs.getInt("Id"));
                Date d = rs.getDate("Fecha");
                if (d != null) {
                    c.setFecha(d.toLocalDate());
                }
                Timestamp ts = rs.getTimestamp("FechaCierre");
                if (ts != null) {
                    c.setFechaCierre(ts.toLocalDateTime());
                }
                c.setMontoInicial(rs.getBigDecimal("MontoInicial"));
                c.setVentasEfectivo(rs.getBigDecimal("VentasEfectivo"));
                c.setVentasOtrosMedios(rs.getBigDecimal("VentasOtrosMedios"));
                c.setTotalIngresos(rs.getBigDecimal("TotalIngresos"));
                c.setTotalEgresos(rs.getBigDecimal("TotalEgresos"));
                c.setEfectivoEsperado(rs.getBigDecimal("EfectivoEsperado"));
                c.setEfectivoContado(rs.getBigDecimal("EfectivoContado"));
                c.setDiferencia(rs.getBigDecimal("Diferencia"));
                c.setObservaciones(rs.getString("Observaciones"));
                list.add(c);
            }
            return list;
        } catch (SQLException ex) {
            throw new DataAccessException("Error al consultar cierres de caja: " + ex.getMessage(), ex);
        }
    }

    private BigDecimal getTotalVentasOtrosMedios(LocalDate fecha) {
        String sql = """
                SELECT ISNULL(SUM(Total), 0)
                FROM dbo.Ventas
                WHERE CAST(Fecha AS DATE) = ?
                  AND Estado = N'Completada';
                """;
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(fecha));
            try (ResultSet rs = ps.executeQuery()) {
                BigDecimal totalAll = rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
                BigDecimal otros = totalAll.subtract(getTotalVentasEfectivo(fecha));
                return otros.compareTo(BigDecimal.ZERO) > 0 ? otros : BigDecimal.ZERO;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Error al calcular otros medios de pago: " + ex.getMessage(), ex);
        }
    }

    private BigDecimal sumMovimientos(LocalDate fecha, String tipo) {
        String sql = """
                SELECT ISNULL(SUM(Monto), 0)
                FROM dbo.CajaMovimientos
                WHERE CAST(Fecha AS DATE) = ? AND Tipo = ?;
                """;
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(fecha));
            ps.setString(2, tipo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Error al sumar movimientos de caja: " + ex.getMessage(), ex);
        }
    }
}
