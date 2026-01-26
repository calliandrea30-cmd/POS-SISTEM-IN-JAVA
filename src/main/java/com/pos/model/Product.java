package com.pos.model;

import com.opencsv.bean.CsvBindByName;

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

    @CsvBindByName(column = "stock_qty")
    private int stockQuantity;

    @CsvBindByName(column = "manage_stock")
    private boolean manageStock;

    public Product() {
    }

    public Product(String name, double price, String category, String ticketText, String buttonColor, String advancedPrint) {
        this.name = name;
        this.price = price;
        this.category = category;
        this.ticketText = ticketText;
        this.buttonColor = buttonColor;
        this.advancedPrint = advancedPrint;
        this.manageStock = false;
        this.stockQuantity = 0;
    }

    // Extended constructor
    public Product(String name, double price, String category, String ticketText, String buttonColor, String advancedPrint, String imagePath, int stockQuantity, boolean manageStock) {
        this.name = name;
        this.price = price;
        this.category = category;
        this.ticketText = ticketText;
        this.buttonColor = buttonColor;
        this.advancedPrint = advancedPrint;
        this.imagePath = imagePath;
        this.stockQuantity = stockQuantity;
        this.manageStock = manageStock;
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

    public int getStockQuantity() {
        return stockQuantity;
    }

    public void setStockQuantity(int stockQuantity) {
        this.stockQuantity = stockQuantity;
    }

    public void decreaseStock(int qty) {
        this.stockQuantity -= qty;
    }

    public boolean isManageStock() {
        return manageStock;
    }

    public void setManageStock(boolean manageStock) {
        this.manageStock = manageStock;
    }

    @Override
    public String toString() {
        return "Product{" +
                "name='" + name + '\'' +
                ", price=" + price +
                ", category='" + category + '\'' +
                ", stock=" + stockQuantity +
                '}';
    }
}
