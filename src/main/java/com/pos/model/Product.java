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

    public Product() {
    }

    public Product(String name, double price, String category, String ticketText, String buttonColor, String advancedPrint) {
        this.name = name;
        this.price = price;
        this.category = category;
        this.ticketText = ticketText;
        this.buttonColor = buttonColor;
        this.advancedPrint = advancedPrint;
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

    @Override
    public String toString() {
        return "Product{" +
                "name='" + name + '\'' +
                ", price=" + price +
                ", category='" + category + '\'' +
                ", ticketText='" + ticketText + '\'' +
                ", buttonColor='" + buttonColor + '\'' +
                ", advancedPrint='" + advancedPrint + '\'' +
                '}';
    }
}
