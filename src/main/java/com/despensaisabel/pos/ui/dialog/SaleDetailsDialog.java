package com.despensaisabel.pos.ui.dialog;

import com.despensaisabel.pos.model.ArcaConfig;
import com.despensaisabel.pos.model.PaymentEntry;
import com.despensaisabel.pos.model.Venta;
import com.despensaisabel.pos.model.VentaDetalle;
import com.despensaisabel.pos.ui.AppStateController;
import com.despensaisabel.pos.ui.cell.CurrencyTableCell;
import com.despensaisabel.pos.ui.util.CurrencyFormatter;
import com.despensaisabel.pos.ui.util.GlyphFactory;
import com.despensaisabel.pos.ui.util.UiButtonHelper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.image.Image;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

public class SaleDetailsDialog extends VBox {

    public SaleDetailsDialog(
            AppStateController controller,
            Venta venta,
            List<VentaDetalle> detalles,
            List<PaymentEntry> pagos,
            Runnable onClose) {
        getStyleClass().add("modal-card");
        setPrefWidth(580);
        setMaxWidth(580);
        setMaxHeight(580);
        setSpacing(12);
        setPadding(new Insets(20));

        Label icon = GlyphFactory.create("\uE8F1", 20, "#5E42A6");
        Label title = new Label("Detalle de Venta — " + venta.getInvoiceNumber());
        title.getStyleClass().add("modal-title");
        HBox header = new HBox(10, icon, title);
        header.setAlignment(Pos.CENTER_LEFT);

        String pagosSummary = (pagos != null && !pagos.isEmpty())
                ? pagos.stream()
                .map(p -> p.metodoPago() + ": " + CurrencyFormatter.format(p.monto()))
                .collect(Collectors.joining(" | "))
                : venta.getMetodoPago();

        StringBuilder metaText = new StringBuilder();
        metaText.append("Cliente: ").append(venta.getCliente()).append("  •  ").append(venta.getFechaFormatted());
        metaText.append("\nPagos: ").append(pagosSummary);
        if (venta.hasCae()) {
            metaText.append("\nARCA: ").append(venta.getComprobanteTipoLabel()).append(" ")
                    .append(venta.getComprobanteNumeroFormatted())
                    .append("  •  CAE: ").append(venta.getCae())
                    .append(" (Vto: ").append(venta.getCaeVto()).append(")");
            if (venta.isAnuladaConNc()) {
                metaText.append("\nNota de Crédito: ").append(String.format("%04d-%08d", venta.getPtoVta(), venta.getNcNro()))
                        .append("  •  CAE NC: ").append(venta.getNcCae());
            }
        } else if (venta.isPendingCae()) {
            metaText.append("\nARCA: ").append(venta.getFiscalDisplayLabel());
            if (!venta.getArcaError().isBlank()) {
                metaText.append(" — ").append(venta.getArcaError());
            }
        }

        Label meta = new Label(metaText.toString());
        meta.getStyleClass().add("muted-text");
        meta.setStyle("-fx-font-size: 12px;");
        meta.setWrapText(true);

        TableView<VentaDetalle> table = new TableView<>(FXCollections.observableArrayList(detalles));
        table.setPrefHeight(240);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("Sin ítems registrados."));

        TableColumn<VentaDetalle, String> prodCol = new TableColumn<>("Producto");
        prodCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getProductoNombre()));

        TableColumn<VentaDetalle, String> cantCol = new TableColumn<>("Cant");
        cantCol.setPrefWidth(65);
        cantCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCantidadDisplay()));

        TableColumn<VentaDetalle, BigDecimal> priceCol = new TableColumn<>("Precio");
        priceCol.setPrefWidth(95);
        priceCol.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getPrecioUnitario()));
        priceCol.setCellFactory(col -> new CurrencyTableCell<>());

        TableColumn<VentaDetalle, BigDecimal> subCol = new TableColumn<>("Subtotal");
        subCol.setPrefWidth(105);
        subCol.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getSubtotal()));
        subCol.setCellFactory(col -> new CurrencyTableCell<>());

        table.getColumns().addAll(List.of(prodCol, cantCol, priceCol, subCol));

        String totalsText = "Total: " + CurrencyFormatter.format(venta.getTotal());
        if (venta.getDescuento().compareTo(BigDecimal.ZERO) > 0) {
            totalsText += "  (Desc: -" + CurrencyFormatter.format(venta.getDescuento()) + ")";
        }
        if (venta.getRecargo().compareTo(BigDecimal.ZERO) > 0) {
            totalsText += "  (Rec: +" + CurrencyFormatter.format(venta.getRecargo()) + ")";
        }
        Label totalsLbl = new Label(totalsText);
        totalsLbl.getStyleClass().add("total-text");
        totalsLbl.setStyle("-fx-font-size: 15px; -fx-font-weight: bold;");

        Button ticketBtn = new Button(venta.hasCae() ? "Ver Ticket + QR ARCA" : "Imprimir / WhatsApp");
        ticketBtn.getStyleClass().add("rounded-button");
        ticketBtn.setOnAction(e -> {
            ArcaConfig arcaCfg = controller.getServices().getArcaBillingService().getConfig();
            String ticket = controller.getServices().getTicketService().formatSaleTicket(venta, detalles, pagos, arcaCfg);
            Image qr = null;
            if (venta.hasCae()) {
                String qrUrl = controller.getServices().getArcaBillingService().getQrService().buildQrUrl(arcaCfg, venta);
                qr = controller.getServices().getArcaBillingService().getQrService().generateQrImage(qrUrl, 180);
            }
            TicketPreviewDialog preview = new TicketPreviewDialog(
                    controller, ticket, "ticket_" + venta.getInvoiceNumber() + ".txt", "", qr);
            controller.showModal(preview, true);
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button closeBtn = new Button("Cerrar");
        closeBtn.getStyleClass().add("primary-button");
        closeBtn.setPrefWidth(100);
        closeBtn.setOnAction(e -> onClose.run());

        UiButtonHelper.preventTruncation(ticketBtn, closeBtn);
        HBox footer = new HBox(10, ticketBtn, spacer, closeBtn);
        footer.setAlignment(Pos.CENTER_LEFT);

        getChildren().addAll(header, meta, table, totalsLbl, footer);
    }
}
