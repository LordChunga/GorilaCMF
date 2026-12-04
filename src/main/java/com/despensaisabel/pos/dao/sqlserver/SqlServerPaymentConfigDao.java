package com.despensaisabel.pos.dao.sqlserver;

import com.despensaisabel.pos.config.DatabaseConfig;
import com.despensaisabel.pos.dao.DataAccessException;
import com.despensaisabel.pos.dao.PaymentConfigDao;
import com.despensaisabel.pos.model.PaymentMethodConfig;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class SqlServerPaymentConfigDao implements PaymentConfigDao {

    private final DatabaseConfig databaseConfig;

    public SqlServerPaymentConfigDao(DatabaseConfig databaseConfig) {
        this.databaseConfig = databaseConfig;
    }

    @Override
    public List<PaymentMethodConfig> findAll() {
        String sql = "SELECT MetodoPago, RecargoPorcentaje FROM dbo.PaymentMethodConfig ORDER BY MetodoPago;";
        List<PaymentMethodConfig> list = new ArrayList<>();
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                BigDecimal val = rs.getBigDecimal("RecargoPorcentaje");
                list.add(new PaymentMethodConfig(rs.getString("MetodoPago"), val != null ? val : BigDecimal.ZERO));
            }
            return list;
        } catch (SQLException ex) {
            throw new DataAccessException("Error al leer configuración de intereses: " + ex.getMessage(), ex);
        }
    }

    @Override
    public Map<String, BigDecimal> getRecargoMap() {
        Map<String, BigDecimal> map = new LinkedHashMap<>();
        for (PaymentMethodConfig cfg : findAll()) {
            map.put(cfg.metodoPago(), cfg.recargoPorcentaje());
        }
        return map;
    }

    @Override
    public void saveAll(Map<String, BigDecimal> recargos) {
        String sql = """
                MERGE dbo.PaymentMethodConfig AS target
                USING (SELECT ? AS MetodoPago, ? AS RecargoPorcentaje) AS source
                ON (target.MetodoPago = source.MetodoPago)
                WHEN MATCHED THEN
                    UPDATE SET RecargoPorcentaje = source.RecargoPorcentaje
                WHEN NOT MATCHED THEN
                    INSERT (MetodoPago, RecargoPorcentaje) VALUES (source.MetodoPago, source.RecargoPorcentaje);
                """;

        try (Connection conn = databaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    for (Map.Entry<String, BigDecimal> entry : recargos.entrySet()) {
                        ps.setString(1, entry.getKey());
                        ps.setBigDecimal(2, entry.getValue());
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Error al guardar configuración de intereses: " + ex.getMessage(), ex);
        }
    }
}
