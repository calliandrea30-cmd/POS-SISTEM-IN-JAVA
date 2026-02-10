package com.pos.service;

import com.pos.model.CartItem;
import com.pos.model.Settings;
import com.pos.util.CurrencyFormatter;
import com.pos.util.DateUtils;
import com.pos.util.EscPosImageUtil;

import javax.imageio.ImageIO;
import javax.print.*;
import javax.print.attribute.HashPrintRequestAttributeSet;
import javax.print.attribute.PrintRequestAttributeSet;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.Base64;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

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
                LOGGER.severe("Nessuna stampante trovata. Impossibile stampare.");
                return;
            }
        }

        try {
            // 1. SCONTRINO DI RIEPILOGO
            if (settings.isPrintSummaryTicket()) {
                byte[] summaryBytes = generateSummaryReceipt(receiptId, items, total, discount, tableNumber);
                printBytes(printService, summaryBytes);
            }

            // 2. COMANDE (Tagliandi Cucina/Bar)
            if (settings.isPrintIndividualTickets()) {
                printIndividualTickets(printService, receiptId, items, tableNumber);
            }

        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Errore durante la stampa", e);
        }
    }

    private byte[] generateSummaryReceipt(String receiptId, List<CartItem> items, double total, double discount, String tableNumber) throws IOException {
        EscPosBuilder builder = new EscPosBuilder();
        builder.init();
        builder.alignCenter();

        // --- STAMPA LOGO (Nuovo Metodo Base64) ---
        printLogo(builder);

        // Fallback: Vecchio metodo da file se il nuovo non è usato
        if (!settings.isPrintLogoEnabled() && settings.isReceiptUseLogo() && settings.getReceiptLogoPath() != null) {
            try {
                File imgFile = new File(settings.getReceiptLogoPath());
                if (imgFile.exists()) {
                    builder.printImage(ImageIO.read(imgFile));
                }
            } catch (Exception e) {
                LOGGER.warning("Errore stampa logo vecchio: " + e.getMessage());
            }
        }

        // INTESTAZIONE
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
            builder.text("  Tavolo: " + tableNumber);
        }
        builder.text("\n");
        builder.text("Data: " + DateUtils.nowReceipt() + "\n");
        builder.text("--------------------------------\n");

        // ARTICOLI
        for (CartItem item : items) {
            String name = item.getDisplayName(); // Include variant name
            if (name.length() > 20) name = name.substring(0, 20);

            String line1 = String.format("%-20s\n", name);
            String line2 = String.format("   %d x %s = %s\n",
                    item.getQuantity(),
                    CurrencyFormatter.format(item.getUnitPrice()),
                    CurrencyFormatter.format(item.getSubtotal()));

            builder.text(line1);
            builder.text(line2);
        }
        builder.text("--------------------------------\n");

        // TOTALI
        if (discount > 0) {
            double subtotal = total + discount;
            builder.text(String.format("Subtotale: %s\n", CurrencyFormatter.format(subtotal)));
            builder.text(String.format("Sconto:   -%s\n", CurrencyFormatter.format(discount)));
        }

        builder.alignRight();
        builder.setBold(true);
        builder.setTextSize(1, 2);
        builder.text(String.format("TOTALE: %s\n", CurrencyFormatter.format(total)));
        builder.setTextSize(1, 1);
        builder.setBold(false);

        // FOOTER TESTUALE
        builder.alignCenter();
        builder.text("================================\n");
        if (settings.getReceiptNotes() != null) {
            for (String note : settings.getReceiptNotes()) {
                if(note != null && !note.trim().isEmpty()) builder.text(note + "\n");
            }
        }
        builder.text("\nGrazie e Arrivederci!\n");

        // FOOTER IMAGE (QR Code)
        if (settings.getReceiptFooterImagePath() != null) {
            try {
                File imgFile = new File(settings.getReceiptFooterImagePath());
                if (imgFile.exists()) {
                    builder.printImage(ImageIO.read(imgFile));
                }
            } catch (Exception e) {
                LOGGER.warning("Errore footer image: " + e.getMessage());
            }
        }

        builder.feed(4);
        builder.cut();

        return builder.getBytes();
    }

    // --- NUOVO METODO PER STAMPA LOGO ---
    private void printLogo(EscPosBuilder builder) {
        if (settings.getLogoBase64() != null && !settings.getLogoBase64().isEmpty() && settings.isPrintLogoEnabled()) {
            try {
                // 1. Decodifica Base64 in Immagine
                byte[] imageBytes = Base64.getDecoder().decode(settings.getLogoBase64());
                ByteArrayInputStream bis = new ByteArrayInputStream(imageBytes);
                BufferedImage img = ImageIO.read(bis);

                // 2. Converti in ESC/POS (Max width 384 per 58mm. 384 è standard sicuro)
                byte[] escPosCmd = EscPosImageUtil.getLogoBytes(img, 384);

                // 3. Aggiungi al buffer di stampa
                builder.appendBytes(escPosCmd);
                builder.feed(1); // Spazio dopo il logo

            } catch (Exception e) {
                System.err.println("Errore stampa logo avanzato: " + e.getMessage());
            }
        }
    }

    private void printIndividualTickets(javax.print.PrintService service, String receiptId, List<CartItem> items, String tableNumber) throws IOException, PrintException {
        String dateStr = DateUtils.nowReceipt();

        for (CartItem item : items) {
            int qty = item.getQuantity();
            String ticketText = item.getProduct().getTicketText();
            if (ticketText == null || ticketText.isEmpty()) ticketText = item.getProduct().getName();

            if (item.getVariantName() != null && !item.getVariantName().isEmpty()) {
                ticketText += " " + item.getVariantName();
            }

            for (int i = 0; i < qty; i++) {
                printSingleTicket(service, receiptId, ticketText, tableNumber, dateStr);
            }

            // 2. Stampa Avanzata (es. 7 Calici per la Degustazione)
            List<com.pos.model.Product.AdvancedRule> extraRules = item.getProduct().getParsedAdvancedRules();
            for (com.pos.model.Product.AdvancedRule rule : extraRules) {
                // Stampa N copie per ogni unità di prodotto venduta
                int totalCopies = rule.copies * qty;
                for (int i = 0; i < totalCopies; i++) {
                    printSingleTicket(service, receiptId, rule.label, tableNumber, dateStr);
                }
            }
        }
    }

    // Helper per stampare un singolo ticket (per evitare duplicazione codice)
    private void printSingleTicket(javax.print.PrintService service, String receiptId, String text, String table, String date) throws IOException, PrintException {
        EscPosBuilder builder = new EscPosBuilder();
        builder.init();
        builder.alignCenter();
        builder.text(" \n");
        builder.text("--- TICKET ---\n"); // O "COMANDA"

        if (table != null && !table.isEmpty()) {
            builder.setTextSize(2, 2);
            builder.setBold(true);
            builder.text("TAVOLO: " + table + "\n");
            builder.setBold(false);
            builder.setTextSize(1, 1);
        }

        builder.setTextSize(2, 2);
        builder.setBold(true);
        builder.text(text + "\n"); // Stampa il nome prodotto o la label extra (es. "Calice")
        builder.setBold(false);
        builder.setTextSize(1, 1);

        builder.text("ID: " + receiptId.split("-")[1] + "\n");
        builder.text(date.substring(11) + "\n"); // Solo ora
        builder.text("--------------\n");
        builder.feed(3);
        builder.cut();
        printBytes(service, builder.getBytes());
    }

    public void printDailyReport(DataService.DailyStats stats) {
        javax.print.PrintService service = resolvePrintService();
        if (service == null) return;

        try {
            EscPosBuilder builder = new EscPosBuilder();
            builder.init();
            builder.alignCenter();
            builder.setBold(true);
            builder.setTextSize(1, 2);
            builder.text("CHIUSURA CASSA\n");
            builder.setTextSize(1, 1);
            builder.setBold(false);
            builder.text(settings.getCurrentBusinessDate() + "\n");
            builder.text("--------------------------------\n");

            builder.alignLeft();
            builder.text("Scontrini: " + stats.getTotalReceipts() + "\n");

            builder.setBold(true);
            builder.text("Totale: " + CurrencyFormatter.format(stats.getTotalRevenue()) + "\n");
            builder.setBold(false);

            builder.text("Contanti: " + CurrencyFormatter.format(stats.getRevenueCash()) + "\n");
            builder.text("POS/Carta:      " + CurrencyFormatter.format(stats.getRevenuePos()) + "\n");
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
            LOGGER.log(Level.SEVERE, "Errore report", e);
        }
    }

    public void printManualTag(String content, int quantity) {
        javax.print.PrintService service = resolvePrintService();
        if (service == null) return;
        try {
            for (int i = 0; i < quantity; i++) {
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
            }
        } catch (Exception e) { LOGGER.log(Level.SEVERE, "Errore manual tag", e); }
    }

    // --- UTILS ---

    private javax.print.PrintService resolvePrintService() {
        Settings.PrinterConfig config = settings.getPrinterConfig();
        String printerName = config.getPrinterServiceName();
        javax.print.PrintService service = findPrintService(printerName);
        if (service == null) service = PrintServiceLookup.lookupDefaultPrintService();
        return service;
    }

    private javax.print.PrintService findPrintService(String name) {
        if (name == null || name.isEmpty()) return null;
        javax.print.PrintService[] services = PrintServiceLookup.lookupPrintServices(null, null);
        for (javax.print.PrintService service : services) {
            if (service.getName().toLowerCase().contains(name.toLowerCase())) {
                return service;
            }
        }
        return null;
    }

    private void printBytes(javax.print.PrintService service, byte[] bytes) throws PrintException {
        DocPrintJob job = service.createPrintJob();
        DocFlavor flavor = DocFlavor.BYTE_ARRAY.AUTOSENSE;
        Doc doc = new SimpleDoc(bytes, flavor, null);
        PrintRequestAttributeSet attrs = new HashPrintRequestAttributeSet();
        job.print(doc, attrs);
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
            int n = ((widthMultiplier - 1) << 4) | (heightMultiplier - 1);
            write(0x1D, 0x21, n);
        }

        public void text(String text) {
            try {
                buffer.write(text.getBytes("CP437"));
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        // NUOVO METODO AGGIUNTO
        public void appendBytes(byte[] data) {
            try {
                buffer.write(data);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        public void cut() { write(0x1D, 0x56, 66, 0); }
        public void feed(int lines) { write(0x1B, 0x64, lines); }

        public void printImage(BufferedImage image) {
            try {
                int MAX_WIDTH = 384;
                if (image.getWidth() > MAX_WIDTH) {
                    int newHeight = (int) (image.getHeight() * ((double) MAX_WIDTH / image.getWidth()));
                    BufferedImage resized = new BufferedImage(MAX_WIDTH, newHeight, BufferedImage.TYPE_INT_ARGB);
                    Graphics2D g = resized.createGraphics();
                    g.drawImage(image, 0, 0, MAX_WIDTH, newHeight, null);
                    g.dispose();
                    image = resized;
                }

                int width = image.getWidth();
                int height = image.getHeight();
                int widthBytes = (width + 7) / 8;

                write(0x1D, 0x76, 0x30, 0x00);
                write(widthBytes % 256, widthBytes / 256);
                write(height % 256, height / 256);

                for (int y = 0; y < height; y++) {
                    for (int x = 0; x < widthBytes; x++) {
                        int currentByte = 0;
                        for (int b = 0; b < 8; b++) {
                            int pixelX = x * 8 + b;
                            if (pixelX < width) {
                                int color = image.getRGB(pixelX, y);
                                int red = (color >> 16) & 0xff;
                                int green = (color >> 8) & 0xff;
                                int blue = color & 0xff;
                                int alpha = (color >> 24) & 0xff;
                                double luminance = (0.299 * red + 0.587 * green + 0.114 * blue);
                                if (alpha > 10 && luminance < 128) {
                                    currentByte |= (1 << (7 - b));
                                }
                            }
                        }
                        write(currentByte);
                    }
                }
                feed(1);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        private void write(int... bytes) { for (int b : bytes) buffer.write(b); }
        public byte[] getBytes() { return buffer.toByteArray(); }
    }
}