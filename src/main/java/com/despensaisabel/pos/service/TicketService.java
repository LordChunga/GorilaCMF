package com.despensaisabel.pos.service;

import com.despensaisabel.pos.model.ArcaCondicionIvaReceptor;
import com.despensaisabel.pos.model.ArcaConfig;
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
        return formatSaleTicket(venta, detalles, pagos, null);
    }

    public String formatSaleTicket(Venta venta, List<VentaDetalle> detalles, List<PaymentEntry> pagos, ArcaConfig arcaConfig) {
        StringBuilder sb = new StringBuilder();
        String businessName = (arcaConfig != null && !arcaConfig.getRazonSocial().isBlank())
                ? arcaConfig.getRazonSocial()
                : "GORILLA CMF";

        sb.append("========================================\n");
        sb.append(center(businessName.toUpperCase())).append("\n");

        if (venta.hasCae()) {
            sb.append(center(venta.getComprobanteTipoLabel().toUpperCase()
                    + " (Cod. " + String.format("%02d", venta.getCbteTipo()) + ")")).append("\n");
            if (arcaConfig != null) {
                if (!arcaConfig.getCuitEmisor().isBlank()) {
                    sb.append(center("CUIT: " + arcaConfig.getCuitEmisor())).append("\n");
                }
                sb.append(center(arcaConfig.getCondicionIvaEmisor().getCode().equals("RESPONSABLE_INSCRIPTO")
                        ? "IVA Responsable Inscripto"
                        : "Responsable Monotributo")).append("\n");
                if (!arcaConfig.getDomicilioComercial().isBlank()) {
                    sb.append(center(arcaConfig.getDomicilioComercial())).append("\n");
                }
            }
            sb.append("========================================\n");
            sb.append("Comp.:   ").append(venta.getComprobanteNumeroFormatted()).append("\n");
        } else if (venta.isPendingCae()) {
            sb.append(center("COMPROBANTE PROVISORIO")).append("\n");
            sb.append(center("PENDIENTE DE VALIDACION ARCA")).append("\n");
            sb.append("========================================\n");
            sb.append("Ref.:    ").append(venta.getInvoiceNumber()).append("\n");
        } else {
            sb.append(center("Comprobante No Fiscal / POS")).append("\n");
            sb.append("========================================\n");
            sb.append("Nro:     ").append(venta.getInvoiceNumber()).append("\n");
        }

        sb.append("Fecha:   ").append(venta.getFecha() != null ? venta.getFecha().format(DT_FMT) : LocalDateTime.now().format(DT_FMT)).append("\n");
        sb.append("Cliente: ").append(venta.getCliente()).append("\n");
        if (venta.hasCae() || venta.isPendingCae()) {
            sb.append("IVA Rec: ").append(ArcaCondicionIvaReceptor.fromId(venta.getCondicionIvaReceptorId()).getDisplayName()).append("\n");
            if (venta.getDocTipoReceptor() == 80 && !"0".equals(venta.getDocNroReceptor())) {
                sb.append("CUIT:    ").append(venta.getDocNroReceptor()).append("\n");
            } else if (venta.getDocTipoReceptor() == 96 && !"0".equals(venta.getDocNroReceptor())) {
                sb.append("DNI:     ").append(venta.getDocNroReceptor()).append("\n");
            }
        }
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

        if (venta.hasCae()) {
            sb.append("----------------------------------------\n");
            sb.append("CAE Nro: ").append(venta.getCae()).append("\n");
            sb.append("Vto CAE: ").append(formatArcaVto(venta.getCaeVto())).append("\n");
            if (venta.isAnuladaConNc()) {
                sb.append("ANULADA POR NOTA DE CREDITO\n");
                sb.append("NC Nro:  ").append(String.format("%04d-%08d", venta.getPtoVta(), venta.getNcNro())).append("\n");
                sb.append("NC CAE:  ").append(venta.getNcCae()).append("\n");
            }
        } else if (venta.isPendingCae()) {
            sb.append("----------------------------------------\n");
            sb.append("* Ticket provisorio por contingencia *\n");
            sb.append("* Se validara en ARCA al volver red  *\n");
        }

        sb.append("========================================\n");
        sb.append(center("¡Gracias por su compra!")).append("\n");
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

    private String formatArcaVto(String yyyymmdd) {
        if (yyyymmdd != null && yyyymmdd.length() == 8) {
            return yyyymmdd.substring(6, 8) + "/" + yyyymmdd.substring(4, 6) + "/" + yyyymmdd.substring(0, 4);
        }
        return yyyymmdd != null ? yyyymmdd : "";
    }

    private String center(String text) {
        if (text == null) {
            return "";
        }
        String trimmed = text.length() > 40 ? text.substring(0, 40) : text;
        int pad = Math.max(0, (40 - trimmed.length()) / 2);
        return " ".repeat(pad) + trimmed;
    }

    private String formatMoney(BigDecimal val) {
        return NumberFormat.getCurrencyInstance(ES_AR).format(val != null ? val : BigDecimal.ZERO);
    }
}
