package com.pos.model;

import com.opencsv.bean.CsvBindByName;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Product {

    @CsvBindByName(column = "name")
    private String name;

    @CsvBindByName(column = "price")
    private double price;

    @CsvBindByName(column = "category")
    private String category;

    @CsvBindByName(column = "ticket_text")
    private String ticketText;

    @CsvBindByName(column = "button_color")
    private String buttonColor;

    @CsvBindByName(column = "advanced_print")
    private String advancedPrint;

    @CsvBindByName(column = "image_path")
    private String imagePath;

    @CsvBindByName(column = "variants")
    private String variants; // JSON string: {"Small": 5.0, "Large": 8.0}

    @CsvBindByName(column = "manage_stock")
    private boolean manageStock;

    @CsvBindByName(column = "stock_qty")
    private Integer stockQuantity;

    private static final ObjectMapper mapper = new ObjectMapper();

    public Product() {
    }

    public Product(String name, double price, String category) {
        this(name, price, category, "", "", "", "", "{}");
    }

    public Product(String name, double price, String category, String ticketText, String buttonColor, String advancedPrint, String imagePath, String variants) {
        this.name = name;
        this.price = price;
        this.category = category;
        this.ticketText = ticketText;
        this.buttonColor = buttonColor;
        this.advancedPrint = advancedPrint;
        this.imagePath = imagePath;
        this.variants = variants;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getTicketText() {
        return ticketText;
    }

    public void setTicketText(String ticketText) {
        this.ticketText = ticketText;
    }

    public String getButtonColor() {
        return buttonColor;
    }

    public void setButtonColor(String buttonColor) {
        this.buttonColor = buttonColor;
    }

    public String getAdvancedPrint() {
        return advancedPrint;
    }

    public void setAdvancedPrint(String advancedPrint) {
        this.advancedPrint = advancedPrint;
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }

    public String getVariants() {
        return variants;
    }

    public void setVariants(String variants) {
        this.variants = variants;
    }

    public Map<String, Double> getVariantsMap() {
        if (variants == null || variants.isEmpty() || variants.equals("[]")) {
            return new HashMap<>();
        }
        try {
            return mapper.readValue(variants, new TypeReference<Map<String, Double>>() {});
        } catch (IOException e) {
            return new HashMap<>();
        }
    }

    public void setVariantsMap(Map<String, Double> map) {
        try {
            this.variants = mapper.writeValueAsString(map);
        } catch (IOException e) {
            this.variants = "{}";
        }
    }

    public boolean isManageStock() { return manageStock; }
    public void setManageStock(boolean manageStock) { this.manageStock = manageStock; }

    public Integer getStockQuantity() { return stockQuantity; }
    public void setStockQuantity(Integer stockQuantity) { this.stockQuantity = stockQuantity; }

    // Helper per parsare le regole (Formato semplice: "Testo,Copie;Testo,Copie")
    public List<AdvancedRule> getParsedAdvancedRules() {
        List<AdvancedRule> rules = new ArrayList<>();
        if (advancedPrint != null && !advancedPrint.isEmpty()) {
            String[] parts = advancedPrint.split(";");
            for (String part : parts) {
                String[] sub = part.split(",");
                if (sub.length == 2) {
                    try {
                        rules.add(new AdvancedRule(sub[0].trim(), Integer.parseInt(sub[1].trim())));
                    } catch (NumberFormatException e) { /* Ignora errori parsing */ }
                }
            }
        }
        return rules;
    }

    // Classe interna per le regole
    public static class AdvancedRule {
        public String label;
        public int copies;
        public AdvancedRule(String l, int c) { label = l; copies = c; }
    }

    @Override
    public String toString() {
        return name;
    }
}
