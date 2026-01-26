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
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class DataService {

    private static final Logger LOGGER = Logger.getLogger(DataService.class.getName());
    private static final String DATA_DIR = "data";
    private static final String SALES_DIR = "sales";
    private static final String PRODUCTS_FILE = "products.csv";
    private static final String SETTINGS_FILE = "settings.json";

    private final ObjectMapper objectMapper;
    private final Path dataPath;
    private final Path salesPath;

    public DataService() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.enable(SerializationFeature.INDENT_OUTPUT);

        this.dataPath = Paths.get(System.getProperty("user.dir"), DATA_DIR);
        this.salesPath = dataPath.resolve(SALES_DIR);

        ensureDirectories();
    }

    private void ensureDirectories() {
        try {
            if (!Files.exists(dataPath)) Files.createDirectories(dataPath);
            if (!Files.exists(salesPath)) Files.createDirectories(salesPath);
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Could not create data directories", e);
        }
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
        list.add(new Product("Panino salamella", 5.0, "Cucina", "CUCINA", "", "[]"));
        list.add(new Product("Patatine", 3.0, "Cucina", "CUCINA", "", "[]"));
        list.add(new Product("Birra media", 5.0, "Bar", "BIRRA", "", "[]"));
        list.add(new Product("Acqua", 1.5, "Bar", "", "", "[]"));
        return list;
    }

    public Settings loadSettings() {
        Path path = dataPath.resolve(SETTINGS_FILE);
        if (!Files.exists(path)) {
            LOGGER.info("Settings file not found, creating default.");
            Settings defaults = new Settings();
            saveSettings(defaults);
            return defaults;
        }

        try {
            return objectMapper.readValue(path.toFile(), Settings.class);
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Error loading settings", e);
            return new Settings(); // Return default if error
        }
    }

    public void saveSettings(Settings settings) {
        Path path = dataPath.resolve(SETTINGS_FILE);
        try {
            objectMapper.writeValue(path.toFile(), settings);
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Error saving settings", e);
        }
    }

    public synchronized void recordSale(Sale sale) {
        String filename = DateUtils.todayFile() + "-sales.csv";
        Path path = salesPath.resolve(filename);
        boolean isNew = !Files.exists(path);

        try (Writer writer = new OutputStreamWriter(new FileOutputStream(path.toFile(), true), StandardCharsets.UTF_8)) {
             if (isNew) {
                 writer.write("\"timestamp\",\"receipt_id\",\"table_number\",\"item\",\"unit_price\",\"qty\",\"subtotal\",\"payment_method\"\n");
             }

             // Simple CSV escaping and dot-decimal formatting for numbers
             String line = String.format(java.util.Locale.US, "\"%s\",\"%s\",\"%s\",\"%s\",\"%.2f\",\"%d\",\"%.2f\",\"%s\"\n",
                     escape(sale.getTimestamp()),
                     escape(sale.getReceiptId()),
                     escape(sale.getTableNumber()),
                     escape(sale.getItemName()),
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

    private String escape(String s) {
        if (s == null) return "";
        return s.replace("\"", "\"\"");
    }
}
