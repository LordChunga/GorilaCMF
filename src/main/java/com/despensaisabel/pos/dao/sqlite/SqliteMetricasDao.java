package com.despensaisabel.pos.dao.sqlite;

import com.despensaisabel.pos.config.DatabaseConfig;
import com.despensaisabel.pos.dao.DataAccessException;
import com.despensaisabel.pos.dao.MetricasDao;
import com.despensaisabel.pos.model.CategoryValuePoint;
import com.despensaisabel.pos.model.DailySalesPoint;
import com.despensaisabel.pos.model.MetricasKpis;
import com.despensaisabel.pos.model.ProductProfitPoint;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SqliteMetricasDao implements MetricasDao {

    private static final DateTimeFormatter SHORT_DAY = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("yyyy-MM");

    private final DatabaseConfig databaseConfig;

    public SqliteMetricasDao(DatabaseConfig databaseConfig) {
        this.databaseConfig = databaseConfig;
    }

    @Override
    public MetricasKpis getKpis() {
        MetricasKpis kpis = new MetricasKpis();
        String totalVentasSql = "SELECT COUNT(*) FROM Ventas WHERE Estado = 'Completada';";
        String ingresosSql = "SELECT COALESCE(SUM(Total), 0) FROM Ventas WHERE Estado = 'Completada';";
        String metodoSql = "SELECT MetodoPago FROM Ventas WHERE Estado = 'Completada' GROUP BY MetodoPago ORDER BY COUNT(*) DESC LIMIT 1;";
        String popularSql = """
                SELECT d.ProductoNombre
                FROM VentasDetalle d
                INNER JOIN Ventas v ON v.Id = d.VentaId
                WHERE v.Estado = 'Completada'
                GROUP BY d.ProductoNombre
                ORDER BY SUM(d.Cantidad) DESC
                LIMIT 1;
                """;

        try (Connection conn = databaseConfig.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(totalVentasSql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    kpis.setTotalVentas(rs.getInt(1));
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(ingresosSql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    kpis.setIngresosTotales(SqliteDateUtil.getDecimal(rs, 1));
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(metodoSql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    kpis.setMetodoPagoMasUsado(rs.getString(1));
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(popularSql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    kpis.setProductoMasPopular(rs.getString(1));
                }
            }
            return kpis;
        } catch (SQLException ex) {
            throw new DataAccessException("Error al calcular KPIs de métricas: " + ex.getMessage(), ex);
        }
    }

    @Override
    public BigDecimal getIngresosPorFecha(LocalDate fecha, boolean mensual) {
        String sql = mensual
                ? "SELECT COALESCE(SUM(Total), 0) FROM Ventas WHERE Estado = 'Completada' AND strftime('%Y-%m', Fecha) = ?;"
                : "SELECT COALESCE(SUM(Total), 0) FROM Ventas WHERE Estado = 'Completada' AND date(Fecha) = date(?);";
        String param = mensual ? fecha.format(MONTH_FMT) : SqliteDateUtil.formatDate(fecha);
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? SqliteDateUtil.getDecimal(rs, 1) : BigDecimal.ZERO;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Error al obtener ingresos: " + ex.getMessage(), ex);
        }
    }

    @Override
    public BigDecimal getGananciaNetaPorFecha(LocalDate fecha, boolean mensual) {
        String costExpr = "CASE WHEN d.UnitType = 'Gramo' THEN d.CostoUnitario * (d.Cantidad / 100.0) ELSE d.CostoUnitario * d.Cantidad END";
        String sql = mensual
                ? "SELECT COALESCE(SUM(d.Subtotal - (" + costExpr + ")), 0) FROM VentasDetalle d INNER JOIN Ventas v ON v.Id = d.VentaId WHERE v.Estado = 'Completada' AND strftime('%Y-%m', v.Fecha) = ?;"
                : "SELECT COALESCE(SUM(d.Subtotal - (" + costExpr + ")), 0) FROM VentasDetalle d INNER JOIN Ventas v ON v.Id = d.VentaId WHERE v.Estado = 'Completada' AND date(v.Fecha) = date(?);";
        String param = mensual ? fecha.format(MONTH_FMT) : SqliteDateUtil.formatDate(fecha);
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? SqliteDateUtil.getDecimal(rs, 1) : BigDecimal.ZERO;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Error al calcular ganancia neta: " + ex.getMessage(), ex);
        }
    }

    @Override
    public BigDecimal getGastosComprasPorFecha(LocalDate fecha, boolean mensual) {
        String sql = mensual
                ? "SELECT COALESCE(SUM(Total), 0) FROM Compras WHERE strftime('%Y-%m', Fecha) = ?;"
                : "SELECT COALESCE(SUM(Total), 0) FROM Compras WHERE date(Fecha) = date(?);";
        String param = mensual ? fecha.format(MONTH_FMT) : SqliteDateUtil.formatDate(fecha);
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? SqliteDateUtil.getDecimal(rs, 1) : BigDecimal.ZERO;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Error al calcular gastos en compras: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<DailySalesPoint> getDailySalesLastDays(int days) {
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(Math.max(1, days - 1));
        String sql = """
                SELECT date(Fecha) AS Dia, COALESCE(SUM(Total), 0) AS TotalDia, COUNT(*) AS Cant
                FROM Ventas
                WHERE Estado = 'Completada'
                  AND date(Fecha) >= date(?)
                  AND date(Fecha) <= date(?)
                GROUP BY date(Fecha)
                ORDER BY Dia ASC;
                """;
        Map<LocalDate, DailySalesPoint> byDate = new HashMap<>();
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, SqliteDateUtil.formatDate(start));
            ps.setString(2, SqliteDateUtil.formatDate(end));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    LocalDate dia = SqliteDateUtil.parseDate(rs.getString("Dia"));
                    if (dia != null) {
                        byDate.put(dia, new DailySalesPoint(
                                dia.format(SHORT_DAY),
                                SqliteDateUtil.getDecimal(rs, "TotalDia"),
                                rs.getInt("Cant")));
                    }
                }
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Error al consultar ventas diarias: " + ex.getMessage(), ex);
        }

        List<DailySalesPoint> filled = new ArrayList<>();
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            filled.add(byDate.getOrDefault(d, new DailySalesPoint(d.format(SHORT_DAY), BigDecimal.ZERO, 0)));
        }
        return filled;
    }

    @Override
    public List<CategoryValuePoint> getSalesByPaymentMethod() {
        String sql = "SELECT MetodoPago, COALESCE(SUM(Total), 0) AS Monto FROM Ventas WHERE Estado = 'Completada' GROUP BY MetodoPago ORDER BY Monto DESC;";
        List<CategoryValuePoint> list = new ArrayList<>();
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new CategoryValuePoint(rs.getString("MetodoPago"), SqliteDateUtil.getDecimal(rs, "Monto")));
            }
            return list;
        } catch (SQLException ex) {
            throw new DataAccessException("Error al agrupar ventas por método de pago: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<CategoryValuePoint> getTopProducts(int limit) {
        String sql = """
                SELECT d.ProductoNombre, COALESCE(SUM(d.Subtotal), 0) AS Monto
                FROM VentasDetalle d
                INNER JOIN Ventas v ON v.Id = d.VentaId
                WHERE v.Estado = 'Completada'
                GROUP BY d.ProductoNombre
                ORDER BY Monto DESC
                LIMIT ?;
                """;
        List<CategoryValuePoint> list = new ArrayList<>();
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, Math.max(1, limit));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new CategoryValuePoint(rs.getString("ProductoNombre"), SqliteDateUtil.getDecimal(rs, "Monto")));
                }
            }
            return list;
        } catch (SQLException ex) {
            throw new DataAccessException("Error al consultar top de productos: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<ProductProfitPoint> getTopProfitProducts(int limit) {
        String costExpr = "CASE WHEN d.UnitType = 'Gramo' THEN d.CostoUnitario * (d.Cantidad / 100.0) ELSE d.CostoUnitario * d.Cantidad END";
        String sql = """
                SELECT
                    d.ProductoNombre,
                    COALESCE(SUM(d.Cantidad), 0) AS CantidadTotal,
                    COALESCE(SUM(d.Subtotal), 0) AS Ingresos,
                    COALESCE(SUM(%s), 0) AS CostoTotal,
                    COALESCE(SUM(d.Subtotal - (%s)), 0) AS GananciaNeta
                FROM VentasDetalle d
                INNER JOIN Ventas v ON v.Id = d.VentaId
                WHERE v.Estado = 'Completada'
                GROUP BY d.ProductoNombre
                ORDER BY GananciaNeta DESC
                LIMIT ?;
                """.formatted(costExpr, costExpr);

        List<ProductProfitPoint> list = new ArrayList<>();
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, Math.max(1, limit));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new ProductProfitPoint(
                            rs.getString("ProductoNombre"),
                            SqliteDateUtil.getDecimalQty(rs, "CantidadTotal"),
                            SqliteDateUtil.getDecimal(rs, "Ingresos"),
                            SqliteDateUtil.getDecimal(rs, "CostoTotal"),
                            SqliteDateUtil.getDecimal(rs, "GananciaNeta")
                    ));
                }
            }
            return list;
        } catch (SQLException ex) {
            throw new DataAccessException("Error al consultar productos con más ganancia: " + ex.getMessage(), ex);
        }
    }
}
