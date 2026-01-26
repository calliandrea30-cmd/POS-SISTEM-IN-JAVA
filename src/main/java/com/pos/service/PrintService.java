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

        // If network printer, implementation would differ (socket), but for now we focus on standard
        // For standard printer via javax.print

        String printerName = config.getPrinterServiceName();
        javax.print.PrintService printService = findPrintService(printerName);
        if (printService == null) {
            LOGGER.warning("Printer not found: " + printerName);
            printService = PrintServiceLookup.lookupDefaultPrintService();
            if (printService == null) {
                LOGGER.severe("No print service available.");
                return;
            }
        }

        try {
            // 1. Print Summary
            if (settings.isPrintSummaryTicket()) {
                byte[] summaryBytes = generateSummaryReceipt(receiptId, items, total, discount, tableNumber);
                printBytes(printService, summaryBytes);
            }

            // 2. Print Individual Tickets
            if (settings.isPrintIndividualTickets()) {
                printIndividualTickets(printService, receiptId, items, tableNumber);
            }

        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error printing receipt", e);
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

                // Font Size from settings (1-4)
                int size = settings.getReceiptFontSize();
                // Individual tickets usually big
                builder.setTextSize(size + 1, size + 1); // Make slightly bigger than base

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

        // Logo
        if (settings.isReceiptUseLogo() && settings.getReceiptLogoBase64() != null) {
            try {
                byte[] imgBytes = Base64.getDecoder().decode(settings.getReceiptLogoBase64());
                java.io.ByteArrayInputStream bis = new java.io.ByteArrayInputStream(imgBytes);
                BufferedImage img = ImageIO.read(bis);
                if (img != null) {
                    builder.alignCenter();
                    // Basic rasterization or bit image would go here.
                    // Implementing full ESC/POS image algorithm is complex.
                    // Placeholder:
                    builder.text("[LOGO]\n");
                }
            } catch (Exception e) {
                LOGGER.warning("Error processing logo: " + e.getMessage());
            }
        }

        // Header
        // Alignment
        if ("left".equals(settings.getReceiptTextAlign())) builder.alignLeft();
        else if ("right".equals(settings.getReceiptTextAlign())) builder.alignRight();
        else builder.alignCenter();

        if (settings.isReceiptUseBoldTitle()) builder.setBold(true);

        int fontSize = settings.getReceiptFontSize(); // 1-4 multiplier
        builder.setTextSize(fontSize, fontSize);

        builder.text(settings.getReceiptTitle() + "\n");
        builder.setBold(false);
        builder.setTextSize(1, 1); // Reset

        builder.text("================================\n");
        builder.alignLeft();
        builder.text("ID: " + receiptId);
        if (tableNumber != null && !tableNumber.isEmpty()) {
            builder.text(" Tavolo: " + tableNumber);
        }
        builder.text("\n");
        builder.text("Data: " + DateUtils.nowReceipt() + "\n");
        builder.text("--------------------------------\n");

        // Items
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

        // Totals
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

        // Footer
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

    // Helper Class for ESC/POS construction
    private static class EscPosBuilder {
        private ByteArrayOutputStream buffer = new ByteArrayOutputStream();

        public void init() {
            write(0x1B, 0x40);
        }

        public void alignLeft() {
            write(0x1B, 0x61, 0x00);
        }

        public void alignCenter() {
            write(0x1B, 0x61, 0x01);
        }

        public void alignRight() {
            write(0x1B, 0x61, 0x02);
        }

        public void setBold(boolean bold) {
            write(0x1B, 0x45, bold ? 1 : 0);
        }

        public void setTextSize(int widthMultiplier, int heightMultiplier) {
            // GS ! n
            if (widthMultiplier > 8) widthMultiplier = 8;
            if (heightMultiplier > 8) heightMultiplier = 8;
            if (widthMultiplier < 1) widthMultiplier = 1;
            if (heightMultiplier < 1) heightMultiplier = 1;

            int n = ((widthMultiplier - 1) << 4) | (heightMultiplier - 1);
            write(0x1D, 0x21, n);
        }

        public void text(String text) {
            try {
                // Using CP437 for standard thermal printers
                buffer.write(text.getBytes("CP437"));
            } catch (IOException e) {
                // Fallback
                try { buffer.write(text.getBytes()); } catch (Exception ex) {}
            }
        }

        public void cut() {
            // GS V 66 0
            write(0x1D, 0x56, 66, 0);
        }

        public void feed(int lines) {
             write(0x1B, 0x64, lines);
        }

        private void write(int... bytes) {
            for (int b : bytes) {
                buffer.write(b);
            }
        }

        public byte[] getBytes() {
            return buffer.toByteArray();
        }
    }
}
