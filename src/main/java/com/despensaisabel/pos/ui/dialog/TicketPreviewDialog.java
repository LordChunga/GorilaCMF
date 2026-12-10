package com.despensaisabel.pos.ui.dialog;

import com.despensaisabel.pos.ui.AppStateController;
import com.despensaisabel.pos.ui.util.GlyphFactory;
import com.despensaisabel.pos.ui.util.TicketPrinter;
import com.despensaisabel.pos.ui.util.UiButtonHelper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;

public class TicketPreviewDialog extends VBox {

    public TicketPreviewDialog(
            AppStateController controller,
            String ticketText,
            String suggestedFileName,
            String clientPhone) {
        this(controller, ticketText, suggestedFileName, clientPhone, null);
    }

    public TicketPreviewDialog(
            AppStateController controller,
            String ticketText,
            String suggestedFileName,
            String clientPhone,
            Image qrImage) {
        getStyleClass().add("modal-card");
        setPrefWidth(qrImage != null ? 620 : 480);
        setMaxWidth(qrImage != null ? 620 : 480);
        setMaxHeight(620);
        setSpacing(12);
        setPadding(new Insets(22));

        Label icon = GlyphFactory.create("\uE749", 18, "#5E42A6");
        Label title = new Label(qrImage != null ? "Comprobante Fiscal ARCA / QR" : "Comprobante / Ticket");
        title.getStyleClass().add("modal-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button closeIcon = new Button();
        closeIcon.setGraphic(GlyphFactory.create("\uE711", 13, "#FFFFFF"));
        closeIcon.getStyleClass().add("small-icon-button");
        closeIcon.setOnAction(e -> controller.closeModal());
        HBox header = new HBox(10, icon, title, spacer, closeIcon);
        header.setAlignment(Pos.CENTER_LEFT);

        TextArea preview = new TextArea(ticketText);
        preview.setEditable(false);
        preview.getStyleClass().add("ticket-area");
        preview.setPrefHeight(360);
        HBox.setHgrow(preview, Priority.ALWAYS);

        HBox body = new HBox(12, preview);
        if (qrImage != null) {
            ImageView qrView = new ImageView(qrImage);
            qrView.setFitWidth(148);
            qrView.setFitHeight(148);
            qrView.setPreserveRatio(true);

            Label qrCaption = new Label("QR Oficial ARCA");
            qrCaption.setStyle("-fx-font-weight: bold; -fx-font-size: 12px;");
            Label qrSub = new Label("Escaneable para validar el CAE");
            qrSub.getStyleClass().add("muted-text");
            qrSub.setStyle("-fx-font-size: 10.5px;");
            qrSub.setWrapText(true);
            qrSub.setAlignment(Pos.CENTER);

            VBox qrBox = new VBox(8, qrView, qrCaption, qrSub);
            qrBox.getStyleClass().add("pos-inner-card");
            qrBox.setPadding(new Insets(12));
            qrBox.setAlignment(Pos.CENTER);
            qrBox.setPrefWidth(174);
            qrBox.setMinWidth(174);
            body.getChildren().add(qrBox);
        }

        TextField phoneField = new TextField(clientPhone != null ? clientPhone : "");
        phoneField.setPromptText("Teléfono WhatsApp (opcional, ej. 54911...)");

        Button printBtn = new Button("Imprimir");
        printBtn.getStyleClass().add("primary-button");
        printBtn.setOnAction(e -> {
            boolean ok = TicketPrinter.printTicket(ticketText, qrImage, getScene() != null ? getScene().getWindow() : null);
            controller.setStatus(ok ? "Ticket enviado a la impresora." : "Impresión cancelada o sin impresora disponible.");
        });

        Button saveBtn = new Button("Guardar .txt");
        saveBtn.getStyleClass().add("rounded-button");
        saveBtn.setOnAction(e -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Guardar comprobante");
            chooser.setInitialFileName(suggestedFileName != null ? suggestedFileName : "ticket.txt");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Archivo de texto (*.txt)", "*.txt"));
            File file = chooser.showSaveDialog(getScene() != null ? getScene().getWindow() : null);
            if (file != null) {
                try {
                    controller.getServices().getTicketService().saveTicketToFile(ticketText, file.toPath());
                    controller.setStatus("Ticket guardado en: " + file.getName());
                } catch (Exception ex) {
                    controller.setStatus(ex.getMessage());
                }
            }
        });

        Button waBtn = new Button("WhatsApp");
        waBtn.getStyleClass().add("rounded-button");
        waBtn.setOnAction(e -> {
            try {
                controller.getServices().getTicketService().openWhatsAppShare(phoneField.getText(), ticketText);
                controller.setStatus("Abriendo WhatsApp...");
            } catch (Exception ex) {
                controller.setStatus(ex.getMessage());
            }
        });

        Button closeBtn = new Button("Cerrar");
        closeBtn.getStyleClass().add("rounded-button");
        closeBtn.setOnAction(e -> controller.closeModal());

        FlowPane actions = UiButtonHelper.createActionBar(8, 8, printBtn, saveBtn, waBtn, closeBtn);
        actions.setAlignment(Pos.CENTER_RIGHT);

        getChildren().addAll(header, body, phoneField, actions);
    }
}
