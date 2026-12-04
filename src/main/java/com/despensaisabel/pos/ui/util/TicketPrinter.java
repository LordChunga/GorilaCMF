package com.despensaisabel.pos.ui.util;

import javafx.print.PrinterJob;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.stage.Window;

public final class TicketPrinter {

    private TicketPrinter() {
    }

    public static boolean printTicket(String ticketText, Window owner) {
        PrinterJob job = PrinterJob.createPrinterJob();
        if (job == null) {
            return false;
        }
        boolean proceed = job.showPrintDialog(owner);
        if (!proceed) {
            return false;
        }
        Text printable = new Text(ticketText);
        printable.setFont(Font.font("Consolas", 9.5));
        boolean success = job.printPage(printable);
        if (success) {
            job.endJob();
        }
        return success;
    }
}
