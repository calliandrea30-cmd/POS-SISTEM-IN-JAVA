package com.pos.service;

import com.pos.model.CartItem;
import com.pos.model.Settings;
import com.pos.util.CurrencyFormatter;
import com.pos.util.DateUtils;

import javax.print.*;
import javax.print.attribute.HashPrintRequestAttributeSet;
import javax.print.attribute.PrintRequestAttributeSet;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.awt.image.BufferedImage;
import java.awt.Color;
import java.awt.Graphics2D;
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
            // Se non trovo la stampante specifica, provo quella di default
            printService = PrintServiceLookup.lookupDefaultPrintService();
            if (printService == null) {
                LOGGER.severe("Nessuna stampante trovata. Impossibile stampare.");
                return;
            }
        }

        try {
            // 1. Stampa Scontrino Unico (Riepilogo)
            if (settings.isPrintSummaryTicket()) {
                byte[] summaryBytes = generateSummaryReceipt(receiptId, items, total, discount, tableNumber);
                printBytes(printService, summaryBytes);
            }

            // 2. Stampa Tagliandini Separati (Cucina/Bar)
            if (settings.isPrintIndividualTickets()) {
                printIndividualTickets(printService, receiptId, items, tableNumber);
            }

        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Errore durante la stampa", e);
        }
    }

    // --- LOGICA STAMPA IMMAGINI E TESTO ---

    private byte[] generateSummaryReceipt(String receiptId, List<CartItem> items, double total, double discount, String tableNumber) throws IOException {
        EscPosBuilder builder = new EscPosBuilder();
        builder.init();
        builder.alignCenter();

        // 1. STAMPA LOGO (Conversione PNG -> ESC/POS)
        if (settings.isReceiptUseLogo() && settings.getReceiptLogoPath() != null) {
            try {
                File imgFile = new File(settings.getReceiptLogoPath());
                if (imgFile.exists()) {
                    BufferedImage image = ImageIO.read(imgFile);
                    builder.printImage(image);
                }
            } catch (Exception e) {
                LOGGER.warning("Impossibile stampare il logo: " + e.getMessage());
            }
        }

        // 2. INTESTAZIONE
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

        // 3. ARTICOLI
        for (CartItem item : items) {
            String name = item.getProduct().getName();
            // Tronca nome se troppo lungo per evitare a capo brutti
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

        // 4. TOTALI
        if (discount > 0) {
            double subtotal = total + discount;
            builder.text(String.format("Subtotale: %s\n", CurrencyFormatter.format(subtotal)));
            builder.text(String.format("Sconto:   -%s\n", CurrencyFormatter.format(discount)));
        }

        builder.alignRight();
        builder.setBold(true);
        builder.setTextSize(1, 2); // Altezza doppia per il totale
        builder.text(String.format("TOTALE: %s\n", CurrencyFormatter.format(total)));
        builder.setTextSize(1, 1);
        builder.setBold(false);

        // 5. FOOTER E TAGLIO
        builder.alignCenter();
        builder.text("================================\n");
        for (String note : settings.getReceiptNotes()) {
            if(!note.trim().isEmpty()) builder.text(note + "\n");
        }
        builder.text("\nGrazie e Arrivederci!\n");

        // 6. FOOTER IMAGE
        if (settings.getReceiptFooterImagePath() != null) {
            try {
                File imgFile = new File(settings.getReceiptFooterImagePath());
                if (imgFile.exists()) {
                    BufferedImage image = ImageIO.read(imgFile);
                    builder.printImage(image);
                }
            } catch (Exception e) {
                LOGGER.warning("Impossibile stampare footer image: " + e.getMessage());
            }
        }

        builder.feed(4); // Avanza carta
        builder.cut();   // Taglia

        return builder.getBytes();
    }

    // --- METODI ACCESSORI (Tagliandini, Report, Fortune) ---

    private void printIndividualTickets(javax.print.PrintService service, String receiptId, List<CartItem> items, String tableNumber) throws IOException, PrintException {
        String dateStr = DateUtils.nowReceipt();

        for (CartItem item : items) {
            int qty = item.getQuantity();
            String ticketText = item.getProduct().getTicketText();
            if (ticketText == null || ticketText.isEmpty()) ticketText = item.getProduct().getName();

            // Stampa un biglietto per ogni unità (es. 3 birre = 3 biglietti)
            for (int i = 0; i < qty; i++) {
                EscPosBuilder builder = new EscPosBuilder();
                builder.init();
                builder.alignCenter();

                builder.text(" \n"); // Spazietto iniziale
                builder.text("--- ORDINE ---\n");

                // Testo Grande per la cucina/bar
                int size = settings.getReceiptFontSize();
                builder.setTextSize(size + 1, size + 1);
                builder.setBold(true);
                builder.text(ticketText + "\n");
                builder.setBold(false);
                builder.setTextSize(1, 1);

                if (tableNumber != null && !tableNumber.isEmpty()) {
                    builder.text("Tav: " + tableNumber + "\n");
                }

                builder.text("ID: " + receiptId.split("-")[1] + "\n"); // Solo l'ultima parte dell'ID
                builder.text(dateStr.substring(11) + "\n"); // Solo l'ora
                builder.text("--------------\n");

                builder.feed(3);
                builder.cut();
                printBytes(service, builder.getBytes());
            }
        }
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
            builder.text("REPORT GIORNALIERO\n");
            builder.setTextSize(1, 1);
            builder.setBold(false);
            builder.text(settings.getCurrentBusinessDate() + "\n");
            builder.text("--------------------------------\n");

            builder.alignLeft();
            builder.text("Scontrini: " + stats.getTotalReceipts() + "\n");

            builder.setBold(true);
            builder.text("Incasso TOT: " + CurrencyFormatter.format(stats.getTotalRevenue()) + "\n");
            builder.setBold(false);

            builder.text("Incasso Contanti: " + CurrencyFormatter.format(stats.getRevenueCash()) + "\n");
            builder.text("Incasso POS:      " + CurrencyFormatter.format(stats.getRevenuePos()) + "\n");
            builder.text("--------------------------------\n");

            builder.text("Dettaglio Articoli:\n");
            stats.getItemQuantities().entrySet().stream()
                .sorted((e1, e2) -> e2.getValue().compareTo(e1.getValue()))
                .forEach(e -> builder.text(String.format("%-20s : %d\n", e.getKey(), e.getValue())));

            builder.text("--------------------------------\n");
            builder.feed(4);
            builder.cut();
            printBytes(service, builder.getBytes());
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Errore stampa report", e);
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

    public void printFortuneTicket(String code) {
        javax.print.PrintService service = resolvePrintService();
        if (service == null) return;
        try {
            EscPosBuilder builder = new EscPosBuilder();
            builder.init();
            builder.alignCenter();
            builder.text("********************************\n");
            builder.setBold(true);
            builder.setTextSize(2, 2);
            builder.text("HAI VINTO!\n");
            builder.setTextSize(1, 1);
            builder.text("\nCodice Coupon:\n");
            builder.setTextSize(3, 3);
            builder.text(code + "\n");
            builder.setTextSize(1, 1);
            builder.setBold(false);
            builder.text("********************************\n");
            builder.feed(4);
            builder.cut();
            printBytes(service, builder.getBytes());
        } catch (Exception e) { LOGGER.log(Level.SEVERE, "Errore fortune", e); }
    }

    // --- UTILITÀ ---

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

    // --- CLASSE INTERNA PER COSTRUIRE I COMANDI ESC/POS (INCLUSE IMMAGINI) ---

    private static class EscPosBuilder {
        private ByteArrayOutputStream buffer = new ByteArrayOutputStream();

        public void init() { write(0x1B, 0x40); } // ESC @ (Reset)
        public void alignLeft() { write(0x1B, 0x61, 0x00); }
        public void alignCenter() { write(0x1B, 0x61, 0x01); }
        public void alignRight() { write(0x1B, 0x61, 0x02); }
        public void setBold(boolean bold) { write(0x1B, 0x45, bold ? 1 : 0); }

        public void setTextSize(int widthMultiplier, int heightMultiplier) {
            if (widthMultiplier > 8) widthMultiplier = 8;
            if (heightMultiplier > 8) heightMultiplier = 8;
            int n = ((widthMultiplier - 1) << 4) | (heightMultiplier - 1);
            write(0x1D, 0x21, n); // GS ! n
        }

        public void text(String text) {
            try {
                // CP437 è la codifica standard per le stampanti termiche (gestisce meglio le lettere accentate base)
                // Se hai problemi con € o accenti, a volte serve CP858 o PC850
                buffer.write(text.getBytes("CP437"));
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        public void cut() {
            write(0x1D, 0x56, 66, 0); // GS V 66 0 (Taglio parziale)
        }

        public void feed(int lines) {
            write(0x1B, 0x64, lines); // ESC d n
        }

        // --- ALGORITMO PER STAMPARE IMMAGINI (GS v 0) ---
        public void printImage(BufferedImage image) {
            try {
                // 1. Ridimensiona l'immagine se troppo larga (Max 384px per stampanti 58mm, 576px per 80mm)
                // Usiamo 384 come safe-default per essere sicuri che entri ovunque
                int MAX_WIDTH = 384;
                if (image.getWidth() > MAX_WIDTH) {
                    int newHeight = (int) (image.getHeight() * ((double) MAX_WIDTH / image.getWidth()));
                    BufferedImage resized = new BufferedImage(MAX_WIDTH, newHeight, BufferedImage.TYPE_INT_ARGB);
                    Graphics2D g = resized.createGraphics();
                    g.drawImage(image, 0, 0, MAX_WIDTH, newHeight, null);
                    g.dispose();
                    image = resized;
                }

                // 2. Converti in Bianco e Nero (Thresholding)
                int width = image.getWidth();
                int height = image.getHeight();
                // La larghezza in byte deve essere divisibile per 8
                int widthBytes = (width + 7) / 8;

                // Header comando Raster Bit Image: GS v 0 m xL xH yL yH
                write(0x1D, 0x76, 0x30, 0x00);
                write(widthBytes % 256, widthBytes / 256); // xL, xH (bytes di larghezza)
                write(height % 256, height / 256);       // yL, yH (pixel di altezza)

                // 3. Scrivi i dati dei pixel
                for (int y = 0; y < height; y++) {
                    for (int x = 0; x < widthBytes; x++) {
                        int currentByte = 0;
                        for (int b = 0; b < 8; b++) {
                            int pixelX = x * 8 + b;
                            if (pixelX < width) {
                                // Ottieni colore
                                int color = image.getRGB(pixelX, y);
                                int red = (color >> 16) & 0xff;
                                int green = (color >> 8) & 0xff;
                                int blue = color & 0xff;
                                int alpha = (color >> 24) & 0xff;

                                // Calcola luminosità (Luma)
                                double luminance = (0.299 * red + 0.587 * green + 0.114 * blue);

                                // Se è scuro (< 128) e non trasparente, è un punto nero (bit 1)
                                if (alpha > 10 && luminance < 128) {
                                    currentByte |= (1 << (7 - b));
                                }
                            }
                        }
                        write(currentByte);
                    }
                }

                // Spazietto dopo il logo
                feed(1);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        private void write(int... bytes) {
            for (int b : bytes) buffer.write(b);
        }

        public byte[] getBytes() { return buffer.toByteArray(); }
    }
}
