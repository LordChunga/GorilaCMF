package com.despensaisabel.pos.ui.util;

import javafx.geometry.Pos;
import javafx.print.PrinterJob;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.stage.Window;

public final class TicketPrinter {

    private TicketPrinter() {
    }

    public static boolean printTicket(String ticketText, Window owner) {
        return printTicket(ticketText, null, owner);
    }

    public static boolean printTicket(String ticketText, Image qrImage, Window owner) {
        PrinterJob job = PrinterJob.createPrinterJob();
        if (job == null) {
            return false;
        }
        boolean proceed = job.showPrintDialog(owner);
        if (!proceed) {
            return false;
        }
        Text printable = new Text(ticketText);
        printable.setFont(Font.font("Consolas", 9.0));

        boolean success;
        if (qrImage != null) {
            ImageView qrView = new ImageView(qrImage);
            qrView.setFitWidth(115);
            qrView.setFitHeight(115);
            qrView.setPreserveRatio(true);

            Label qrFooter = new Label("Comprobante Autorizado ARCA");
            qrFooter.setFont(Font.font("Segoe UI", 8.0));

            VBox container = new VBox(6, printable, qrView, qrFooter);
            container.setAlignment(Pos.TOP_CENTER);
            success = job.printPage(container);
        } else {
            success = job.printPage(printable);
        }

        if (success) {
            job.endJob();
        }
        return success;
    }
}
