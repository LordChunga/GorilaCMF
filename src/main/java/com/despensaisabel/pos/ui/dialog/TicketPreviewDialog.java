package com.despensaisabel.pos.ui.dialog;

import com.despensaisabel.pos.ui.AppStateController;
import com.despensaisabel.pos.ui.util.GlyphFactory;
import com.despensaisabel.pos.ui.util.TicketPrinter;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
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
        getStyleClass().add("modal-card");
        setPrefWidth(480);
        setMaxWidth(480);
        setMaxHeight(600);
        setSpacing(12);
        setPadding(new Insets(22));

        Label icon = GlyphFactory.create("\uE749", 18, "#5E42A6");
        Label title = new Label("Comprobante / Ticket");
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
        preview.setPrefHeight(340);

        TextField phoneField = new TextField(clientPhone != null ? clientPhone : "");
        phoneField.setPromptText("Teléfono WhatsApp (opcional, ej. 54911...)");

        Button printBtn = new Button("Imprimir");
        printBtn.getStyleClass().add("primary-button");
        printBtn.setOnAction(e -> {
            boolean ok = TicketPrinter.printTicket(ticketText, getScene() != null ? getScene().getWindow() : null);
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

        HBox actions = new HBox(8, printBtn, saveBtn, waBtn, closeBtn);
        actions.setAlignment(Pos.CENTER_RIGHT);

        getChildren().addAll(header, preview, phoneField, actions);
    }
}
