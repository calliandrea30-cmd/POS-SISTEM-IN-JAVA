package com.pos.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.opencsv.bean.CsvToBeanBuilder;
import com.opencsv.bean.StatefulBeanToCsv;
import com.opencsv.bean.StatefulBeanToCsvBuilder;
import com.pos.model.Product;
import com.pos.model.Sale;
import com.pos.model.Settings;
import com.pos.util.DateUtils;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

public class DataService {

    private static final Logger LOGGER = Logger.getLogger(DataService.class.getName());
    private static final String DATA_DIR = "data";
    private static final String SALES_DIR = "sales";
    private static final String BACKUPS_DIR = "backups";
    private static final String PRODUCTS_FILE = "products.csv";
    private static final String SETTINGS_FILE = "settings.json";
    private static final String IMAGES_DIR = "images";

    private final ObjectMapper objectMapper;
    private final Path dataPath;
    private final Path salesPath;
    private final Path backupsPath;
    private final Path imagesPath;
    private Settings currentSettings;

    public DataService() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.enable(SerializationFeature.INDENT_OUTPUT);

        this.dataPath = Paths.get(System.getProperty("user.dir"), DATA_DIR);
        this.salesPath = dataPath.resolve(SALES_DIR);
        this.backupsPath = dataPath.resolve(BACKUPS_DIR);
        this.imagesPath = dataPath.resolve(IMAGES_DIR);

        ensureDirectories();
        performBackup();
    }

    private void ensureDirectories() {
        try {
            if (!Files.exists(dataPath)) Files.createDirectories(dataPath);
            if (!Files.exists(salesPath)) Files.createDirectories(salesPath);
            if (!Files.exists(backupsPath)) Files.createDirectories(backupsPath);
            if (!Files.exists(imagesPath)) Files.createDirectories(imagesPath);
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Could not create data directories", e);
        }
    }

    public void performBackup() {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"));
        String zipFileName = "backup_" + timestamp + ".zip";
        Path zipFile = backupsPath.resolve(zipFileName);

        try (FileOutputStream fos = new FileOutputStream(zipFile.toFile());
             ZipOutputStream zos = new ZipOutputStream(fos);
             Stream<Path> walk = Files.walk(dataPath)) {

            walk.filter(path -> !Files.isDirectory(path))
                .forEach(path -> {
                    // Exclude backups directory to avoid recursion
                    if (path.toString().contains(File.separator + BACKUPS_DIR + File.separator) ||
                        path.getParent().equals(backupsPath)) {
                        return;
                    }

                    ZipEntry zipEntry = new ZipEntry(dataPath.relativize(path).toString());
                    try {
                        zos.putNextEntry(zipEntry);
                        Files.copy(path, zos);
                        zos.closeEntry();
                    } catch (IOException e) {
                        LOGGER.log(Level.WARNING, "Error zipping file: " + path, e);
                    }
                });

            LOGGER.info("Backup created successfully: " + zipFile);
            rotateBackups();

        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Error creating backup", e);
        }
    }

    private void rotateBackups() {
        try (Stream<Path> files = Files.list(backupsPath)) {
            LocalDateTime threshold = LocalDateTime.now().minus(10, ChronoUnit.DAYS);

            files.filter(p -> p.toString().endsWith(".zip"))
                 .forEach(p -> {
                     try {
                         LocalDateTime fileTime = LocalDateTime.ofInstant(
                                 Files.getLastModifiedTime(p).toInstant(),
                                 java.time.ZoneId.systemDefault());

                         if (fileTime.isBefore(threshold)) {
                             Files.delete(p);
                             LOGGER.info("Deleted old backup: " + p);
                         }
                     } catch (IOException e) {
                         LOGGER.warning("Error processing backup file for rotation: " + p);
                     }
                 });
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Error rotating backups", e);
        }
    }

    public Path getImagesPath() {
        return imagesPath;
    }

    public List<Product> getProducts() {
        return loadProducts();
    }

    public List<Product> loadProducts() {
        Path path = dataPath.resolve(PRODUCTS_FILE);
        if (!Files.exists(path)) {
            LOGGER.info("Products file not found, creating default.");
            List<Product> defaults = createDefaultProducts();
            saveProducts(defaults);
            return defaults;
        }

        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            return new CsvToBeanBuilder<Product>(reader)
                    .withType(Product.class)
                    .build()
                    .parse();
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error loading products", e);
            return new ArrayList<>();
        }
    }

    public void saveProducts(List<Product> products) {
        Path path = dataPath.resolve(PRODUCTS_FILE);
        try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            StatefulBeanToCsv<Product> beanToCsv = new StatefulBeanToCsvBuilder<Product>(writer).build();
            beanToCsv.write(products);
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error saving products", e);
        }
    }

    private List<Product> createDefaultProducts() {
        List<Product> list = new ArrayList<>();
        list.add(new Product("Panino salamella", 5.0, "Cucina", "CUCINA", "#FF6B6B", "[]", null, "{}"));
        list.add(new Product("Patatine", 3.0, "Cucina", "CUCINA", "#FF6B6B", "[]", null, "{}"));
        list.add(new Product("Birra media", 5.0, "Bar", "BIRRA", "#4ECDC4", "[]", null, "{}"));
        list.add(new Product("Acqua", 1.5, "Bar", "", "#45B7D1", "[]", null, "{}"));
        return list;
    }

    public Settings getSettings() {
        if (this.currentSettings == null) {
            loadSettings();
        }
        return this.currentSettings;
    }

    public Settings loadSettings() {
        Path path = dataPath.resolve(SETTINGS_FILE);
        if (!Files.exists(path)) {
            LOGGER.info("Settings file not found, creating default.");
            Settings defaults = new Settings();
            defaults.setCurrentBusinessDate(DateUtils.todayFile());
            saveSettings(defaults);
            this.currentSettings = defaults;
            return defaults;
        }

        try {
            this.currentSettings = objectMapper.readValue(path.toFile(), Settings.class);
            if (this.currentSettings.getCurrentBusinessDate() == null) {
                this.currentSettings.setCurrentBusinessDate(DateUtils.todayFile());
            }
            return this.currentSettings;
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Error loading settings", e);
            Settings defaults = new Settings();
            this.currentSettings = defaults;
            return defaults;
        }
    }

    public void saveSettings(Settings settings) {
        Path path = dataPath.resolve(SETTINGS_FILE);
        try {
            objectMapper.writeValue(path.toFile(), settings);
            this.currentSettings = settings;
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Error saving settings", e);
        }
    }

    public void saveSettings() {
        if (currentSettings != null) {
            saveSettings(currentSettings);
        }
    }

    public synchronized void recordSale(String receiptId, String tableNum, String item, double unitPrice, int qty, double subtotal, String method) {
        Sale sale = new Sale();
        sale.setTimestamp(DateUtils.nowIso());
        sale.setReceiptId(receiptId);
        sale.setTableNumber(tableNum);
        sale.setItem(item);
        sale.setUnitPrice(unitPrice);
        sale.setQuantity(qty);
        sale.setSubtotal(subtotal);
        sale.setPaymentMethod(method);
        recordSale(sale);
    }

    public synchronized void recordSale(Sale sale) {
        String dateStr = (currentSettings != null) ? currentSettings.getCurrentBusinessDate() : DateUtils.todayFile();
        String filename = dateStr + "-sales.csv";
        Path path = salesPath.resolve(filename);
        boolean isNew = !Files.exists(path);

        try (Writer writer = new OutputStreamWriter(new FileOutputStream(path.toFile(), true), StandardCharsets.UTF_8)) {
             if (isNew) {
                 writer.write("\"timestamp\",\"receipt_id\",\"table_number\",\"item\",\"unit_price\",\"qty\",\"subtotal\",\"payment_method\"\n");
             }

             String line = String.format(java.util.Locale.US, "\"%s\",\"%s\",\"%s\",\"%s\",\"%.2f\",\"%d\",\"%.2f\",\"%s\"\n",
                     escape(sale.getTimestamp()),
                     escape(sale.getReceiptId()),
                     escape(sale.getTableNumber()),
                     escape(sale.getItem()),
                     sale.getUnitPrice(),
                     sale.getQuantity(),
                     sale.getSubtotal(),
                     escape(sale.getPaymentMethod())
             );
             writer.write(line);
        } catch (IOException e) {
             LOGGER.log(Level.SEVERE, "Error recording sale", e);
        }
    }

    public DailyStats getDailyStats() {
        String dateStr = (currentSettings != null) ? currentSettings.getCurrentBusinessDate() : DateUtils.todayFile();
        return getStatsForDate(dateStr);
    }

    public DailyStats getStatsForDate(String dateStr) {
        String filename = dateStr + "-sales.csv";
        Path path = salesPath.resolve(filename);

        DailyStats stats = new DailyStats();
        if (!Files.exists(path)) return stats;

        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            List<Sale> sales = new CsvToBeanBuilder<Sale>(reader)
                    .withType(Sale.class)
                    .build()
                    .parse();

            Set<String> uniqueReceipts = new HashSet<>();
            Map<String, Integer> itemQuantities = new HashMap<>();
            double totalRevenue = 0.0;
            double cashRevenue = 0.0;
            double posRevenue = 0.0;

            for (Sale sale : sales) {
                if (sale.getReceiptId() != null && !sale.getReceiptId().isEmpty()) {
                    uniqueReceipts.add(sale.getReceiptId());
                }

                String itemName = sale.getItem();
                if (itemName != null && !itemName.isEmpty() && !itemName.startsWith("SCONTO")) {
                    itemQuantities.put(itemName, itemQuantities.getOrDefault(itemName, 0) + sale.getQuantity());
                }

                totalRevenue += sale.getSubtotal();

                // Split Revenue Logic
                if ("Contanti".equalsIgnoreCase(sale.getPaymentMethod())) {
                    cashRevenue += sale.getSubtotal();
                } else {
                    // Assumiamo che tutto ciò che non è contanti sia POS/Carta o altro tracciabile
                    posRevenue += sale.getSubtotal();
                }
            }

            stats.setTotalReceipts(uniqueReceipts.size());
            stats.setTotalRevenue(totalRevenue);
            stats.setRevenueCash(cashRevenue);
            stats.setRevenuePos(posRevenue);
            stats.setItemQuantities(itemQuantities);

        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error reading daily stats", e);
        }

        return stats;
    }

    public List<Sale> getAllSales() {
        List<Sale> allSales = new ArrayList<>();
        try (Stream<Path> paths = Files.list(salesPath)) {
            paths.filter(p -> p.toString().endsWith("-sales.csv"))
                 .sorted(Comparator.comparing(Path::getFileName))
                 .forEach(path -> {
                     try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                         List<Sale> sales = new CsvToBeanBuilder<Sale>(reader)
                                 .withType(Sale.class)
                                 .build()
                                 .parse();
                         allSales.addAll(sales);
                     } catch (Exception e) {
                         LOGGER.log(Level.WARNING, "Error reading sales file: " + path, e);
                     }
                 });
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Error listing sales files", e);
        }
        return allSales;
    }

    public void resetBusinessDay() {
        if (currentSettings == null) loadSettings();
        String newDate = DateUtils.todayFile();
        currentSettings.setCurrentBusinessDate(newDate);
        saveSettings(currentSettings);
        LOGGER.info("Business Day reset to: " + newDate);
    }

    public synchronized String generateReceiptId() {
        // Logic: YYYYMMDD-NNN
        // We need to scan today's file to find the max NNN
        String dateStr = (currentSettings != null) ? currentSettings.getCurrentBusinessDate() : DateUtils.todayFile();
        String prefix = dateStr.replace("-", "");

        int maxId = 0;
        DailyStats stats = getDailyStats(); // Re-reading file, slightly inefficient but safe
        // However, stats doesn't give us IDs. We need to look at raw file or keep state.
        // Let's read the file to find the last ID matching prefix.

        String filename = dateStr + "-sales.csv";
        Path path = salesPath.resolve(filename);
        if (Files.exists(path)) {
            try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                List<Sale> sales = new CsvToBeanBuilder<Sale>(reader).withType(Sale.class).build().parse();
                for (Sale s : sales) {
                    String rid = s.getReceiptId();
                    if (rid != null && rid.startsWith(prefix + "-")) {
                        try {
                            int num = Integer.parseInt(rid.substring(rid.lastIndexOf('-') + 1));
                            if (num > maxId) maxId = num;
                        } catch (NumberFormatException ignored) {}
                    }
                }
            } catch (Exception ignored) {}
        }

        return String.format("%s-%03d", prefix, maxId + 1);
    }

    public List<String> getTopSellers(int limit) {
        Map<String, Integer> globalQuantities = new HashMap<>();

        try {
            if (Files.exists(salesPath)) {
                Files.list(salesPath)
                    .filter(p -> p.toString().endsWith("-sales.csv"))
                    .forEach(path -> {
                        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                            List<Sale> sales = new CsvToBeanBuilder<Sale>(reader)
                                    .withType(Sale.class)
                                    .build()
                                    .parse();
                            for (Sale sale : sales) {
                                String item = sale.getItem();
                                if (item != null && !item.isEmpty() && !item.startsWith("SCONTO")) {
                                    globalQuantities.put(item, globalQuantities.getOrDefault(item, 0) + sale.getQuantity());
                                }
                            }
                        } catch (Exception e) {
                            LOGGER.log(Level.WARNING, "Error processing sales file: " + path, e);
                        }
                    });
            }
        } catch (IOException e) {
             LOGGER.log(Level.SEVERE, "Error listing sales files", e);
        }

        return globalQuantities.entrySet().stream()
                .sorted((e1, e2) -> e2.getValue().compareTo(e1.getValue()))
                .limit(limit)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
    }

    private String escape(String s) {
        if (s == null) return "";
        return s.replace("\"", "\"\"");
    }

    public static class DailyStats {
        private int totalReceipts;
        private double totalRevenue;
        private double revenueCash;
        private double revenuePos;
        private Map<String, Integer> itemQuantities = new HashMap<>();

        public int getTotalReceipts() { return totalReceipts; }
        public void setTotalReceipts(int totalReceipts) { this.totalReceipts = totalReceipts; }

        public double getTotalRevenue() { return totalRevenue; }
        public void setTotalRevenue(double totalRevenue) { this.totalRevenue = totalRevenue; }

        public double getRevenueCash() { return revenueCash; }
        public void setRevenueCash(double revenueCash) { this.revenueCash = revenueCash; }

        public double getRevenuePos() { return revenuePos; }
        public void setRevenuePos(double revenuePos) { this.revenuePos = revenuePos; }

        public Map<String, Integer> getItemQuantities() { return itemQuantities; }
        public void setItemQuantities(Map<String, Integer> itemQuantities) { this.itemQuantities = itemQuantities; }
    }
}
