package com.pos.model;

import com.opencsv.bean.CsvBindByName;

public class Sale {

    @CsvBindByName(column = "timestamp")
    private String timestamp;

    @CsvBindByName(column = "receipt_id")
    private String receiptId;

    @CsvBindByName(column = "table_number")
    private String tableNumber;

    @CsvBindByName(column = "item")
    private String itemName;

    @CsvBindByName(column = "unit_price")
    private double unitPrice;

    @CsvBindByName(column = "qty")
    private int quantity;

    @CsvBindByName(column = "subtotal")
    private double subtotal;

    @CsvBindByName(column = "payment_method")
    private String paymentMethod;

    public Sale() {
    }

    public Sale(String timestamp, String receiptId, String tableNumber, String itemName, double unitPrice, int quantity, double subtotal, String paymentMethod) {
        this.timestamp = timestamp;
        this.receiptId = receiptId;
        this.tableNumber = tableNumber;
        this.itemName = itemName;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
        this.subtotal = subtotal;
        this.paymentMethod = paymentMethod;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }

    public String getReceiptId() {
        return receiptId;
    }

    public void setReceiptId(String receiptId) {
        this.receiptId = receiptId;
    }

    public String getTableNumber() {
        return tableNumber;
    }

    public void setTableNumber(String tableNumber) {
        this.tableNumber = tableNumber;
    }

    public String getItemName() {
        return itemName;
    }

    public void setItemName(String itemName) {
        this.itemName = itemName;
    }

    public double getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(double unitPrice) {
        this.unitPrice = unitPrice;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public double getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(double subtotal) {
        this.subtotal = subtotal;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }
}
