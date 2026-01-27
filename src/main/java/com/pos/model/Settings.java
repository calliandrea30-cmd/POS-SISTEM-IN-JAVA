package com.pos.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.ArrayList; // Importante
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public class Settings {

    // --- AGGIUNTA FONDAMENTALE: I Template dello scontrino ---
    @JsonProperty("receipt_templates")
    private List<ReceiptTemplate> receiptTemplates;
    // ---------------------------------------------------------

    @JsonProperty("receipt_title")
    private String receiptTitle;

    @JsonProperty("receipt_notes")
    private List<String> receiptNotes;

    // Vecchi campi (mantenuti per compatibilità)
    @JsonProperty("receipt_logo_path")
    private String receiptLogoPath;
    @JsonProperty("receipt_footer_image_path")
    private String receiptFooterImagePath;
    @JsonProperty("receipt_logo_base64")
    private String receiptLogoBase64;
    @JsonProperty("receipt_use_logo")
    private boolean receiptUseLogo = false;

    // NUOVI CAMPI EDITOR AVANZATO
    @JsonProperty("logo_base64")
    private String logoBase64;
    @JsonProperty("print_logo_enabled")
    private boolean printLogoEnabled = true;
    @JsonProperty("receipt_logo_size")
    private int receiptLogoSize = 100;
    @JsonProperty("receipt_font_size")
    private int receiptFontSize = 12;
    @JsonProperty("receipt_text_align")
    private String receiptTextAlign = "center";
    @JsonProperty("receipt_use_bold_title")
    private boolean receiptUseBoldTitle = true;
    @JsonProperty("receipt_use_italic_title")
    private boolean receiptUseItalicTitle = false;
    @JsonProperty("receipt_use_underline_title")
    private boolean receiptUseUnderlineTitle = false;

    @JsonProperty("management_password")
    private String managementPassword;
    @JsonProperty("theme")
    private String theme;
    @JsonProperty("printer_config")
    private PrinterConfig printerConfig;
    @JsonProperty("print_individual_tickets")
    private boolean printIndividualTickets;
    @JsonProperty("print_summary_ticket")
    private boolean printSummaryTicket;
    @JsonProperty("table_management_enabled")
    private boolean tableManagementEnabled;
    @JsonProperty("current_business_date")
    private String currentBusinessDate;
    @JsonProperty("promo_codes")
    private Map<String, PromoCode> promoCodes;
    @JsonProperty("tag_templates")
    private List<TagTemplate> tagTemplates;
    @JsonProperty("fortune_enabled")
    private boolean fortuneEnabled;
    @JsonProperty("fortune_interval")
    private int fortuneInterval = 50;
    @JsonProperty("fortune_promo_code")
    private String fortunePromoCode;

    public Settings() {
        this.receiptTitle = "POS System";
        this.printerConfig = new PrinterConfig();
        this.printIndividualTickets = true;
        this.printSummaryTicket = true;
        this.promoCodes = new HashMap<>();
        this.receiptTemplates = new ArrayList<>(); // Inizializza la lista
    }

    // --- METODI MANCANTI CHE CAUSAVANO L'ERRORE ---

    public List<ReceiptTemplate> getReceiptTemplates() {
        if (receiptTemplates == null) {
            receiptTemplates = new ArrayList<>();
        }
        return receiptTemplates;
    }

    public void setReceiptTemplates(List<ReceiptTemplate> receiptTemplates) {
        this.receiptTemplates = receiptTemplates;
    }

    // Questo è il metodo che il Controller stava cercando e non trovava!
    public ReceiptTemplate getActiveTemplate() {
        // Se la lista è vuota o null, crea un template di default
        if (getReceiptTemplates().isEmpty()) {
            receiptTemplates.add(ReceiptTemplate.createDefaultSaleTemplate());
        }

        // Cerca quello marcato come default
        for (ReceiptTemplate t : receiptTemplates) {
            if (t.isDefault()) return t;
        }

        // Altrimenti restituisci il primo
        return receiptTemplates.get(0);
    }
    // ----------------------------------------------------

    // ... (Tutti gli altri Getter e Setter rimangono uguali a quelli che hai già) ...
    public String getLogoBase64() { return logoBase64; }
    public void setLogoBase64(String logoBase64) { this.logoBase64 = logoBase64; }
    public boolean isPrintLogoEnabled() { return printLogoEnabled; }
    public void setPrintLogoEnabled(boolean printLogoEnabled) { this.printLogoEnabled = printLogoEnabled; }
    public String getReceiptTitle() { return receiptTitle; }
    public void setReceiptTitle(String receiptTitle) { this.receiptTitle = receiptTitle; }
    public List<String> getReceiptNotes() { return receiptNotes; }
    public void setReceiptNotes(List<String> receiptNotes) { this.receiptNotes = receiptNotes; }
    public String getReceiptLogoPath() { return receiptLogoPath; }
    public void setReceiptLogoPath(String receiptLogoPath) { this.receiptLogoPath = receiptLogoPath; }
    public String getReceiptFooterImagePath() { return receiptFooterImagePath; }
    public void setReceiptFooterImagePath(String receiptFooterImagePath) { this.receiptFooterImagePath = receiptFooterImagePath; }
    public String getReceiptLogoBase64() { return receiptLogoBase64; }
    public void setReceiptLogoBase64(String receiptLogoBase64) { this.receiptLogoBase64 = receiptLogoBase64; }
    public int getReceiptLogoSize() { return receiptLogoSize; }
    public void setReceiptLogoSize(int receiptLogoSize) { this.receiptLogoSize = receiptLogoSize; }
    public int getReceiptFontSize() { return receiptFontSize; }
    public void setReceiptFontSize(int receiptFontSize) { this.receiptFontSize = receiptFontSize; }
    public String getReceiptTextAlign() { return receiptTextAlign; }
    public void setReceiptTextAlign(String receiptTextAlign) { this.receiptTextAlign = receiptTextAlign; }
    public boolean isReceiptUseBoldTitle() { return receiptUseBoldTitle; }
    public void setReceiptUseBoldTitle(boolean receiptUseBoldTitle) { this.receiptUseBoldTitle = receiptUseBoldTitle; }
    public boolean isReceiptUseItalicTitle() { return receiptUseItalicTitle; }
    public void setReceiptUseItalicTitle(boolean receiptUseItalicTitle) { this.receiptUseItalicTitle = receiptUseItalicTitle; }
    public boolean isReceiptUseUnderlineTitle() { return receiptUseUnderlineTitle; }
    public void setReceiptUseUnderlineTitle(boolean receiptUseUnderlineTitle) { this.receiptUseUnderlineTitle = receiptUseUnderlineTitle; }
    public boolean isReceiptUseLogo() { return receiptUseLogo; }
    public void setReceiptUseLogo(boolean receiptUseLogo) { this.receiptUseLogo = receiptUseLogo; }
    public String getManagementPassword() { return managementPassword; }
    public void setManagementPassword(String managementPassword) { this.managementPassword = managementPassword; }
    public String getTheme() { return theme; }
    public void setTheme(String theme) { this.theme = theme; }
    public PrinterConfig getPrinterConfig() { return printerConfig; }
    public void setPrinterConfig(PrinterConfig printerConfig) { this.printerConfig = printerConfig; }
    public boolean isPrintIndividualTickets() { return printIndividualTickets; }
    public void setPrintIndividualTickets(boolean printIndividualTickets) { this.printIndividualTickets = printIndividualTickets; }
    public boolean isPrintSummaryTicket() { return printSummaryTicket; }
    public void setPrintSummaryTicket(boolean printSummaryTicket) { this.printSummaryTicket = printSummaryTicket; }
    public boolean isTableManagementEnabled() { return tableManagementEnabled; }
    public void setTableManagementEnabled(boolean tableManagementEnabled) { this.tableManagementEnabled = tableManagementEnabled; }
    public String getCurrentBusinessDate() { return currentBusinessDate; }
    public void setCurrentBusinessDate(String currentBusinessDate) { this.currentBusinessDate = currentBusinessDate; }
    public Map<String, PromoCode> getPromoCodes() { return promoCodes; }
    public void setPromoCodes(Map<String, PromoCode> promoCodes) { this.promoCodes = promoCodes; }
    public List<TagTemplate> getTagTemplates() { return tagTemplates; }
    public void setTagTemplates(List<TagTemplate> tagTemplates) { this.tagTemplates = tagTemplates; }
    public boolean isFortuneEnabled() { return fortuneEnabled; }
    public void setFortuneEnabled(boolean fortuneEnabled) { this.fortuneEnabled = fortuneEnabled; }
    public int getFortuneInterval() { return fortuneInterval; }
    public void setFortuneInterval(int fortuneInterval) { this.fortuneInterval = fortuneInterval; }
    public String getFortunePromoCode() { return fortunePromoCode; }
    public void setFortunePromoCode(String fortunePromoCode) { this.fortunePromoCode = fortunePromoCode; }

    // Inner Classes
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class TagTemplate {
        @JsonProperty("title") public String title;
        @JsonProperty("text") public String text;
        public TagTemplate() {}
        public TagTemplate(String title, String text) { this.title = title; this.text = text; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getText() { return text; }
        public void setText(String text) { this.text = text; }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class PrinterConfig {
        @JsonProperty("type") private String type;
        @JsonProperty("printer_service_name") private String printerServiceName;
        @JsonProperty("usb_vendor_id") private String usbVendorId;
        @JsonProperty("usb_product_id") private String usbProductId;
        @JsonProperty("network_ip") private String networkIp;
        public PrinterConfig() { this.type = "standard"; }
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public String getPrinterServiceName() { return printerServiceName; }
        public void setPrinterServiceName(String printerServiceName) { this.printerServiceName = printerServiceName; }
        public String getUsbVendorId() { return usbVendorId; }
        public void setUsbVendorId(String usbVendorId) { this.usbVendorId = usbVendorId; }
        public String getUsbProductId() { return usbProductId; }
        public void setUsbProductId(String usbProductId) { this.usbProductId = usbProductId; }
        public String getNetworkIp() { return networkIp; }
        public void setNetworkIp(String networkIp) { this.networkIp = networkIp; }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class PromoCode {
        @JsonProperty("type") public String type;
        @JsonProperty("value") public double value;
        @JsonProperty("desc") public String description;
        public PromoCode() {}
        public PromoCode(String type, double value, String description) { this.type = type; this.value = value; this.description = description; }
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public double getValue() { return value; }
        public void setValue(double value) { this.value = value; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
    }
}