package com.pos.controller;

import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Document;
import com.pos.model.Sale;
import com.pos.service.DataService;
import com.pos.service.PrintService;
import com.pos.util.CurrencyFormatter;
import com.pos.util.DateUtils;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.FileOutputStream;
import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

public class SalesHistoryController {

    @FXML private DatePicker datePicker;
    @FXML private ComboBox<String> paymentFilter;
    @FXML private Label totalRevenueLabel;
    @FXML private PieChart categoryChart;
    @FXML private BarChart<String, Number> hourlyChart;
    @FXML private TableView<Sale> salesTable;
    @FXML private TableColumn<Sale, String> colDate;
    @FXML private TableColumn<Sale, String> colReceipt;
    @FXML private TableColumn<Sale, String> colItem;
    @FXML private TableColumn<Sale, String> colQty;
    @FXML private TableColumn<Sale, String> colTotal;
    @FXML private TableColumn<Sale, String> colPayment;

    private final DataService dataService = new DataService(); // In real app, inject
    private final ObservableList<Sale> allSales = FXCollections.observableArrayList();
    private FilteredList<Sale> filteredSales;

    @FXML
    public void initialize() {
        setupTable();
        loadData();
        setupFilters();
    }

    private void setupTable() {
        colDate.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getTimestamp()));
        colReceipt.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getReceiptId()));
        colItem.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getItemName()));
        colQty.setCellValueFactory(data -> new SimpleStringProperty(String.valueOf(data.getValue().getQuantity())));
        colTotal.setCellValueFactory(data -> new SimpleStringProperty(CurrencyFormatter.format(data.getValue().getSubtotal())));
        colPayment.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getPaymentMethod()));

        filteredSales = new FilteredList<>(allSales, p -> true);
        salesTable.setItems(filteredSales);
    }

    private void loadData() {
        allSales.clear();
        allSales.addAll(dataService.getAllSales());

        // Sort descending by date
        allSales.sort((s1, s2) -> s2.getTimestamp().compareTo(s1.getTimestamp()));

        updateCharts();
    }

    private void setupFilters() {
        paymentFilter.getItems().addAll("Tutti", "Contanti", "Carta/POS");
        paymentFilter.getSelectionModel().selectFirst();

        datePicker.valueProperty().addListener((obs, oldVal, newVal) -> updatePredicate());
        paymentFilter.valueProperty().addListener((obs, oldVal, newVal) -> updatePredicate());
    }

    private void updatePredicate() {
        LocalDate date = datePicker.getValue();
        String payment = paymentFilter.getValue();

        filteredSales.setPredicate(sale -> {
            boolean matchDate = (date == null) || sale.getTimestamp().startsWith(date.toString());
            boolean matchPayment = (payment == null || payment.equals("Tutti")) ||
                                   (payment.equals("Contanti") && "Contanti".equalsIgnoreCase(sale.getPaymentMethod())) ||
                                   (payment.equals("Carta/POS") && !"Contanti".equalsIgnoreCase(sale.getPaymentMethod()));
            return matchDate && matchPayment;
        });
        updateCharts();
    }

    private void updateCharts() {
        Map<String, Double> salesByItem = new HashMap<>();
        Map<String, Double> salesByHour = new HashMap<>();
        double totalRevenue = 0.0;

        for (Sale sale : filteredSales) {
            totalRevenue += sale.getSubtotal();
            if ("SCONTO".equals(sale.getItemName())) continue;

            salesByItem.put(sale.getItemName(), salesByItem.getOrDefault(sale.getItemName(), 0.0) + sale.getSubtotal());

            try {
                String hour = sale.getTimestamp().substring(11, 13);
                salesByHour.put(hour, salesByHour.getOrDefault(hour, 0.0) + sale.getSubtotal());
            } catch (Exception e) { /* ignore */ }
        }

        totalRevenueLabel.setText("Incasso Totale: " + CurrencyFormatter.format(totalRevenue));

        // Populate Pie Chart
        categoryChart.getData().clear();
        salesByItem.entrySet().stream()
                .sorted((e1, e2) -> e2.getValue().compareTo(e1.getValue()))
                .limit(10)
                .forEach(e -> categoryChart.getData().add(new PieChart.Data(e.getKey(), e.getValue())));

        // Populate Bar Chart
        hourlyChart.getData().clear();
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Incasso");

        salesByHour.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(e -> series.getData().add(new XYChart.Data<>(e.getKey() + ":00", e.getValue())));

        hourlyChart.getData().add(series);
    }

    @FXML
    private void resetFilters() {
        datePicker.setValue(null);
    }

    @FXML
    private void handleReprint() {
        Sale selected = salesTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("Errore", "Seleziona una riga.");
            return;
        }

        String rid = selected.getReceiptId();
        List<Sale> receiptItems = allSales.stream()
                .filter(s -> s.getReceiptId().equals(rid))
                .collect(Collectors.toList());

        if (receiptItems.isEmpty()) return;

        // Reconstruct CartItems
        List<com.pos.model.CartItem> items = new ArrayList<>();
        double total = 0.0;

        for (Sale s : receiptItems) {
            if ("SCONTO".equals(s.getItemName()) || s.getItemName().startsWith("PROMO")) {
                // Skip discount lines in item list, but handle total calculation if needed?
                // PrintService handles total separately.
                continue;
            }

            com.pos.model.Product p = new com.pos.model.Product();
            p.setName(s.getItemName());
            p.setPrice(s.getUnitPrice());
            p.setTicketText(s.getItemName());

            // Try to extract variant name if present "Name (Variant)"
            // Not strictly necessary for simple reprint but good for correctness

            com.pos.model.CartItem ci = new com.pos.model.CartItem(p, s.getQuantity());
            ci.setUnitPrice(s.getUnitPrice());
            items.add(ci);
            total += s.getSubtotal();
        }

        // Find discount
        double discount = receiptItems.stream()
                .filter(s -> "SCONTO".equals(s.getItemName()) || s.getItemName().startsWith("PROMO"))
                .mapToDouble(s -> Math.abs(s.getSubtotal()))
                .sum();

        // Adjust total (Sale subtotal is already net or gross? usually net of line, but discounts are separate lines)
        // If we sum all positive lines we get gross. Discount lines are negative.
        // Let's rely on summing positive lines for Gross Total passed to printReceipt.

        new PrintService(dataService.getSettings()).printReceipt(rid, items, total, discount, selected.getTableNumber());
        showAlert("Successo", "Ristampa inviata.");
    }

    @FXML
    private void handlePrintReport() {
        LocalDate date = datePicker.getValue();
        String dateStr = (date != null) ? date.toString() : DateUtils.todayFile();

        DataService.DailyStats stats = dataService.getStatsForDate(dateStr);
        new PrintService(dataService.getSettings()).printDailyReport(stats);

        showAlert("Stampa", "Comando di stampa inviato (Report Chiusura).");
    }

    @FXML
    private void handleExportPDF() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Salva Report PDF");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF Files", "*.pdf"));
        fc.setInitialFileName("report_vendite_" + (datePicker.getValue() != null ? datePicker.getValue() : "tutti") + ".pdf");
        File file = fc.showSaveDialog(salesTable.getScene().getWindow());

        if (file != null) {
            try {
                Document document = new Document();
                PdfWriter.getInstance(document, new FileOutputStream(file));
                document.open();

                document.add(new Paragraph("Report Vendite"));
                document.add(new Paragraph("Data Generazione: " + LocalDate.now()));
                if (datePicker.getValue() != null) {
                    document.add(new Paragraph("Filtro Data: " + datePicker.getValue()));
                }
                document.add(new Paragraph(" "));

                PdfPTable table = new PdfPTable(5);
                table.addCell("Data/Ora");
                table.addCell("Scontrino");
                table.addCell("Articolo");
                table.addCell("Qtà");
                table.addCell("Totale");

                for (Sale sale : filteredSales) {
                    table.addCell(sale.getTimestamp());
                    table.addCell(sale.getReceiptId());
                    table.addCell(sale.getItemName());
                    table.addCell(String.valueOf(sale.getQuantity()));
                    table.addCell(CurrencyFormatter.format(sale.getSubtotal()));
                }

                document.add(table);

                document.add(new Paragraph(" "));
                document.add(new Paragraph(totalRevenueLabel.getText()));

                document.close();

                showAlert("Successo", "PDF esportato correttamente.");
            } catch (Exception e) {
                e.printStackTrace();
                showAlert("Errore", "Errore durante l'esportazione PDF: " + e.getMessage());
            }
        }
    }

    @FXML
    private void closeWindow() {
        ((Stage) salesTable.getScene().getWindow()).close();
    }

    private void showAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
