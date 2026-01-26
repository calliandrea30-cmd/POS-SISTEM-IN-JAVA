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
        datePicker.valueProperty().addListener((obs, oldVal, newVal) -> {
            filteredSales.setPredicate(sale -> {
                if (newVal == null) return true;
                // Sale timestamp is ISO (yyyy-MM-dd'T'HH:mm:ss)
                return sale.getTimestamp().startsWith(newVal.toString());
            });
            updateCharts();
        });
    }

    private void updateCharts() {
        // Pie Chart: Categories (Need to map item -> category, but Sale only has item name.
        // We can approximate or load products. For speed, let's group by item name top 5 or something.)
        // Or if DataService has product map.
        // Let's just group by Item Name for now as category isn't in Sale.

        Map<String, Double> salesByItem = new HashMap<>();
        Map<String, Double> salesByHour = new HashMap<>();

        for (Sale sale : filteredSales) {
            if ("SCONTO".equals(sale.getItemName())) continue;

            // Item Revenue
            salesByItem.put(sale.getItemName(), salesByItem.getOrDefault(sale.getItemName(), 0.0) + sale.getSubtotal());

            // Hourly
            try {
                String hour = sale.getTimestamp().substring(11, 13);
                salesByHour.put(hour, salesByHour.getOrDefault(hour, 0.0) + sale.getSubtotal());
            } catch (Exception e) { /* ignore */ }
        }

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
        // Reprinting a single line item isn't really "Reprint Receipt".
        // To reprint full receipt, we need to find all items with same receipt_id.
        String rid = selected.getReceiptId();
        List<Sale> receiptItems = allSales.stream()
                .filter(s -> s.getReceiptId().equals(rid))
                .collect(Collectors.toList());

        if (receiptItems.isEmpty()) return;

        // Convert Sale -> CartItem logic for PrintService?
        // PrintService expects List<CartItem>.
        // We need to reconstruct CartItems from Sales.
        // Problem: Product object is needed for CartItem (color, category, etc).
        // We can create dummy products.

        // ... (Conversion logic would go here, omitting for brevity or using a simplified reprint)
        showAlert("Info", "Ristampa non completamente implementata (richiede conversione Sale -> Product).");
    }

    @FXML
    private void handleExportPDF() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Salva Report PDF");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF Files", "*.pdf"));
        fc.setInitialFileName("report_vendite.pdf");
        File file = fc.showSaveDialog(salesTable.getScene().getWindow());

        if (file != null) {
            try {
                Document document = new Document();
                PdfWriter.getInstance(document, new FileOutputStream(file));
                document.open();

                document.add(new Paragraph("Report Vendite"));
                document.add(new Paragraph("Data: " + LocalDate.now()));
                document.add(new Paragraph(" ")); // Spacer

                PdfPTable table = new PdfPTable(5); // Date, Receipt, Item, Qty, Total
                table.addCell("Data");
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
