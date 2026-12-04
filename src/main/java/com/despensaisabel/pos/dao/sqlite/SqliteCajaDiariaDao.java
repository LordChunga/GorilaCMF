package com.despensaisabel.pos.dao.sqlite;

import com.despensaisabel.pos.config.DatabaseConfig;
import com.despensaisabel.pos.dao.CajaDiariaDao;
import com.despensaisabel.pos.dao.DataAccessException;
import com.despensaisabel.pos.model.CajaCierre;
import com.despensaisabel.pos.model.CajaMovimiento;
import com.despensaisabel.pos.model.CajaResumenDia;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SqliteCajaDiariaDao implements CajaDiariaDao {

    private final DatabaseConfig databaseConfig;

    public SqliteCajaDiariaDao(DatabaseConfig databaseConfig) {
        this.databaseConfig = databaseConfig;
    }

    @Override
    public Optional<BigDecimal> findMontoInicial(LocalDate fecha) {
        String sql = "SELECT MontoInicial FROM CajaDiaria WHERE Fecha = ?;";
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, SqliteDateUtil.formatDate(fecha));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(SqliteDateUtil.getDecimal(rs, "MontoInicial")) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Error al consultar la caja inicial: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void saveMontoInicial(LocalDate fecha, BigDecimal monto) {
        String sql = """
                INSERT INTO CajaDiaria (Fecha, MontoInicial) VALUES (?, ?)
                ON CONFLICT(Fecha) DO UPDATE SET MontoInicial = excluded.MontoInicial;
                """;
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, SqliteDateUtil.formatDate(fecha));
            ps.setDouble(2, monto.doubleValue());
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessException("Error al guardar el monto inicial de caja: " + ex.getMessage(), ex);
        }
    }

    @Override
    public BigDecimal getTotalVentasEfectivo(LocalDate fecha) {
        String dateStr = SqliteDateUtil.formatDate(fecha);
        String sql = """
                SELECT
                    COALESCE((
                        SELECT SUM(vp.Monto)
                        FROM VentasPagos vp
                        INNER JOIN Ventas v ON v.Id = vp.VentaId
                        WHERE date(v.Fecha) = date(?)
                          AND vp.MetodoPago = 'Efectivo'
                          AND v.Estado <> 'Cancelada'
                    ), 0)
                    +
                    COALESCE((
                        SELECT SUM(v.Total)
                        FROM Ventas v
                        WHERE date(v.Fecha) = date(?)
                          AND v.MetodoPago = 'Efectivo'
                          AND v.Estado = 'Completada'
                          AND NOT EXISTS (SELECT 1 FROM VentasPagos vp WHERE vp.VentaId = v.Id)
                    ), 0);
                """;
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, dateStr);
            ps.setString(2, dateStr);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? SqliteDateUtil.getDecimal(rs, 1) : BigDecimal.ZERO;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Error al calcular ventas en efectivo: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void addMovimiento(CajaMovimiento movimiento) {
        String sql = "INSERT INTO CajaMovimientos (Fecha, Tipo, Concepto, Monto, Usuario) VALUES (?, ?, ?, ?, ?);";
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, SqliteDateUtil.formatDateTime(LocalDateTime.now()));
            ps.setString(2, movimiento.getTipo());
            ps.setString(3, movimiento.getConcepto());
            ps.setDouble(4, movimiento.getMonto().doubleValue());
            ps.setString(5, movimiento.getUsuario());
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessException("Error al registrar movimiento de caja: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<CajaMovimiento> findMovimientosByDate(LocalDate fecha) {
        String sql = "SELECT Id, Fecha, Tipo, Concepto, Monto, Usuario FROM CajaMovimientos WHERE date(Fecha) = date(?) ORDER BY Fecha DESC;";
        List<CajaMovimiento> list = new ArrayList<>();
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, SqliteDateUtil.formatDate(fecha));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    CajaMovimiento m = new CajaMovimiento();
                    m.setId(rs.getInt("Id"));
                    m.setFecha(SqliteDateUtil.parseDateTime(rs.getString("Fecha")));
                    m.setTipo(rs.getString("Tipo"));
                    m.setConcepto(rs.getString("Concepto"));
                    m.setMonto(SqliteDateUtil.getDecimal(rs, "Monto"));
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
        BigDecimal ventasOtros = getTotalVentasOtrosMedios(fecha, ventasEfectivo);
        BigDecimal ingresos = sumMovimientos(fecha, "Ingreso");
        BigDecimal egresos = sumMovimientos(fecha, "Egreso");
        return new CajaResumenDia(montoInicial, ventasEfectivo, ventasOtros, ingresos, egresos);
    }

    @Override
    public void saveCierre(CajaCierre cierre) {
        String sql = """
                INSERT INTO CajaCierres
                    (Fecha, FechaCierre, MontoInicial, VentasEfectivo, VentasOtrosMedios, TotalIngresos, TotalEgresos,
                     EfectivoEsperado, EfectivoContado, Diferencia, Observaciones)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?);
                """;
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, SqliteDateUtil.formatDate(cierre.getFecha()));
            ps.setString(2, SqliteDateUtil.formatDateTime(LocalDateTime.now()));
            ps.setDouble(3, cierre.getMontoInicial().doubleValue());
            ps.setDouble(4, cierre.getVentasEfectivo().doubleValue());
            ps.setDouble(5, cierre.getVentasOtrosMedios().doubleValue());
            ps.setDouble(6, cierre.getTotalIngresos().doubleValue());
            ps.setDouble(7, cierre.getTotalEgresos().doubleValue());
            ps.setDouble(8, cierre.getEfectivoEsperado().doubleValue());
            ps.setDouble(9, cierre.getEfectivoContado().doubleValue());
            ps.setDouble(10, cierre.getDiferencia().doubleValue());
            ps.setString(11, cierre.getObservaciones());
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessException("Error al guardar cierre de caja: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<CajaCierre> findHistorialCierres() {
        String sql = """
                SELECT Id, Fecha, FechaCierre, MontoInicial, VentasEfectivo, VentasOtrosMedios,
                       TotalIngresos, TotalEgresos, EfectivoEsperado, EfectivoContado, Diferencia, Observaciones
                FROM CajaCierres
                ORDER BY FechaCierre DESC
                LIMIT 60;
                """;
        List<CajaCierre> list = new ArrayList<>();
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                CajaCierre c = new CajaCierre();
                c.setId(rs.getInt("Id"));
                c.setFecha(SqliteDateUtil.parseDate(rs.getString("Fecha")));
                c.setFechaCierre(SqliteDateUtil.parseDateTime(rs.getString("FechaCierre")));
                c.setMontoInicial(SqliteDateUtil.getDecimal(rs, "MontoInicial"));
                c.setVentasEfectivo(SqliteDateUtil.getDecimal(rs, "VentasEfectivo"));
                c.setVentasOtrosMedios(SqliteDateUtil.getDecimal(rs, "VentasOtrosMedios"));
                c.setTotalIngresos(SqliteDateUtil.getDecimal(rs, "TotalIngresos"));
                c.setTotalEgresos(SqliteDateUtil.getDecimal(rs, "TotalEgresos"));
                c.setEfectivoEsperado(SqliteDateUtil.getDecimal(rs, "EfectivoEsperado"));
                c.setEfectivoContado(SqliteDateUtil.getDecimal(rs, "EfectivoContado"));
                c.setDiferencia(SqliteDateUtil.getDecimal(rs, "Diferencia"));
                c.setObservaciones(rs.getString("Observaciones"));
                list.add(c);
            }
            return list;
        } catch (SQLException ex) {
            throw new DataAccessException("Error al consultar cierres de caja: " + ex.getMessage(), ex);
        }
    }

    private BigDecimal getTotalVentasOtrosMedios(LocalDate fecha, BigDecimal efectivo) {
        String sql = "SELECT COALESCE(SUM(Total), 0) FROM Ventas WHERE date(Fecha) = date(?) AND Estado = 'Completada';";
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, SqliteDateUtil.formatDate(fecha));
            try (ResultSet rs = ps.executeQuery()) {
                BigDecimal totalAll = rs.next() ? SqliteDateUtil.getDecimal(rs, 1) : BigDecimal.ZERO;
                return totalAll.subtract(efectivo).max(BigDecimal.ZERO);
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Error al calcular otros medios de pago: " + ex.getMessage(), ex);
        }
    }

    private BigDecimal sumMovimientos(LocalDate fecha, String tipo) {
        String sql = "SELECT COALESCE(SUM(Monto), 0) FROM CajaMovimientos WHERE date(Fecha) = date(?) AND Tipo = ?;";
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, SqliteDateUtil.formatDate(fecha));
            ps.setString(2, tipo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? SqliteDateUtil.getDecimal(rs, 1) : BigDecimal.ZERO;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Error al sumar movimientos de caja: " + ex.getMessage(), ex);
        }
    }
}
