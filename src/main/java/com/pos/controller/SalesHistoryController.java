package com.pos.controller;

import com.pos.model.Sale;
import com.pos.service.DataService;
import com.pos.service.PrintService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class SalesHistoryController {

    @FXML private TableView<Sale> salesTable;
    @FXML private TableColumn<Sale, String> colDate;
    @FXML private TableColumn<Sale, String> colItem;
    @FXML private TableColumn<Sale, Double> colTotal;
    @FXML private TableColumn<Sale, String> colMethod;
    @FXML private TableColumn<Sale, String> colReceipt;
    @FXML private TableColumn<Sale, Integer> colQty;

    @FXML private DatePicker startDatePicker;
    @FXML private DatePicker endDatePicker;
    @FXML private ComboBox<String> paymentMethodCombo;
    @FXML private TextField searchField;
    @FXML private Label totalRevenueLabel;

    @FXML private PieChart categoryChart;
    @FXML private BarChart<String, Number> hourlyChart;

    private final DataService dataService = new DataService();
    private ObservableList<Sale> masterData = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        masterData.addAll(dataService.getAllSales());
        masterData.sort((s1, s2) -> s2.getTimestamp().compareTo(s1.getTimestamp()));

        colDate.setCellValueFactory(new PropertyValueFactory<>("timestamp"));
        colItem.setCellValueFactory(new PropertyValueFactory<>("itemName"));
        colTotal.setCellValueFactory(new PropertyValueFactory<>("subtotal"));
        colMethod.setCellValueFactory(new PropertyValueFactory<>("paymentMethod"));
        if(colReceipt != null) colReceipt.setCellValueFactory(new PropertyValueFactory<>("receiptId"));
        if(colQty != null) colQty.setCellValueFactory(new PropertyValueFactory<>("quantity"));

        salesTable.setItems(masterData);

        paymentMethodCombo.setItems(FXCollections.observableArrayList("Tutti", "Contanti", "Carta/POS"));
        paymentMethodCombo.getSelectionModel().selectFirst();

        startDatePicker.setValue(LocalDate.now());
        endDatePicker.setValue(LocalDate.now());

        handleSearch();
    }

    @FXML
    private void handleSearch() {
        String txt = (searchField != null && searchField.getText() != null) ? searchField.getText().toLowerCase() : "";
        String method = paymentMethodCombo.getValue();
        LocalDate start = startDatePicker.getValue();
        LocalDate end = endDatePicker.getValue();

        List<Sale> filtered = masterData.stream()
            .filter(s -> {
                boolean matchText = txt.isEmpty() || s.getItemName().toLowerCase().contains(txt) || (s.getReceiptId() != null && s.getReceiptId().toLowerCase().contains(txt));
                boolean matchMethod = method == null || method.equals("Tutti") || s.getPaymentMethod().equalsIgnoreCase(method);

                boolean matchDate = true;
                if (start != null && end != null) {
                    try {
                        String datePart = s.getTimestamp().substring(0, 10);
                        LocalDate saleDate = LocalDate.parse(datePart);
                        matchDate = (saleDate.isEqual(start) || saleDate.isAfter(start)) &&
                                    (saleDate.isEqual(end) || saleDate.isBefore(end));
                    } catch (Exception e) { matchDate = false; }
                }

                return matchText && matchMethod && matchDate;
            })
            .collect(Collectors.toList());

        salesTable.setItems(FXCollections.observableArrayList(filtered));
        updateStats();
        updateCharts(filtered);
    }

    private void updateStats() {
        double total = salesTable.getItems().stream().mapToDouble(Sale::getSubtotal).sum();
        if(totalRevenueLabel != null) totalRevenueLabel.setText(String.format("Totale: € %.2f", total));
    }

    private void updateCharts(List<Sale> sales) {
        if (categoryChart == null || hourlyChart == null) return;

        Map<String, Double> byMethod = new HashMap<>();
        for (Sale s : sales) {
             byMethod.put(s.getPaymentMethod(), byMethod.getOrDefault(s.getPaymentMethod(), 0.0) + s.getSubtotal());
        }

        ObservableList<PieChart.Data> pieData = FXCollections.observableArrayList();
        byMethod.forEach((k, v) -> pieData.add(new PieChart.Data(k, v)));
        categoryChart.setData(pieData);
        categoryChart.setTitle("Metodi di Pagamento");

        Map<String, Double> byHour = new HashMap<>();
        for (Sale s : sales) {
            try {
                String t = s.getTimestamp();
                if(t.length() >= 13) {
                     String hour = t.substring(11, 13);
                     byHour.put(hour, byHour.getOrDefault(hour, 0.0) + s.getSubtotal());
                }
            } catch(Exception e) {}
        }

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Incasso Orario");
        byHour.entrySet().stream()
              .sorted(Map.Entry.comparingByKey())
              .forEach(e -> series.getData().add(new XYChart.Data<>(e.getKey(), e.getValue())));

        hourlyChart.getData().clear();
        hourlyChart.getData().add(series);
    }

    @FXML
    private void closeWindow() {
        ((Stage) salesTable.getScene().getWindow()).close();
    }

    @FXML
    private void handlePrintReport() {
        List<Sale> sales = salesTable.getItems();
        if (sales.isEmpty()) {
            showAlert("Report Vuoto", "Nessuna vendita da stampare.");
            return;
        }

        DataService.DailyStats stats = new DataService.DailyStats();
        Map<String, Integer> itemQuantities = new HashMap<>();
        double totalRevenue = 0.0;
        double cashRevenue = 0.0;
        double posRevenue = 0.0;
        java.util.Set<String> receipts = new java.util.HashSet<>();

        for (Sale sale : sales) {
            receipts.add(sale.getReceiptId());
            totalRevenue += sale.getSubtotal();

            String item = sale.getItem();
            if (item != null && !item.isEmpty()) {
                 itemQuantities.put(item, itemQuantities.getOrDefault(item, 0) + sale.getQuantity());
            }

            if ("Contanti".equalsIgnoreCase(sale.getPaymentMethod())) {
                cashRevenue += sale.getSubtotal();
            } else {
                posRevenue += sale.getSubtotal();
            }
        }

        stats.setTotalReceipts(receipts.size());
        stats.setTotalRevenue(totalRevenue);
        stats.setRevenueCash(cashRevenue);
        stats.setRevenuePos(posRevenue);
        stats.setItemQuantities(itemQuantities);

        PrintService printService = new PrintService(dataService.getSettings());
        printService.printDailyReport(stats);

        showAlert("Stampa Avviata", "Il report è stato inviato alla stampante.");
    }

    private void showAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
