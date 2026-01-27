package com.pos.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class ReceiptTemplate implements Serializable {
    private String name;
    private boolean isDefault;
    private List<ReceiptElement> elements;

    public ReceiptTemplate() {
        this.elements = new ArrayList<>();
    }

    public ReceiptTemplate(String name) {
        this.name = name;
        this.elements = new ArrayList<>();
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public boolean isDefault() { return isDefault; }
    public void setDefault(boolean aDefault) { isDefault = aDefault; }

    public List<ReceiptElement> getElements() { return elements; }
    public void setElements(List<ReceiptElement> elements) { this.elements = elements; }

    // Metodo helper per creare un template base se vuoto
    public static ReceiptTemplate createDefaultSaleTemplate() {
        ReceiptTemplate t = new ReceiptTemplate("Scontrino Standard");
        t.setDefault(true);
        t.getElements().add(new ReceiptElement(ReceiptElement.Type.IMAGE, "logo.jpg", "CENTER", false, false));
        t.getElements().add(new ReceiptElement(ReceiptElement.Type.TEXT, "NEGOZIO DEMO", "CENTER", true, true));
        t.getElements().add(new ReceiptElement(ReceiptElement.Type.TEXT, "Via Roma 1, Milano", "CENTER", false, false));
        t.getElements().add(new ReceiptElement(ReceiptElement.Type.SEPARATOR, "-", "CENTER", false, false));
        t.getElements().add(new ReceiptElement(ReceiptElement.Type.TEXT, "Data: {{date}}", "LEFT", false, false));
        t.getElements().add(new ReceiptElement(ReceiptElement.Type.TEXT, "Scontrino N. {{id}}", "LEFT", false, false));
        t.getElements().add(new ReceiptElement(ReceiptElement.Type.SEPARATOR, "-", "CENTER", false, false));
        // Questo elemento speciale attiverà il loop dei prodotti
        t.getElements().add(new ReceiptElement(ReceiptElement.Type.ITEM_LIST, "", "LEFT", false, false));
        t.getElements().add(new ReceiptElement(ReceiptElement.Type.SEPARATOR, "-", "CENTER", false, false));
        t.getElements().add(new ReceiptElement(ReceiptElement.Type.TEXT, "TOTALE: {{total}} EUR", "RIGHT", true, true));
        t.getElements().add(new ReceiptElement(ReceiptElement.Type.SEPARATOR, "-", "CENTER", false, false));
        t.getElements().add(new ReceiptElement(ReceiptElement.Type.BARCODE, "{{id}}", "CENTER", false, false));
        t.getElements().add(new ReceiptElement(ReceiptElement.Type.TEXT, "Grazie e Arrivederci!", "CENTER", false, false));
        t.getElements().add(new ReceiptElement(ReceiptElement.Type.CUT, "", "CENTER", false, false));
        return t;
    }
}