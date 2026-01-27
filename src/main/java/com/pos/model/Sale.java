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
    private String item;

    @CsvBindByName(column = "unit_price")
    private double unitPrice;

    @CsvBindByName(column = "qty")
    private int qty;

    @CsvBindByName(column = "subtotal")
    private double subtotal;

    @CsvBindByName(column = "payment_method")
    private String paymentMethod;

    public Sale() {
    }

    public Sale(String timestamp, String receiptId, String tableNumber, String item, double unitPrice, int qty, double subtotal, String paymentMethod) {
        this.timestamp = timestamp;
        this.receiptId = receiptId;
        this.tableNumber = tableNumber;
        this.item = item;
        this.unitPrice = unitPrice;
        this.qty = qty;
        this.subtotal = subtotal;
        this.paymentMethod = paymentMethod;
    }

    // Getters and Setters

    public String getTimestamp() { return timestamp; }
    public void setTimestamp(String timestamp) { this.timestamp = timestamp; }

    public String getReceiptId() { return receiptId; }
    public void setReceiptId(String receiptId) { this.receiptId = receiptId; }

    public String getTableNumber() { return tableNumber; }
    public void setTableNumber(String tableNumber) { this.tableNumber = tableNumber; }

    public String getItem() { return item; }
    public void setItem(String item) { this.item = item; }

    public double getUnitPrice() { return unitPrice; }
    public void setUnitPrice(double unitPrice) { this.unitPrice = unitPrice; }

    public int getQty() { return qty; }
    public void setQty(int qty) { this.qty = qty; }

    public int getQuantity() { return qty; }
    public void setQuantity(int qty) { this.qty = qty; }

    public String getItemName() { return item; }

    public double getSubtotal() { return subtotal; }
    public void setSubtotal(double subtotal) { this.subtotal = subtotal; }

    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
}
