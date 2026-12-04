package com.despensaisabel.pos.service;

import com.despensaisabel.pos.model.Client;
import com.despensaisabel.pos.model.PaymentEntry;
import com.despensaisabel.pos.model.Venta;
import com.despensaisabel.pos.model.VentaDetalle;

import java.awt.Desktop;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public class TicketService {

    private static final Locale ES_AR = Locale.forLanguageTag("es-AR");
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public String formatSaleTicket(Venta venta, List<VentaDetalle> detalles, List<PaymentEntry> pagos) {
        StringBuilder sb = new StringBuilder();
        sb.append("========================================\n");
        sb.append("              GORILLA CMF               \n");
        sb.append("       Comprobante No Fiscal / POS      \n");
        sb.append("========================================\n");
        sb.append("Nro:     ").append(venta.getInvoiceNumber()).append("\n");
        sb.append("Fecha:   ").append(venta.getFecha() != null ? venta.getFecha().format(DT_FMT) : LocalDateTime.now().format(DT_FMT)).append("\n");
        sb.append("Cliente: ").append(venta.getCliente()).append("\n");
        sb.append("Estado:  ").append(venta.getEstado()).append("\n");
        sb.append("----------------------------------------\n");
        sb.append(String.format("%-20s %6s %12s\n", "Producto", "Cant", "Subtotal"));
        sb.append("----------------------------------------\n");

        for (VentaDetalle d : detalles) {
            String name = d.getProductoNombre();
            if (name.length() > 20) {
                name = name.substring(0, 19) + ".";
            }
            sb.append(String.format("%-20s %6s %12s\n",
                    name,
                    d.getCantidadDisplay(),
                    formatMoney(d.getSubtotal())));
        }

        sb.append("----------------------------------------\n");
        if (venta.getSubtotal().compareTo(BigDecimal.ZERO) > 0
                && (venta.getDescuento().compareTo(BigDecimal.ZERO) > 0 || venta.getRecargo().compareTo(BigDecimal.ZERO) > 0)) {
            sb.append(String.format("%-26s %13s\n", "Subtotal:", formatMoney(venta.getSubtotal())));
        }
        if (venta.getDescuento().compareTo(BigDecimal.ZERO) > 0) {
            sb.append(String.format("%-26s -%12s\n", "Descuento:", formatMoney(venta.getDescuento())));
        }
        if (venta.getRecargo().compareTo(BigDecimal.ZERO) > 0) {
            sb.append(String.format("%-26s +%12s\n", "Recargo:", formatMoney(venta.getRecargo())));
        }
        sb.append(String.format("%-26s %13s\n", "TOTAL:", formatMoney(venta.getTotal())));
        sb.append("----------------------------------------\n");

        if (pagos != null && !pagos.isEmpty()) {
            sb.append("Pagos:\n");
            for (PaymentEntry p : pagos) {
                sb.append(String.format("  %-24s %13s\n", p.metodoPago(), formatMoney(p.monto())));
            }
        } else {
            sb.append("Método de Pago: ").append(venta.getMetodoPago()).append("\n");
        }
        sb.append("========================================\n");
        sb.append("       ¡Gracias por su compra!          \n");
        sb.append("========================================\n");
        return sb.toString();
    }

    public String formatDebtPaymentReceipt(Client client, BigDecimal amount, String metodoPago, String invoiceNumber) {
        StringBuilder sb = new StringBuilder();
        sb.append("========================================\n");
        sb.append("              GORILLA CMF               \n");
        sb.append("       Recibo de Cuenta Corriente       \n");
        sb.append("========================================\n");
        sb.append("Fecha:   ").append(LocalDateTime.now().format(DT_FMT)).append("\n");
        sb.append("Cliente: ").append(client.getNombre()).append("\n");
        if (invoiceNumber != null && !invoiceNumber.isBlank()) {
            sb.append("Factura: ").append(invoiceNumber).append("\n");
        }
        sb.append("Método:  ").append(metodoPago).append("\n");
        sb.append("Abonado: ").append(formatMoney(amount)).append("\n");
        sb.append("========================================\n");
        return sb.toString();
    }

    public void saveTicketToFile(String ticketText, Path filePath) {
        try {
            Files.writeString(filePath, ticketText, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new ServiceException("No se pudo guardar el ticket: " + ex.getMessage(), ex);
        }
    }

    public void openWhatsAppShare(String phone, String messageText) {
        try {
            String digits = phone == null ? "" : phone.replaceAll("[^0-9]", "");
            String encoded = URLEncoder.encode(messageText, StandardCharsets.UTF_8);
            String url = digits.isEmpty()
                    ? "https://wa.me/?text=" + encoded
                    : "https://wa.me/" + digits + "?text=" + encoded;
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().browse(URI.create(url));
            } else {
                throw new ServiceException("No se pudo abrir el navegador para WhatsApp.");
            }
        } catch (ServiceException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ServiceException("Error al abrir WhatsApp: " + ex.getMessage(), ex);
        }
    }

    private String formatMoney(BigDecimal val) {
        return NumberFormat.getCurrencyInstance(ES_AR).format(val != null ? val : BigDecimal.ZERO);
    }
}
