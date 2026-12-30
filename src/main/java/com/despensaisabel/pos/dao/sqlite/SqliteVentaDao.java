package com.despensaisabel.pos.dao.sqlite;

import com.despensaisabel.pos.config.DatabaseConfig;
import com.despensaisabel.pos.dao.DataAccessException;
import com.despensaisabel.pos.dao.VentaDao;
import com.despensaisabel.pos.model.CartItem;
import com.despensaisabel.pos.model.PagoCuentaCorriente;
import com.despensaisabel.pos.model.PaymentEntry;
import com.despensaisabel.pos.model.SaleConfirmationRequest;
import com.despensaisabel.pos.model.SaleConfirmationResult;
import com.despensaisabel.pos.model.SalesFilter;
import com.despensaisabel.pos.model.Venta;
import com.despensaisabel.pos.model.VentaDetalle;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class SqliteVentaDao implements VentaDao {

    private static final DateTimeFormatter INVOICE_DATE_FMT = DateTimeFormatter.ofPattern("yyMMdd");

    private final DatabaseConfig databaseConfig;

    public SqliteVentaDao(DatabaseConfig databaseConfig) {
        this.databaseConfig = databaseConfig;
    }

    @Override
    public SaleConfirmationResult confirmSale(SaleConfirmationRequest request) {
        String ventaId = UUID.randomUUID().toString();
        LocalDateTime now = LocalDateTime.now();

        BigDecimal debtAmount = request.payments().stream()
                .filter(p -> "Cuenta Corriente".equals(p.metodoPago()))
                .map(PaymentEntry::monto)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        boolean hasTransferOnlyPending = request.payments().size() == 1
                && "Transferencia".equals(request.payments().get(0).metodoPago());

        String estado;
        if (debtAmount.compareTo(BigDecimal.ZERO) > 0) {
            estado = "En Deuda";
        } else if (hasTransferOnlyPending) {
            estado = "Pendiente";
        } else {
            estado = "Completada";
        }

        BigDecimal montoPagadoInicial = request.total().subtract(debtAmount);
        if (montoPagadoInicial.compareTo(BigDecimal.ZERO) < 0) {
            montoPagadoInicial = BigDecimal.ZERO;
        }

        Integer clientId = (request.client() != null && request.client().getId() > 0)
                ? request.client().getId()
                : null;
        String clientName = (request.client() != null && request.client().getId() > 0)
                ? request.client().getNombre()
                : "Consumidor Final";

        try (Connection conn = databaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int countToday = countSalesToday(conn);
                String invoiceNumber = String.format("%s-%03d", now.format(INVOICE_DATE_FMT), countToday + 1);

                String updateStockSql = "UPDATE Products SET Stock = Stock - ? WHERE Id = ?;";
                String checkPromoSql = "SELECT IsPromo FROM Products WHERE Id = ?;";
                String selectPromoItemsSql = "SELECT ComponentProductId, Quantity FROM ProductPromoItems WHERE PromoProductId = ?;";
                String insertPromoDeductionSql = """
                        INSERT INTO VentasPromoComponentes (VentaId, PromoProductId, ComponentProductId, QuantityDeducted)
                        VALUES (?, ?, ?, ?);
                        """;

                List<Object[]> promoDeductions = new ArrayList<>();
                try (PreparedStatement upStockPs = conn.prepareStatement(updateStockSql);
                     PreparedStatement checkPromoPs = conn.prepareStatement(checkPromoSql);
                     PreparedStatement promoItemsPs = conn.prepareStatement(selectPromoItemsSql)) {
                    for (CartItem item : request.cartItems()) {
                        if (item.getProductId() == 0) {
                            continue;
                        }
                        boolean isPromo = item.isPromo();
                        if (!isPromo) {
                            checkPromoPs.setInt(1, item.getProductId());
                            try (ResultSet rs = checkPromoPs.executeQuery()) {
                                if (rs.next()) {
                                    isPromo = rs.getInt("IsPromo") != 0;
                                }
                            }
                        }
                        if (isPromo) {
                            promoItemsPs.setInt(1, item.getProductId());
                            try (ResultSet rs = promoItemsPs.executeQuery()) {
                                while (rs.next()) {
                                    int compId = rs.getInt("ComponentProductId");
                                    BigDecimal compQty = SqliteDateUtil.getDecimalQty(rs, "Quantity");
                                    BigDecimal totalDeduct = compQty.multiply(item.getQuantity());
                                    upStockPs.setDouble(1, totalDeduct.doubleValue());
                                    upStockPs.setInt(2, compId);
                                    upStockPs.addBatch();
                                    promoDeductions.add(new Object[]{item.getProductId(), compId, totalDeduct});
                                }
                            }
                        } else {
                            upStockPs.setDouble(1, item.getQuantity().doubleValue());
                            upStockPs.setInt(2, item.getProductId());
                            upStockPs.addBatch();
                        }
                    }
                    upStockPs.executeBatch();
                }

                String insertVentaSql = """
                        INSERT INTO Ventas
                            (Id, Fecha, Usuario, Cliente, MetodoPago, Subtotal, Descuento, Recargo, Total, MontoPagado, Factura, Estado, InvoiceNumber, ClientId)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?);
                        """;
                try (PreparedStatement ps = conn.prepareStatement(insertVentaSql)) {
                    ps.setString(1, ventaId);
                    ps.setString(2, SqliteDateUtil.formatDateTime(now));
                    ps.setString(3, request.usuario());
                    ps.setString(4, clientName);
                    ps.setString(5, request.metodoPagoLabel());
                    ps.setDouble(6, request.subtotal().doubleValue());
                    ps.setDouble(7, request.descuento().doubleValue());
                    ps.setDouble(8, request.recargo().doubleValue());
                    ps.setDouble(9, request.total().doubleValue());
                    ps.setDouble(10, montoPagadoInicial.doubleValue());
                    ps.setInt(11, 0);
                    ps.setString(12, estado);
                    ps.setString(13, invoiceNumber);
                    if (clientId != null) {
                        ps.setInt(14, clientId);
                    } else {
                        ps.setNull(14, Types.INTEGER);
                    }
                    ps.executeUpdate();
                }

                String insertDetalleSql = """
                        INSERT INTO VentasDetalle
                            (VentaId, ProductoId, ProductoNombre, Cantidad, PrecioUnitario, CostoUnitario, Subtotal, UnitType)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?);
                        """;
                try (PreparedStatement ps = conn.prepareStatement(insertDetalleSql)) {
                    for (CartItem item : request.cartItems()) {
                        ps.setString(1, ventaId);
                        if (item.getProductId() > 0) {
                            ps.setInt(2, item.getProductId());
                        } else {
                            ps.setNull(2, Types.INTEGER);
                        }
                        ps.setString(3, item.getName());
                        ps.setDouble(4, item.getQuantity().doubleValue());
                        ps.setDouble(5, item.getUnitPrice().doubleValue());
                        ps.setDouble(6, item.getCostPrice().doubleValue());
                        ps.setDouble(7, item.getLineTotal().doubleValue());
                        ps.setString(8, item.getUnitType());
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }

                String insertPagoSql = "INSERT INTO VentasPagos (VentaId, MetodoPago, Monto) VALUES (?, ?, ?);";
                try (PreparedStatement ps = conn.prepareStatement(insertPagoSql)) {
                    for (PaymentEntry entry : request.payments()) {
                        ps.setString(1, ventaId);
                        ps.setString(2, entry.metodoPago());
                        ps.setDouble(3, entry.monto().doubleValue());
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }

                if (!promoDeductions.isEmpty()) {
                    try (PreparedStatement ps = conn.prepareStatement(insertPromoDeductionSql)) {
                        for (Object[] row : promoDeductions) {
                            ps.setString(1, ventaId);
                            ps.setInt(2, (Integer) row[0]);
                            ps.setInt(3, (Integer) row[1]);
                            ps.setDouble(4, ((BigDecimal) row[2]).doubleValue());
                            ps.addBatch();
                        }
                        ps.executeBatch();
                    }
                }

                if (debtAmount.compareTo(BigDecimal.ZERO) > 0 && clientId != null) {
                    try (PreparedStatement ps = conn.prepareStatement("UPDATE Clients SET DeudaTotal = DeudaTotal + ? WHERE Id = ?;")) {
                        ps.setDouble(1, debtAmount.doubleValue());
                        ps.setInt(2, clientId);
                        ps.executeUpdate();
                    }
                }

                if (clientId != null) {
                    try (PreparedStatement ps = conn.prepareStatement("UPDATE Clients SET TotalCompras = TotalCompras + 1 WHERE Id = ?;")) {
                        ps.setInt(1, clientId);
                        ps.executeUpdate();
                    }
                }

                conn.commit();
                return new SaleConfirmationResult(ventaId, invoiceNumber, now, request.total());
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Error al confirmar la venta: " + ex.getMessage(), ex);
        }
    }

    @Override
    public Optional<Venta> findById(String ventaId) {
        String sql = """
                SELECT
                    v.Id, v.Fecha, v.Usuario, v.Cliente, v.MetodoPago,
                    v.Subtotal, v.Descuento, v.Recargo, v.Total, v.MontoPagado,
                    v.Factura, v.Estado, v.InvoiceNumber, v.ClientId,
                    v.EstadoFiscal, v.CbteTipo, v.PtoVta, v.CbteNro, v.Cae, v.CaeVto,
                    v.DocTipoReceptor, v.DocNroReceptor, v.CondicionIvaReceptorId,
                    v.NcTipo, v.NcNro, v.NcCae, v.NcCaeVto, v.ArcaError,
                    COALESCE(
                        (SELECT GROUP_CONCAT(d.ProductoNombre || ' x' || d.Cantidad, ', ')
                         FROM VentasDetalle d WHERE d.VentaId = v.Id),
                        ''
                    ) AS ProductosResumen
                FROM Ventas v
                WHERE v.Id = ?;
                """;
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, ventaId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapVentaRow(rs));
                }
            }
            return Optional.empty();
        } catch (SQLException ex) {
            throw new DataAccessException("Error al obtener venta por ID: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void updateFiscalInfo(
            String ventaId,
            String estadoFiscal,
            int cbteTipo,
            int ptoVta,
            long cbteNro,
            String cae,
            String caeVto,
            int docTipoReceptor,
            String docNroReceptor,
            int condicionIvaReceptorId,
            String arcaError) {
        String sql = """
                UPDATE Ventas
                SET Factura = ?, EstadoFiscal = ?, CbteTipo = ?, PtoVta = ?, CbteNro = ?,
                    Cae = ?, CaeVto = ?, DocTipoReceptor = ?, DocNroReceptor = ?,
                    CondicionIvaReceptorId = ?, ArcaError = ?
                WHERE Id = ?;
                """;
        boolean esFiscal = "AUTORIZADA".equals(estadoFiscal) || (cae != null && !cae.isBlank());
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, esFiscal ? 1 : 0);
            ps.setString(2, estadoFiscal != null ? estadoFiscal : "NO_FISCAL");
            ps.setInt(3, cbteTipo);
            ps.setInt(4, ptoVta);
            ps.setLong(5, cbteNro);
            ps.setString(6, cae != null ? cae : "");
            ps.setString(7, caeVto != null ? caeVto : "");
            ps.setInt(8, docTipoReceptor);
            ps.setString(9, docNroReceptor != null ? docNroReceptor : "0");
            ps.setInt(10, condicionIvaReceptorId);
            ps.setString(11, arcaError != null ? arcaError : "");
            ps.setString(12, ventaId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessException("Error al actualizar datos fiscales ARCA: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void updateNotaCreditoInfo(String ventaId, int ncTipo, long ncNro, String ncCae, String ncCaeVto) {
        String sql = """
                UPDATE Ventas
                SET EstadoFiscal = 'ANULADA_NC', NcTipo = ?, NcNro = ?, NcCae = ?, NcCaeVto = ?, ArcaError = ''
                WHERE Id = ?;
                """;
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, ncTipo);
            ps.setLong(2, ncNro);
            ps.setString(3, ncCae != null ? ncCae : "");
            ps.setString(4, ncCaeVto != null ? ncCaeVto : "");
            ps.setString(5, ventaId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessException("Error al registrar Nota de Crédito en la venta: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void cancelarVenta(String ventaId) {
        String selectVentaSql = "SELECT Estado, Total, MontoPagado, ClientId FROM Ventas WHERE Id = ?;";
        String selectDetallesSql = "SELECT ProductoId, ProductoNombre, Cantidad FROM VentasDetalle WHERE VentaId = ?;";
        String restoreByIdSql = "UPDATE Products SET Stock = Stock + ? WHERE Id = ?;";
        String restoreByNameSql = "UPDATE Products SET Stock = Stock + ? WHERE Name = ? COLLATE NOCASE;";
        String revertDebtSql = "UPDATE Clients SET DeudaTotal = MAX(0, DeudaTotal - ?) WHERE Id = ?;";
        String updateVentaSql = "UPDATE Ventas SET Estado = 'Cancelada' WHERE Id = ?;";

        try (Connection conn = databaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String currentEstado = null;
                BigDecimal saldoRestante = BigDecimal.ZERO;
                Integer clientId = null;

                try (PreparedStatement ps = conn.prepareStatement(selectVentaSql)) {
                    ps.setString(1, ventaId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            currentEstado = rs.getString("Estado");
                            BigDecimal total = SqliteDateUtil.getDecimal(rs, "Total");
                            BigDecimal pagado = SqliteDateUtil.getDecimal(rs, "MontoPagado");
                            saldoRestante = total.subtract(pagado).max(BigDecimal.ZERO);
                            int cid = rs.getInt("ClientId");
                            clientId = rs.wasNull() ? null : cid;
                        }
                    }
                }

                java.util.Set<Integer> restoredPromoProductIds = new java.util.HashSet<>();
                String selectPromoCompSql = "SELECT PromoProductId, ComponentProductId, QuantityDeducted FROM VentasPromoComponentes WHERE VentaId = ?;";
                try (PreparedStatement ps = conn.prepareStatement(selectPromoCompSql)) {
                    ps.setString(1, ventaId);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            restoredPromoProductIds.add(rs.getInt("PromoProductId"));
                            int compId = rs.getInt("ComponentProductId");
                            BigDecimal qtyDeducted = SqliteDateUtil.getDecimalQty(rs, "QuantityDeducted");
                            try (PreparedStatement up = conn.prepareStatement(restoreByIdSql)) {
                                up.setDouble(1, qtyDeducted.doubleValue());
                                up.setInt(2, compId);
                                up.executeUpdate();
                            }
                        }
                    }
                }

                try (PreparedStatement ps = conn.prepareStatement(selectDetallesSql)) {
                    ps.setString(1, ventaId);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            int prodId = rs.getInt("ProductoId");
                            boolean hasProdId = !rs.wasNull() && prodId > 0;
                            if (hasProdId && restoredPromoProductIds.contains(prodId)) {
                                continue;
                            }
                            String nombre = rs.getString("ProductoNombre");
                            BigDecimal cantidad = SqliteDateUtil.getDecimalQty(rs, "Cantidad");

                            if (hasProdId) {
                                try (PreparedStatement up = conn.prepareStatement(restoreByIdSql)) {
                                    up.setDouble(1, cantidad.doubleValue());
                                    up.setInt(2, prodId);
                                    up.executeUpdate();
                                }
                            } else {
                                try (PreparedStatement up = conn.prepareStatement(restoreByNameSql)) {
                                    up.setDouble(1, cantidad.doubleValue());
                                    up.setString(2, nombre);
                                    up.executeUpdate();
                                }
                            }
                        }
                    }
                }

                if ("En Deuda".equals(currentEstado) && clientId != null && saldoRestante.compareTo(BigDecimal.ZERO) > 0) {
                    try (PreparedStatement ps = conn.prepareStatement(revertDebtSql)) {
                        ps.setDouble(1, saldoRestante.doubleValue());
                        ps.setInt(2, clientId);
                        ps.executeUpdate();
                    }
                }

                try (PreparedStatement ps = conn.prepareStatement(updateVentaSql)) {
                    ps.setString(1, ventaId);
                    ps.executeUpdate();
                }

                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Error al cancelar la venta: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void eliminarVenta(String ventaId) {
        try (Connection conn = databaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM VentasPromoComponentes WHERE VentaId = ?;")) {
                    ps.setString(1, ventaId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM FacturaColaPendiente WHERE VentaId = ?;")) {
                    ps.setString(1, ventaId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM VentasPagos WHERE VentaId = ?;")) {
                    ps.setString(1, ventaId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM VentasDetalle WHERE VentaId = ?;")) {
                    ps.setString(1, ventaId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM Ventas WHERE Id = ?;")) {
                    ps.setString(1, ventaId);
                    ps.executeUpdate();
                }
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Error al eliminar la venta: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void aceptarTransferencia(String ventaId) {
        String sql = "UPDATE Ventas SET Estado = 'Completada', MontoPagado = Total WHERE Id = ?;";
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, ventaId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessException("Error al confirmar transferencia: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void registrarPagoCuentaCorriente(
            String ventaId, int clientId, BigDecimal monto, String metodoPago, String observaciones) {
        String insertPagoSql = """
                INSERT INTO PagosCuentaCorriente (ClientId, VentaId, Fecha, Monto, MetodoPago, Observaciones)
                VALUES (?, ?, ?, ?, ?, ?);
                """;
        String updateClientSql = "UPDATE Clients SET DeudaTotal = MAX(0, DeudaTotal - ?) WHERE Id = ?;";
        String selectVentaSql = "SELECT Total, MontoPagado FROM Ventas WHERE Id = ?;";
        String updateVentaSql = "UPDATE Ventas SET MontoPagado = ?, Estado = ? WHERE Id = ?;";

        try (Connection conn = databaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(insertPagoSql)) {
                    ps.setInt(1, clientId);
                    if (ventaId != null && !ventaId.isBlank()) {
                        ps.setString(2, ventaId);
                    } else {
                        ps.setNull(2, Types.VARCHAR);
                    }
                    ps.setString(3, SqliteDateUtil.formatDateTime(LocalDateTime.now()));
                    ps.setDouble(4, monto.doubleValue());
                    ps.setString(5, metodoPago);
                    ps.setString(6, observaciones != null ? observaciones : "");
                    ps.executeUpdate();
                }

                try (PreparedStatement ps = conn.prepareStatement(updateClientSql)) {
                    ps.setDouble(1, monto.doubleValue());
                    ps.setInt(2, clientId);
                    ps.executeUpdate();
                }

                if (ventaId != null && !ventaId.isBlank()) {
                    try (PreparedStatement sel = conn.prepareStatement(selectVentaSql)) {
                        sel.setString(1, ventaId);
                        try (ResultSet rs = sel.executeQuery()) {
                            if (rs.next()) {
                                BigDecimal total = SqliteDateUtil.getDecimal(rs, "Total");
                                BigDecimal prevPagado = SqliteDateUtil.getDecimal(rs, "MontoPagado");
                                BigDecimal nuevoPagado = prevPagado.add(monto);
                                String nuevoEstado = nuevoPagado.compareTo(total) >= 0 ? "Completada" : "En Deuda";
                                if (nuevoPagado.compareTo(total) > 0) {
                                    nuevoPagado = total;
                                }
                                try (PreparedStatement up = conn.prepareStatement(updateVentaSql)) {
                                    up.setDouble(1, nuevoPagado.doubleValue());
                                    up.setString(2, nuevoEstado);
                                    up.setString(3, ventaId);
                                    up.executeUpdate();
                                }
                            }
                        }
                    }
                }

                if ("Efectivo".equals(metodoPago)) {
                    String cajaMovSql = "INSERT INTO CajaMovimientos (Fecha, Tipo, Concepto, Monto, Usuario) VALUES (?, 'Ingreso', ?, ?, 'Isabel');";
                    try (PreparedStatement ps = conn.prepareStatement(cajaMovSql)) {
                        String concepto = "Abono Cta. Cte." + (observaciones != null && !observaciones.isBlank() ? " - " + observaciones : "");
                        ps.setString(1, SqliteDateUtil.formatDateTime(LocalDateTime.now()));
                        ps.setString(2, concepto);
                        ps.setDouble(3, monto.doubleValue());
                        ps.executeUpdate();
                    }
                }

                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Error al registrar abono de cuenta corriente: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<PagoCuentaCorriente> findPagosCuentaCorriente(int clientId) {
        String sql = "SELECT Id, ClientId, VentaId, Fecha, Monto, MetodoPago, Observaciones FROM PagosCuentaCorriente WHERE ClientId = ? ORDER BY Fecha DESC;";
        List<PagoCuentaCorriente> list = new ArrayList<>();
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, clientId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    PagoCuentaCorriente p = new PagoCuentaCorriente();
                    p.setId(rs.getInt("Id"));
                    p.setClientId(rs.getInt("ClientId"));
                    p.setVentaId(rs.getString("VentaId"));
                    p.setFecha(SqliteDateUtil.parseDateTime(rs.getString("Fecha")));
                    p.setMonto(SqliteDateUtil.getDecimal(rs, "Monto"));
                    p.setMetodoPago(rs.getString("MetodoPago"));
                    p.setObservaciones(rs.getString("Observaciones"));
                    list.add(p);
                }
            }
            return list;
        } catch (SQLException ex) {
            throw new DataAccessException("Error al obtener pagos de cuenta corriente: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<VentaDetalle> findDetallesByVentaId(String ventaId) {
        String sql = "SELECT Id, VentaId, ProductoId, ProductoNombre, Cantidad, PrecioUnitario, CostoUnitario, Subtotal, UnitType FROM VentasDetalle WHERE VentaId = ?;";
        List<VentaDetalle> list = new ArrayList<>();
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, ventaId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    VentaDetalle d = new VentaDetalle();
                    d.setId(rs.getInt("Id"));
                    d.setVentaId(rs.getString("VentaId"));
                    int pid = rs.getInt("ProductoId");
                    d.setProductoId(rs.wasNull() ? null : pid);
                    d.setProductoNombre(rs.getString("ProductoNombre"));
                    d.setCantidad(SqliteDateUtil.getDecimalQty(rs, "Cantidad"));
                    d.setPrecioUnitario(SqliteDateUtil.getDecimal(rs, "PrecioUnitario"));
                    d.setCostoUnitario(SqliteDateUtil.getDecimal(rs, "CostoUnitario"));
                    d.setSubtotal(SqliteDateUtil.getDecimal(rs, "Subtotal"));
                    d.setUnitType(rs.getString("UnitType"));
                    list.add(d);
                }
            }
            return list;
        } catch (SQLException ex) {
            throw new DataAccessException("Error al obtener detalles de venta: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<PaymentEntry> findPagosByVentaId(String ventaId) {
        String sql = "SELECT MetodoPago, Monto FROM VentasPagos WHERE VentaId = ?;";
        List<PaymentEntry> list = new ArrayList<>();
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, ventaId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new PaymentEntry(rs.getString("MetodoPago"), SqliteDateUtil.getDecimal(rs, "Monto")));
                }
            }
            return list;
        } catch (SQLException ex) {
            throw new DataAccessException("Error al obtener pagos de venta: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<Venta> findPendingDebtsByClientId(int clientId) {
        String sql = """
                SELECT Id, ClientId, InvoiceNumber, Subtotal, Descuento, Recargo, Total, MontoPagado, Fecha, MetodoPago, Estado
                FROM Ventas
                WHERE ClientId = ? AND Estado = 'En Deuda'
                ORDER BY Fecha DESC;
                """;
        List<Venta> list = new ArrayList<>();
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, clientId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Venta v = new Venta();
                    v.setId(rs.getString("Id"));
                    int cid = rs.getInt("ClientId");
                    v.setClientId(rs.wasNull() ? null : cid);
                    v.setInvoiceNumber(rs.getString("InvoiceNumber"));
                    v.setSubtotal(SqliteDateUtil.getDecimal(rs, "Subtotal"));
                    v.setDescuento(SqliteDateUtil.getDecimal(rs, "Descuento"));
                    v.setRecargo(SqliteDateUtil.getDecimal(rs, "Recargo"));
                    v.setTotal(SqliteDateUtil.getDecimal(rs, "Total"));
                    v.setMontoPagado(SqliteDateUtil.getDecimal(rs, "MontoPagado"));
                    v.setFecha(SqliteDateUtil.parseDateTime(rs.getString("Fecha")));
                    v.setMetodoPago(rs.getString("MetodoPago"));
                    v.setEstado(rs.getString("Estado"));
                    list.add(v);
                }
            }
            return list;
        } catch (SQLException ex) {
            throw new DataAccessException("Error al consultar deudas pendientes: " + ex.getMessage(), ex);
        }
    }

    @Override
    public boolean hasPendingSales(int clientId) {
        String sql = "SELECT COUNT(*) FROM Ventas WHERE ClientId = ? AND Estado = 'Pendiente';";
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, clientId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Error al verificar ventas pendientes: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<Venta> findVentas(SalesFilter filter) {
        SalesFilter f = filter != null ? filter : SalesFilter.empty();
        String search = f.searchText() == null ? "" : f.searchText().trim();
        String term = "%" + search + "%";
        boolean hasMethod = f.metodoPago() != null && !f.metodoPago().isBlank() && !"Todos".equalsIgnoreCase(f.metodoPago());
        boolean hasStatus = f.estado() != null && !f.estado().isBlank() && !"Todos".equalsIgnoreCase(f.estado());

        StringBuilder sql = new StringBuilder("""
                SELECT
                    v.Id, v.Fecha, v.Usuario, v.Cliente, v.MetodoPago,
                    v.Subtotal, v.Descuento, v.Recargo, v.Total, v.MontoPagado,
                    v.Factura, v.Estado, v.InvoiceNumber, v.ClientId,
                    v.EstadoFiscal, v.CbteTipo, v.PtoVta, v.CbteNro, v.Cae, v.CaeVto,
                    v.DocTipoReceptor, v.DocNroReceptor, v.CondicionIvaReceptorId,
                    v.NcTipo, v.NcNro, v.NcCae, v.NcCaeVto, v.ArcaError,
                    COALESCE(
                        (SELECT GROUP_CONCAT(d.ProductoNombre || ' x' || d.Cantidad, ', ')
                         FROM VentasDetalle d WHERE d.VentaId = v.Id),
                        ''
                    ) AS ProductosResumen
                FROM Ventas v
                WHERE 1 = 1
                """);

        List<String> params = new ArrayList<>();
        if (!search.isEmpty()) {
            sql.append(" AND (v.Id LIKE ? OR v.InvoiceNumber LIKE ? OR v.MetodoPago LIKE ? OR v.Estado LIKE ? OR v.Cliente LIKE ? OR v.Cae LIKE ?)");
            params.add(term);
            params.add(term);
            params.add(term);
            params.add(term);
            params.add(term);
            params.add(term);
        }
        if (f.fromDate() != null) {
            sql.append(" AND date(v.Fecha) >= date(?)");
            params.add(SqliteDateUtil.formatDate(f.fromDate()));
        }
        if (f.toDate() != null) {
            sql.append(" AND date(v.Fecha) <= date(?)");
            params.add(SqliteDateUtil.formatDate(f.toDate()));
        }
        if (hasMethod) {
            sql.append(" AND v.MetodoPago LIKE ?");
            params.add("%" + f.metodoPago() + "%");
        }
        if (hasStatus) {
            sql.append(" AND v.Estado = ?");
            params.add(f.estado());
        }
        sql.append(" ORDER BY v.Fecha DESC;");

        List<Venta> list = new ArrayList<>();
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setString(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapVentaRow(rs));
                }
            }
            return list;
        } catch (SQLException ex) {
            throw new DataAccessException("Error al obtener ventas: " + ex.getMessage(), ex);
        }
    }

    private Venta mapVentaRow(ResultSet rs) throws SQLException {
        Venta v = new Venta();
        v.setId(rs.getString("Id"));
        v.setFecha(SqliteDateUtil.parseDateTime(rs.getString("Fecha")));
        v.setUsuario(rs.getString("Usuario"));
        v.setCliente(rs.getString("Cliente"));
        v.setMetodoPago(rs.getString("MetodoPago"));
        v.setSubtotal(SqliteDateUtil.getDecimal(rs, "Subtotal"));
        v.setDescuento(SqliteDateUtil.getDecimal(rs, "Descuento"));
        v.setRecargo(SqliteDateUtil.getDecimal(rs, "Recargo"));
        v.setTotal(SqliteDateUtil.getDecimal(rs, "Total"));
        v.setMontoPagado(SqliteDateUtil.getDecimal(rs, "MontoPagado"));
        v.setFactura(rs.getInt("Factura") != 0);
        v.setEstado(rs.getString("Estado"));
        v.setInvoiceNumber(rs.getString("InvoiceNumber"));
        int cid = rs.getInt("ClientId");
        v.setClientId(rs.wasNull() ? null : cid);
        v.setEstadoFiscal(rs.getString("EstadoFiscal"));
        v.setCbteTipo(rs.getInt("CbteTipo"));
        v.setPtoVta(rs.getInt("PtoVta"));
        v.setCbteNro(rs.getLong("CbteNro"));
        v.setCae(rs.getString("Cae"));
        v.setCaeVto(rs.getString("CaeVto"));
        v.setDocTipoReceptor(rs.getInt("DocTipoReceptor"));
        v.setDocNroReceptor(rs.getString("DocNroReceptor"));
        v.setCondicionIvaReceptorId(rs.getInt("CondicionIvaReceptorId"));
        v.setNcTipo(rs.getInt("NcTipo"));
        v.setNcNro(rs.getLong("NcNro"));
        v.setNcCae(rs.getString("NcCae"));
        v.setNcCaeVto(rs.getString("NcCaeVto"));
        v.setArcaError(rs.getString("ArcaError"));
        v.setProductosResumen(rs.getString("ProductosResumen"));
        return v;
    }

    private int countSalesToday(Connection conn) throws SQLException {
        String sql = "SELECT COUNT(*) FROM Ventas WHERE date(Fecha) = date('now', 'localtime');";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }
}
