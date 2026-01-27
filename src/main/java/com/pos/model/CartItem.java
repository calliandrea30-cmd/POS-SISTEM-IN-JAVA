package com.pos.model;

public class CartItem {
    private Product product;
    private int quantity;
    private double unitPrice; // Snapshot of price at time of add (base price or variant price)
    private String variantName; // Null if no variant selected

    public CartItem(Product product, int quantity, String variantName, double unitPrice) {
        this.product = product;
        this.quantity = quantity;
        this.variantName = variantName;
        this.unitPrice = unitPrice;
    }

    public CartItem(Product product, int quantity) {
        this(product, quantity, null, product.getPrice());
    }

    public Product getProduct() {
        return product;
    }

    public void setProduct(Product product) {
        this.product = product;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public double getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(double unitPrice) {
        this.unitPrice = unitPrice;
    }

    public String getVariantName() {
        return variantName;
    }

    public void setVariantName(String variantName) {
        this.variantName = variantName;
    }

    public double getSubtotal() {
        return quantity * unitPrice;
    }

    public void incrementQuantity() {
        this.quantity++;
    }

    public void decrementQuantity() {
        if (this.quantity > 0) {
            this.quantity--;
        }
    }

    public String getDisplayName() {
        if (variantName != null && !variantName.isEmpty()) {
            return product.getName() + " (" + variantName + ")";
        }
        return product.getName();
    }

    public String getName() {
        return getDisplayName();
    }

    public double getTotalPrice() {
        return getSubtotal();
    }
}
