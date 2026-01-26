package com.pos.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.pos.util.DateUtils;

import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import java.util.HashMap;

public class Settings {

    @JsonProperty("receipt_title")
    private String receiptTitle = "Pro Loco — Scontrino non fiscale";

    @JsonProperty("receipt_notes")
    private List<String> receiptNotes = new ArrayList<>();

    @JsonProperty("receipt_logo_path")
    private String receiptLogoPath;

    @JsonProperty("receipt_logo_base64")
    private String receiptLogoBase64;

    @JsonProperty("management_password")
    private String managementPassword;

    @JsonProperty("theme")
    private String theme = "Chiaro";

    @JsonProperty("tag_templates")
    private List<TagTemplate> tagTemplates = new ArrayList<>();

    @JsonProperty("printer_config")
    private PrinterConfig printerConfig = new PrinterConfig();

    @JsonProperty("print_individual_tickets")
    private boolean printIndividualTickets = true;

    @JsonProperty("print_summary_ticket")
    private boolean printSummaryTicket = true;

    @JsonProperty("table_management_enabled")
    private boolean tableManagementEnabled = false;

    @JsonProperty("preview_before_printing")
    private boolean previewBeforePrinting = false;

    @JsonProperty("receipt_font_size")
    private int receiptFontSize = 12;

    @JsonProperty("receipt_font_family")
    private String receiptFontFamily = "Arial";

    @JsonProperty("receipt_text_align")
    private String receiptTextAlign = "left";

    @JsonProperty("receipt_use_bold_title")
    private boolean receiptUseBoldTitle = true;

    @JsonProperty("receipt_use_logo")
    private boolean receiptUseLogo = false;

    @JsonProperty("receipt_logo_size")
    private int receiptLogoSize = 100;

    @JsonProperty("receipt_use_italic_title")
    private boolean receiptUseItalicTitle = false;

    @JsonProperty("receipt_use_underline_title")
    private boolean receiptUseUnderlineTitle = false;

    @JsonProperty("promo_codes")
    private Map<String, PromoCode> promoCodes = new HashMap<>();

    // --- New Features ---
    @JsonProperty("fortune_enabled")
    private boolean fortuneEnabled = false;

    @JsonProperty("fortune_interval")
    private int fortuneInterval = 50;

    @JsonProperty("fortune_counter")
    private int fortuneCounter = 0;

    @JsonProperty("fortune_promo_code")
    private String fortunePromoCode = "WINNER";

    @JsonProperty("current_business_date")
    private String currentBusinessDate;

    public Settings() {
        receiptNotes.add("Grazie e buona serata!");
        tagTemplates.add(new TagTemplate("Talloncino Cucina", "RITIRO CUCINA"));
        tagTemplates.add(new TagTemplate("Talloncino Bar", "RITIRO BAR"));
        // Initialize business date to today if creating new settings
        this.currentBusinessDate = DateUtils.todayFile();
    }

    // Ensure business date is initialized if loaded from old JSON
    public String getCurrentBusinessDate() {
        if (currentBusinessDate == null || currentBusinessDate.isEmpty()) {
            currentBusinessDate = DateUtils.todayFile();
        }
        return currentBusinessDate;
    }

    public void setCurrentBusinessDate(String currentBusinessDate) {
        this.currentBusinessDate = currentBusinessDate;
    }

    // Getters and Setters

    public String getReceiptTitle() { return receiptTitle; }
    public void setReceiptTitle(String receiptTitle) { this.receiptTitle = receiptTitle; }

    public List<String> getReceiptNotes() { return receiptNotes; }
    public void setReceiptNotes(List<String> receiptNotes) { this.receiptNotes = receiptNotes; }

    public String getReceiptLogoPath() { return receiptLogoPath; }
    public void setReceiptLogoPath(String receiptLogoPath) { this.receiptLogoPath = receiptLogoPath; }

    public String getReceiptLogoBase64() { return receiptLogoBase64; }
    public void setReceiptLogoBase64(String receiptLogoBase64) { this.receiptLogoBase64 = receiptLogoBase64; }

    public String getManagementPassword() { return managementPassword; }
    public void setManagementPassword(String managementPassword) { this.managementPassword = managementPassword; }

    public String getTheme() { return theme; }
    public void setTheme(String theme) { this.theme = theme; }

    public List<TagTemplate> getTagTemplates() { return tagTemplates; }
    public void setTagTemplates(List<TagTemplate> tagTemplates) { this.tagTemplates = tagTemplates; }

    public PrinterConfig getPrinterConfig() { return printerConfig; }
    public void setPrinterConfig(PrinterConfig printerConfig) { this.printerConfig = printerConfig; }

    public boolean isPrintIndividualTickets() { return printIndividualTickets; }
    public void setPrintIndividualTickets(boolean printIndividualTickets) { this.printIndividualTickets = printIndividualTickets; }

    public boolean isPrintSummaryTicket() { return printSummaryTicket; }
    public void setPrintSummaryTicket(boolean printSummaryTicket) { this.printSummaryTicket = printSummaryTicket; }

    public boolean isTableManagementEnabled() { return tableManagementEnabled; }
    public void setTableManagementEnabled(boolean tableManagementEnabled) { this.tableManagementEnabled = tableManagementEnabled; }

    public boolean isPreviewBeforePrinting() { return previewBeforePrinting; }
    public void setPreviewBeforePrinting(boolean previewBeforePrinting) { this.previewBeforePrinting = previewBeforePrinting; }

    public int getReceiptFontSize() { return receiptFontSize; }
    public void setReceiptFontSize(int receiptFontSize) { this.receiptFontSize = receiptFontSize; }

    public String getReceiptFontFamily() { return receiptFontFamily; }
    public void setReceiptFontFamily(String receiptFontFamily) { this.receiptFontFamily = receiptFontFamily; }

    public String getReceiptTextAlign() { return receiptTextAlign; }
    public void setReceiptTextAlign(String receiptTextAlign) { this.receiptTextAlign = receiptTextAlign; }

    public boolean isReceiptUseBoldTitle() { return receiptUseBoldTitle; }
    public void setReceiptUseBoldTitle(boolean receiptUseBoldTitle) { this.receiptUseBoldTitle = receiptUseBoldTitle; }

    public boolean isReceiptUseLogo() { return receiptUseLogo; }
    public void setReceiptUseLogo(boolean receiptUseLogo) { this.receiptUseLogo = receiptUseLogo; }

    public int getReceiptLogoSize() { return receiptLogoSize; }
    public void setReceiptLogoSize(int receiptLogoSize) { this.receiptLogoSize = receiptLogoSize; }

    public boolean isReceiptUseItalicTitle() { return receiptUseItalicTitle; }
    public void setReceiptUseItalicTitle(boolean receiptUseItalicTitle) { this.receiptUseItalicTitle = receiptUseItalicTitle; }

    public boolean isReceiptUseUnderlineTitle() { return receiptUseUnderlineTitle; }
    public void setReceiptUseUnderlineTitle(boolean receiptUseUnderlineTitle) { this.receiptUseUnderlineTitle = receiptUseUnderlineTitle; }

    public Map<String, PromoCode> getPromoCodes() { return promoCodes; }
    public void setPromoCodes(Map<String, PromoCode> promoCodes) { this.promoCodes = promoCodes; }

    public boolean isFortuneEnabled() { return fortuneEnabled; }
    public void setFortuneEnabled(boolean fortuneEnabled) { this.fortuneEnabled = fortuneEnabled; }

    public int getFortuneInterval() { return fortuneInterval; }
    public void setFortuneInterval(int fortuneInterval) { this.fortuneInterval = fortuneInterval; }

    public int getFortuneCounter() { return fortuneCounter; }
    public void setFortuneCounter(int fortuneCounter) { this.fortuneCounter = fortuneCounter; }

    public String getFortunePromoCode() { return fortunePromoCode; }
    public void setFortunePromoCode(String fortunePromoCode) { this.fortunePromoCode = fortunePromoCode; }

    // Inner Classes

    public static class TagTemplate {
        @JsonProperty("title")
        private String title;
        @JsonProperty("text")
        private String text;

        public TagTemplate() {}
        public TagTemplate(String title, String text) {
            this.title = title;
            this.text = text;
        }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getText() { return text; }
        public void setText(String text) { this.text = text; }
    }

    public static class PrinterConfig {
        @JsonProperty("type")
        private String type = "standard";
        @JsonProperty("usb_vendor_id")
        private String usbVendorId = "0x04b8";
        @JsonProperty("usb_product_id")
        private String usbProductId = "0x0e28";
        @JsonProperty("network_ip")
        private String networkIp = "192.168.1.100";
        @JsonProperty("printer_service_name")
        private String printerServiceName;

        public PrinterConfig() {}

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public String getUsbVendorId() { return usbVendorId; }
        public void setUsbVendorId(String usbVendorId) { this.usbVendorId = usbVendorId; }
        public String getUsbProductId() { return usbProductId; }
        public void setUsbProductId(String usbProductId) { this.usbProductId = usbProductId; }
        public String getNetworkIp() { return networkIp; }
        public void setNetworkIp(String networkIp) { this.networkIp = networkIp; }
        public String getPrinterServiceName() { return printerServiceName; }
        public void setPrinterServiceName(String printerServiceName) { this.printerServiceName = printerServiceName; }
    }

    public static class PromoCode {
        @JsonProperty("type")
        private String type; // percent or fixed
        @JsonProperty("value")
        private double value;
        @JsonProperty("desc")
        private String desc;

        public PromoCode() {}

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public double getValue() { return value; }
        public void setValue(double value) { this.value = value; }
        public String getDesc() { return desc; }
        public void setDesc(String desc) { this.desc = desc; }
    }
}
