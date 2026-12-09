package com.despensaisabel.pos.dao.sqlserver;

import com.despensaisabel.pos.config.DatabaseConfig;
import com.despensaisabel.pos.dao.DataAccessException;
import com.despensaisabel.pos.dao.MetricasDao;
import com.despensaisabel.pos.model.CategoryValuePoint;
import com.despensaisabel.pos.model.DailySalesPoint;
import com.despensaisabel.pos.model.MetricasKpis;
import com.despensaisabel.pos.model.ProductProfitPoint;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SqlServerMetricasDao implements MetricasDao {

    private static final DateTimeFormatter SHORT_DAY = DateTimeFormatter.ofPattern("dd/MM");

    private final DatabaseConfig databaseConfig;

    public SqlServerMetricasDao(DatabaseConfig databaseConfig) {
        this.databaseConfig = databaseConfig;
    }

    @Override
    public MetricasKpis getKpis() {
        MetricasKpis kpis = new MetricasKpis();
        String totalVentasSql = "SELECT COUNT(*) FROM dbo.Ventas WHERE Estado = N'Completada';";
        String ingresosSql = "SELECT ISNULL(SUM(Total), 0) FROM dbo.Ventas WHERE Estado = N'Completada';";
        String metodoSql = """
                SELECT TOP 1 MetodoPago
                FROM dbo.Ventas
                WHERE Estado = N'Completada'
                GROUP BY MetodoPago
                ORDER BY COUNT(*) DESC;
                """;
        String popularSql = """
                SELECT TOP 1 d.ProductoNombre
                FROM dbo.VentasDetalle d
                INNER JOIN dbo.Ventas v ON v.Id = d.VentaId
                WHERE v.Estado = N'Completada'
                GROUP BY d.ProductoNombre
                ORDER BY SUM(d.Cantidad) DESC;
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
                    kpis.setIngresosTotales(rs.getBigDecimal(1));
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
                ? "SELECT ISNULL(SUM(Total), 0) FROM dbo.Ventas WHERE Estado = N'Completada' AND YEAR(Fecha) = ? AND MONTH(Fecha) = ?;"
                : "SELECT ISNULL(SUM(Total), 0) FROM dbo.Ventas WHERE Estado = N'Completada' AND CAST(Fecha AS DATE) = ?;";

        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (mensual) {
                ps.setInt(1, fecha.getYear());
                ps.setInt(2, fecha.getMonthValue());
            } else {
                ps.setDate(1, Date.valueOf(fecha));
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Error al obtener ingresos por período: " + ex.getMessage(), ex);
        }
    }

    @Override
    public BigDecimal getGananciaNetaPorFecha(LocalDate fecha, boolean mensual) {
        // Corrección #9: cuando UnitType = 'Gramo', el costo unitario corresponde a 100g
        String costExpr = """
                CASE WHEN d.UnitType = N'Gramo'
                     THEN d.CostoUnitario * (d.Cantidad / 100.0)
                     ELSE d.CostoUnitario * d.Cantidad
                END
                """;
        String sql = mensual
                ? "SELECT ISNULL(SUM(d.Subtotal - (" + costExpr + ")), 0) "
                  + "FROM dbo.VentasDetalle d INNER JOIN dbo.Ventas v ON v.Id = d.VentaId "
                  + "WHERE v.Estado = N'Completada' AND YEAR(v.Fecha) = ? AND MONTH(v.Fecha) = ?;"
                : "SELECT ISNULL(SUM(d.Subtotal - (" + costExpr + ")), 0) "
                  + "FROM dbo.VentasDetalle d INNER JOIN dbo.Ventas v ON v.Id = d.VentaId "
                  + "WHERE v.Estado = N'Completada' AND CAST(v.Fecha AS DATE) = ?;";

        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (mensual) {
                ps.setInt(1, fecha.getYear());
                ps.setInt(2, fecha.getMonthValue());
            } else {
                ps.setDate(1, Date.valueOf(fecha));
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Error al calcular ganancia neta: " + ex.getMessage(), ex);
        }
    }

    @Override
    public BigDecimal getGastosComprasPorFecha(LocalDate fecha, boolean mensual) {
        String sql = mensual
                ? "SELECT ISNULL(SUM(Total), 0) FROM dbo.Compras WHERE YEAR(Fecha) = ? AND MONTH(Fecha) = ?;"
                : "SELECT ISNULL(SUM(Total), 0) FROM dbo.Compras WHERE CAST(Fecha AS DATE) = ?;";

        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (mensual) {
                ps.setInt(1, fecha.getYear());
                ps.setInt(2, fecha.getMonthValue());
            } else {
                ps.setDate(1, Date.valueOf(fecha));
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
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
                SELECT CAST(Fecha AS DATE) AS Dia, ISNULL(SUM(Total), 0) AS TotalDia, COUNT(*) AS Cant
                FROM dbo.Ventas
                WHERE Estado = N'Completada'
                  AND CAST(Fecha AS DATE) >= ?
                  AND CAST(Fecha AS DATE) <= ?
                GROUP BY CAST(Fecha AS DATE)
                ORDER BY Dia ASC;
                """;

        Map<LocalDate, DailySalesPoint> byDate = new HashMap<>();
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(start));
            ps.setDate(2, Date.valueOf(end));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    LocalDate dia = rs.getDate("Dia").toLocalDate();
                    byDate.put(dia, new DailySalesPoint(
                            dia.format(SHORT_DAY),
                            rs.getBigDecimal("TotalDia"),
                            rs.getInt("Cant")));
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
        String sql = """
                SELECT MetodoPago, ISNULL(SUM(Total), 0) AS Monto
                FROM dbo.Ventas
                WHERE Estado = N'Completada'
                GROUP BY MetodoPago
                ORDER BY Monto DESC;
                """;
        List<CategoryValuePoint> list = new ArrayList<>();
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new CategoryValuePoint(rs.getString("MetodoPago"), rs.getBigDecimal("Monto")));
            }
            return list;
        } catch (SQLException ex) {
            throw new DataAccessException("Error al agrupar ventas por método de pago: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<CategoryValuePoint> getTopProducts(int limit) {
        String sql = """
                SELECT TOP (?) d.ProductoNombre, ISNULL(SUM(d.Subtotal), 0) AS Monto
                FROM dbo.VentasDetalle d
                INNER JOIN dbo.Ventas v ON v.Id = d.VentaId
                WHERE v.Estado = N'Completada'
                GROUP BY d.ProductoNombre
                ORDER BY Monto DESC;
                """;
        List<CategoryValuePoint> list = new ArrayList<>();
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, Math.max(1, limit));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new CategoryValuePoint(rs.getString("ProductoNombre"), rs.getBigDecimal("Monto")));
                }
            }
            return list;
        } catch (SQLException ex) {
            throw new DataAccessException("Error al consultar top de productos: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<ProductProfitPoint> getTopProfitProducts(int limit) {
        String costExpr = "CASE WHEN d.UnitType = N'Gramo' THEN d.CostoUnitario * (d.Cantidad / 100.0) ELSE d.CostoUnitario * d.Cantidad END";
        String sql = """
                SELECT TOP (?)
                    d.ProductoNombre,
                    ISNULL(SUM(d.Cantidad), 0) AS CantidadTotal,
                    ISNULL(SUM(d.Subtotal), 0) AS Ingresos,
                    ISNULL(SUM(%s), 0) AS CostoTotal,
                    ISNULL(SUM(d.Subtotal - (%s)), 0) AS GananciaNeta
                FROM dbo.VentasDetalle d
                INNER JOIN dbo.Ventas v ON v.Id = d.VentaId
                WHERE v.Estado = N'Completada'
                GROUP BY d.ProductoNombre
                ORDER BY GananciaNeta DESC;
                """.formatted(costExpr, costExpr);

        List<ProductProfitPoint> list = new ArrayList<>();
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, Math.max(1, limit));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new ProductProfitPoint(
                            rs.getString("ProductoNombre"),
                            rs.getBigDecimal("CantidadTotal"),
                            rs.getBigDecimal("Ingresos"),
                            rs.getBigDecimal("CostoTotal"),
                            rs.getBigDecimal("GananciaNeta")
                    ));
                }
            }
            return list;
        } catch (SQLException ex) {
            throw new DataAccessException("Error al consultar productos con más ganancia: " + ex.getMessage(), ex);
        }
    }
}
