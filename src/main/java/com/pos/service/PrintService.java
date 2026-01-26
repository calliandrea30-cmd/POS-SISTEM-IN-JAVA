package com.pos.service;

import com.pos.model.CartItem;
import com.pos.model.Product;
import com.pos.model.Settings;
import com.pos.util.CurrencyFormatter;
import com.pos.util.DateUtils;

import javax.print.*;
import javax.print.attribute.HashPrintRequestAttributeSet;
import javax.print.attribute.PrintRequestAttributeSet;
import javax.print.attribute.standard.Copies;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.Base64;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;

public class PrintService {

    private static final Logger LOGGER = Logger.getLogger(PrintService.class.getName());
    private final Settings settings;

    public PrintService(Settings settings) {
        this.settings = settings;
    }

    public void printReceipt(String receiptId, List<CartItem> items, double total, double discount, String tableNumber) {
        Settings.PrinterConfig config = settings.getPrinterConfig();
        String printerName = config.getPrinterServiceName();
        javax.print.PrintService printService = findPrintService(printerName);
        if (printService == null) {
            printService = PrintServiceLookup.lookupDefaultPrintService();
            if (printService == null) {
                LOGGER.severe("No print service available.");
                return;
            }
        }

        try {
            if (settings.isPrintSummaryTicket()) {
                byte[] summaryBytes = generateSummaryReceipt(receiptId, items, total, discount, tableNumber);
                printBytes(printService, summaryBytes);
            }

            if (settings.isPrintIndividualTickets()) {
                printIndividualTickets(printService, receiptId, items, tableNumber);
            }

        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error printing receipt", e);
        }
    }

    public void printManualTag(String content) {
        javax.print.PrintService service = findPrintService(settings.getPrinterConfig().getPrinterServiceName());
        if (service == null) service = PrintServiceLookup.lookupDefaultPrintService();
        if (service == null) return;

        try {
            EscPosBuilder builder = new EscPosBuilder();
            builder.init();
            builder.alignCenter();
            builder.setTextSize(2, 2);
            builder.text(content + "\n");
            builder.setTextSize(1, 1);
            builder.text(DateUtils.nowTime() + "\n");
            builder.feed(3);
            builder.cut();
            printBytes(service, builder.getBytes());
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error printing manual tag", e);
        }
    }

    public void printFortuneTicket(String code) {
        javax.print.PrintService service = findPrintService(settings.getPrinterConfig().getPrinterServiceName());
        if (service == null) service = PrintServiceLookup.lookupDefaultPrintService();
        if (service == null) return;

        try {
            EscPosBuilder builder = new EscPosBuilder();
            builder.init();
            builder.alignCenter();
            builder.text("================================\n");
            builder.setBold(true);
            builder.setTextSize(2, 2);
            builder.text("COMPLIMENTI!\n");
            builder.text("HAI VINTO\n");
            builder.setTextSize(1, 1);
            builder.text("\nCodice Coupon:\n");
            builder.setTextSize(3, 3);
            builder.text(code + "\n");
            builder.setTextSize(1, 1);
            builder.setBold(false);
            builder.text("================================\n");
            builder.feed(3);
            builder.cut();
            printBytes(service, builder.getBytes());
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error printing fortune ticket", e);
        }
    }

    public void printDailyReport(DataService.DailyStats stats) {
        javax.print.PrintService service = findPrintService(settings.getPrinterConfig().getPrinterServiceName());
        if (service == null) service = PrintServiceLookup.lookupDefaultPrintService();
        if (service == null) return;

        try {
            EscPosBuilder builder = new EscPosBuilder();
            builder.init();
            builder.alignCenter();
            builder.setBold(true);
            builder.text("REPORT GIORNALIERO\n");
            builder.setBold(false);
            builder.text(settings.getCurrentBusinessDate() + "\n");
            builder.text("--------------------------------\n");
            builder.alignLeft();
            builder.text("Totale Scontrini: " + stats.getTotalReceipts() + "\n");
            builder.text("Totale Incasso:   " + CurrencyFormatter.format(stats.getTotalRevenue()) + "\n");
            builder.text("Incasso Contanti: " + CurrencyFormatter.format(stats.getRevenueCash()) + "\n");
            builder.text("Incasso POS:      " + CurrencyFormatter.format(stats.getRevenuePos()) + "\n");
            builder.text("--------------------------------\n");
            builder.text("Dettaglio Vendite:\n");

            stats.getItemQuantities().entrySet().stream()
                .sorted((e1, e2) -> e2.getValue().compareTo(e1.getValue()))
                .forEach(e -> builder.text(String.format("%-20s : %d\n", e.getKey(), e.getValue())));

            builder.text("--------------------------------\n");
            builder.feed(4);
            builder.cut();
            printBytes(service, builder.getBytes());
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error printing daily report", e);
        }
    }

    private void printIndividualTickets(javax.print.PrintService service, String receiptId, List<CartItem> items, String tableNumber) throws IOException, PrintException {
        String dateStr = DateUtils.nowReceipt();

        for (CartItem item : items) {
            int qty = item.getQuantity();
            String ticketText = item.getProduct().getTicketText();
            if (ticketText == null || ticketText.isEmpty()) {
                ticketText = item.getProduct().getName();
            }

            for (int i = 0; i < qty; i++) {
                EscPosBuilder builder = new EscPosBuilder();
                builder.init();
                builder.alignCenter();
                builder.text(" \n");

                builder.text("================================\n");
                int size = settings.getReceiptFontSize();
                builder.setTextSize(size + 1, size + 1);
                builder.text(ticketText + "\n");
                builder.setTextSize(1, 1);

                if (tableNumber != null && !tableNumber.isEmpty()) {
                    builder.text("Tavolo: " + tableNumber + "\n");
                }

                builder.text("ID: " + receiptId + "  " + dateStr.substring(11) + "\n");
                builder.text("================================\n");
                builder.feed(3);
                builder.cut();

                printBytes(service, builder.getBytes());
            }
        }
    }

    private byte[] generateSummaryReceipt(String receiptId, List<CartItem> items, double total, double discount, String tableNumber) throws IOException {
        EscPosBuilder builder = new EscPosBuilder();
        builder.init();

        if (settings.isReceiptUseLogo() && settings.getReceiptLogoBase64() != null) {
            try {
                // Placeholder for logo logic
                builder.alignCenter();
                builder.text("[LOGO]\n");
            } catch (Exception e) {}
        }

        if ("left".equals(settings.getReceiptTextAlign())) builder.alignLeft();
        else if ("right".equals(settings.getReceiptTextAlign())) builder.alignRight();
        else builder.alignCenter();

        if (settings.isReceiptUseBoldTitle()) builder.setBold(true);
        int fontSize = settings.getReceiptFontSize();
        builder.setTextSize(fontSize, fontSize);
        builder.text(settings.getReceiptTitle() + "\n");
        builder.setBold(false);
        builder.setTextSize(1, 1);

        builder.text("================================\n");
        builder.alignLeft();
        builder.text("ID: " + receiptId);
        if (tableNumber != null && !tableNumber.isEmpty()) {
            builder.text(" Tavolo: " + tableNumber);
        }
        builder.text("\n");
        builder.text("Data: " + DateUtils.nowReceipt() + "\n");
        builder.text("--------------------------------\n");

        for (CartItem item : items) {
            String name = item.getProduct().getName();
            if (name.length() > 20) name = name.substring(0, 20);

            String line1 = String.format("%-20s\n", name);
            String line2 = String.format("  %d x %s = %s\n",
                    item.getQuantity(),
                    CurrencyFormatter.format(item.getUnitPrice()),
                    CurrencyFormatter.format(item.getSubtotal()));

            builder.text(line1);
            builder.text(line2);
        }
        builder.text("--------------------------------\n");

        if (discount > 0) {
            double subtotal = total + discount;
            builder.text(String.format("Subtotale: %s\n", CurrencyFormatter.format(subtotal)));
            builder.text(String.format("Sconto:   -%s\n", CurrencyFormatter.format(discount)));
        }

        builder.setBold(true);
        builder.setTextSize(1, 2);
        builder.text(String.format("TOTALE:    %s\n", CurrencyFormatter.format(total)));
        builder.setTextSize(1, 1);
        builder.setBold(false);

        builder.text("================================\n");
        builder.alignCenter();
        for (String note : settings.getReceiptNotes()) {
            builder.text(note + "\n");
        }

        builder.feed(3);
        builder.cut();

        return builder.getBytes();
    }

    private void printBytes(javax.print.PrintService service, byte[] bytes) throws PrintException {
        DocPrintJob job = service.createPrintJob();
        DocFlavor flavor = DocFlavor.BYTE_ARRAY.AUTOSENSE;
        Doc doc = new SimpleDoc(bytes, flavor, null);
        PrintRequestAttributeSet attrs = new HashPrintRequestAttributeSet();
        job.print(doc, attrs);
    }

    private javax.print.PrintService findPrintService(String name) {
        if (name == null || name.isEmpty()) return PrintServiceLookup.lookupDefaultPrintService();

        javax.print.PrintService[] services = PrintServiceLookup.lookupPrintServices(null, null);
        for (javax.print.PrintService service : services) {
            if (service.getName().equalsIgnoreCase(name)) {
                return service;
            }
        }
        return null;
    }

    private static class EscPosBuilder {
        private ByteArrayOutputStream buffer = new ByteArrayOutputStream();

        public void init() { write(0x1B, 0x40); }
        public void alignLeft() { write(0x1B, 0x61, 0x00); }
        public void alignCenter() { write(0x1B, 0x61, 0x01); }
        public void alignRight() { write(0x1B, 0x61, 0x02); }
        public void setBold(boolean bold) { write(0x1B, 0x45, bold ? 1 : 0); }

        public void setTextSize(int widthMultiplier, int heightMultiplier) {
            if (widthMultiplier > 8) widthMultiplier = 8;
            if (heightMultiplier > 8) heightMultiplier = 8;
            if (widthMultiplier < 1) widthMultiplier = 1;
            if (heightMultiplier < 1) heightMultiplier = 1;
            int n = ((widthMultiplier - 1) << 4) | (heightMultiplier - 1);
            write(0x1D, 0x21, n);
        }

        public void text(String text) {
            try { buffer.write(text.getBytes("CP437")); } catch (Exception e) {}
        }

        public void cut() { write(0x1D, 0x56, 66, 0); }
        public void feed(int lines) { write(0x1B, 0x64, lines); }
        private void write(int... bytes) { for (int b : bytes) buffer.write(b); }
        public byte[] getBytes() { return buffer.toByteArray(); }
    }
}
