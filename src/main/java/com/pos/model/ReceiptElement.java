package com.pos.model;

import java.io.Serializable;

public class ReceiptElement implements Serializable {
    public enum Type {
        TEXT,           // Testo semplice o con variabili {{data}}
        IMAGE,          // Logo o immagine
        BARCODE,        // Codice a barre
        QRCODE,         // QR Code
        SEPARATOR,      // Linea tratteggiata
        ITEM_LIST,      // La lista dei prodotti (loop automatico)
        CUT             // Taglio carta
    }

    private Type type;
    private String content; // Es: "Pizzeria Roma" oppure path immagine, o "{{total}}"
    private String alignment; // "LEFT", "CENTER", "RIGHT"
    private boolean bold;
    private boolean doubleHeight;

    public ReceiptElement() {}

    public ReceiptElement(Type type, String content, String alignment, boolean bold, boolean doubleHeight) {
        this.type = type;
        this.content = content;
        this.alignment = alignment;
        this.bold = bold;
        this.doubleHeight = doubleHeight;
    }

    // Getters and Setters
    public Type getType() { return type; }
    public void setType(Type type) { this.type = type; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getAlignment() { return alignment; }
    public void setAlignment(String alignment) { this.alignment = alignment; }

    public boolean isBold() { return bold; }
    public void setBold(boolean bold) { this.bold = bold; }

    public boolean isDoubleHeight() { return doubleHeight; }
    public void setDoubleHeight(boolean doubleHeight) { this.doubleHeight = doubleHeight; }

    @Override
    public String toString() {
        return type + ": " + (content != null ? content : "");
    }
}