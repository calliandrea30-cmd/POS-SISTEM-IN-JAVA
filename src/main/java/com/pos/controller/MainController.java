package com.pos.controller;

import com.pos.model.CartItem;
import com.pos.model.Product;
import com.pos.model.Sale;
import com.pos.model.Settings;
import com.pos.service.DataService;
import com.pos.service.PrintService;
import com.pos.util.CurrencyFormatter;
import com.pos.util.DateUtils;
import javafx.application.Platform;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

public class MainController {

    // Services
    private final DataService dataService;
    private final PrintService printService;
    private final Settings settings;
    private List<Product> allProducts;

    // UI Elements
    @FXML private TabPane categoryTabPane;
    @FXML private TextField searchField;
    @FXML private HBox favoritesBox;

    @FXML private TableView<CartItem> cartTable;
    @FXML private TableColumn<CartItem, String> colItem;
    @FXML private TableColumn<CartItem, Integer> colQty;
    @FXML private TableColumn<CartItem, String> colTotal;

    @FXML private TextField discountField;
    @FXML private TextField paymentField;
    @FXML private Label changeLabel;
    @FXML private Label totalLabel;

    // State
    private final ObservableList<CartItem> cartItems = FXCollections.observableArrayList();
    private double discountAmount = 0.0;
    private String promoApplied = null;

    // Category Colors Map (from Python)
    private static final Map<String, String> CATEGORY_HEX_DEFAULTS = new HashMap<>();
    static {
        CATEGORY_HEX_DEFAULTS.put("Cucina", "#FF6B6B"); // Red
        CATEGORY_HEX_DEFAULTS.put("Bar", "#4ECDC4");    // Turquoise
        CATEGORY_HEX_DEFAULTS.put("Bevande", "#45B7D1"); // Blue
        CATEGORY_HEX_DEFAULTS.put("Dolci", "#F7DC6F");   // Yellow
        CATEGORY_HEX_DEFAULTS.put("Antipasti", "#BB8FCE"); // Purple
        CATEGORY_HEX_DEFAULTS.put("Primi", "#F1948A");   // Pink
        CATEGORY_HEX_DEFAULTS.put("Secondi", "#82E0AA"); // Light Green
        CATEGORY_HEX_DEFAULTS.put("Contorni", "#F8C471"); // Orange
        CATEGORY_HEX_DEFAULTS.put("Vari", "#AED6F1");    // Light Blue
        CATEGORY_HEX_DEFAULTS.put("Default", "#E8E8E8"); // Gray
    }

    public MainController() {
        // Initialize services
        this.dataService = new DataService();
        this.settings = dataService.loadSettings();
        this.printService = new PrintService(settings);
        this.allProducts = dataService.loadProducts();
    }

    @FXML
    public void initialize() {
        setupCartTable();
        refreshProductGrid(allProducts);
        setupSearch();
        updateTotals();
        setupPaymentListener();
        refreshFavorites();
    }

    private void setupCartTable() {
        colItem.setCellValueFactory(data -> new SimpleObjectProperty<>(data.getValue().getProduct().getName()));
        colQty.setCellValueFactory(data -> new SimpleObjectProperty<>(data.getValue().getQuantity()));
        colTotal.setCellValueFactory(data -> new SimpleObjectProperty<>(CurrencyFormatter.format(data.getValue().getSubtotal())));

        cartTable.setItems(cartItems);
    }

    private void refreshProductGrid(List<Product> products) {
        categoryTabPane.getTabs().clear();

        // Group products by category
        Map<String, List<Product>> productsByCategory = products.stream()
                .collect(Collectors.groupingBy(p -> p.getCategory() != null && !p.getCategory().isEmpty() ? p.getCategory() : "Vari"));

        // Sort categories
        List<String> sortedCategories = new ArrayList<>(productsByCategory.keySet());
        Collections.sort(sortedCategories);

        // Ensure "Vari" or others are handled gracefully if missing? No, just iterate.
        if (sortedCategories.isEmpty() && !products.isEmpty()) {
            sortedCategories.add("Vari");
            productsByCategory.put("Vari", products);
        }

        for (String category : sortedCategories) {
            Tab tab = new Tab(category);
            FlowPane grid = new FlowPane();
            grid.setHgap(10);
            grid.setVgap(10);
            grid.setPadding(new javafx.geometry.Insets(10));
            // Make grid transparent so background shows through if needed
            grid.setStyle("-fx-background-color: transparent;");

            List<Product> catProducts = productsByCategory.get(category);
            if (catProducts != null) {
                for (Product product : catProducts) {
                    Button btn = createProductButton(product, category);
                    grid.getChildren().add(btn);
                }
            }

            ScrollPane scrollPane = new ScrollPane(grid);
            scrollPane.setFitToWidth(true);
            scrollPane.setPannable(true);
            tab.setContent(scrollPane);
            categoryTabPane.getTabs().add(tab);
        }
    }

    private Button createProductButton(Product product, String category) {
        Button btn = new Button(product.getName() + "\n" + CurrencyFormatter.format(product.getPrice()));
        btn.getStyleClass().add("product-button");

        // Determine Color
        String hexColor = product.getButtonColor();
        if (hexColor == null || hexColor.isEmpty()) {
            hexColor = CATEGORY_HEX_DEFAULTS.getOrDefault(category, CATEGORY_HEX_DEFAULTS.get("Default"));
        }

        // Apply inline style for specific color (overriding CSS class partially or fully)
        // Need to handle text color contrast (simple logic: dark text for light bg, white for dark)
        // For simplicity, using white text for darker colors (most categories) and black for lighter (Dolci/Default)
        // Or check brightness.

        String textColor = "white";
        if (hexColor.equalsIgnoreCase("#F7DC6F") || // Dolci
            hexColor.equalsIgnoreCase("#F8C471") || // Contorni
            hexColor.equalsIgnoreCase("#AED6F1") || // Vari
            hexColor.equalsIgnoreCase("#E8E8E8") || // Default
            hexColor.equalsIgnoreCase("#82E0AA")) { // Secondi
            textColor = "black";
        }

        btn.setStyle("-fx-background-color: " + hexColor + "; -fx-text-fill: " + textColor + ";");

        btn.setOnAction(e -> addToCart(product));
        return btn;
    }

    private void setupSearch() {
        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal == null || newVal.isEmpty()) {
                refreshProductGrid(allProducts);
            } else {
                String term = newVal.toLowerCase();
                List<Product> filtered = allProducts.stream()
                        .filter(p -> p.getName().toLowerCase().contains(term) ||
                                     (p.getCategory() != null && p.getCategory().toLowerCase().contains(term)))
                        .collect(Collectors.toList());
                refreshProductGrid(filtered);
            }
        });
    }

    private void setupPaymentListener() {
        paymentField.textProperty().addListener((obs, o, n) -> calculateChange());
    }

    private void addToCart(Product product) {
        Optional<CartItem> existing = cartItems.stream()
                .filter(item -> item.getProduct().getName().equals(product.getName()))
                .findFirst();

        if (existing.isPresent()) {
            CartItem item = existing.get();
            item.incrementQuantity(1);
            cartTable.refresh();
        } else {
            cartItems.add(new CartItem(product, 1));
        }
        updateTotals();
    }

    private void refreshFavorites() {
        favoritesBox.getChildren().clear();
        // Get top 5 items from Sales History
        List<String> topItemNames = dataService.getTopSellers(5); // Implement in DataService

        if (topItemNames.isEmpty()) {
            // Fallback to first few products
            topItemNames = allProducts.stream().limit(5).map(Product::getName).collect(Collectors.toList());
        }

        for (String name : topItemNames) {
            Optional<Product> pOpt = allProducts.stream().filter(p -> p.getName().equals(name)).findFirst();
            if (pOpt.isPresent()) {
                Product p = pOpt.get();
                Button favBtn = new Button(p.getName());
                favBtn.getStyleClass().addAll("action-button", "btn-info");
                favBtn.setStyle("-fx-background-color: #3498db; -fx-text-fill: white; -fx-padding: 5 10;");
                favBtn.setOnAction(e -> addToCart(p));
                favoritesBox.getChildren().add(favBtn);
            }
        }
    }

    @FXML
    private void onQtyInc() {
        CartItem selected = cartTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            selected.incrementQuantity(1);
            cartTable.refresh();
            updateTotals();
        }
    }

    @FXML
    private void onQtyDec() {
        CartItem selected = cartTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            selected.incrementQuantity(-1);
            if (selected.getQuantity() <= 0) {
                cartItems.remove(selected);
            }
            cartTable.refresh();
            updateTotals();
        }
    }

    @FXML
    private void onRemoveItem() {
        CartItem selected = cartTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            cartItems.remove(selected);
            updateTotals();
        }
    }

    @FXML
    private void onClearCart() {
        if (confirmAction("Azzera carrello", "Sei sicuro di voler svuotare il carrello?")) {
            clearCartState();
        }
    }

    private void clearCartState() {
        cartItems.clear();
        discountAmount = 0.0;
        promoApplied = null;
        discountField.clear();
        paymentField.clear();
        changeLabel.setText("Resto: € 0.00");
        updateTotals();
    }

    @FXML
    private void onApplyDiscount() {
        String input = discountField.getText();
        if (input == null || input.isEmpty()) {
            discountAmount = 0.0;
        } else {
            double subtotal = getSubtotal();
            try {
                if (input.endsWith("%")) {
                    double percent = Double.parseDouble(input.replace("%", "").trim());
                    discountAmount = subtotal * (percent / 100.0);
                } else {
                    discountAmount = Double.parseDouble(input.replace(",", ".").replace("€", "").trim());
                }
            } catch (NumberFormatException e) {
                showAlert("Errore", "Formato sconto non valido.");
                return;
            }
        }
        updateTotals();
    }

    @FXML
    private void onQuickAdd() {
        // Simple input dialog for Name and Price
        Dialog<Product> dialog = new Dialog<>();
        dialog.setTitle("Aggiungi Prodotto Veloce");
        dialog.setHeaderText("Inserisci dettaglio prodotto");

        ButtonType loginButtonType = new ButtonType("Aggiungi", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(loginButtonType, ButtonType.CANCEL);

        javafx.scene.layout.GridPane grid = new javafx.scene.layout.GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new javafx.geometry.Insets(20, 150, 10, 10));

        TextField nameField = new TextField();
        nameField.setPromptText("Nome");
        TextField priceField = new TextField();
        priceField.setPromptText("Prezzo");

        grid.add(new Label("Nome:"), 0, 0);
        grid.add(nameField, 1, 0);
        grid.add(new Label("Prezzo:"), 0, 1);
        grid.add(priceField, 1, 1);

        dialog.getDialogPane().setContent(grid);

        Platform.runLater(nameField::requestFocus);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == loginButtonType) {
                try {
                    String name = nameField.getText();
                    double price = Double.parseDouble(priceField.getText().replace(",", "."));
                    // Create temporary product
                    return new Product(name, price, "Vari", name.toUpperCase(), "", "[]");
                } catch (Exception e) {
                    return null;
                }
            }
            return null;
        });

        Optional<Product> result = dialog.showAndWait();
        result.ifPresent(this::addToCart);
    }

    @FXML
    private void onPrintManualTag() {
        // Implement logic to print a manual tag
        TextInputDialog dialog = new TextInputDialog("");
        dialog.setTitle("Stampa Talloncino");
        dialog.setHeaderText("Inserisci testo per il talloncino");
        dialog.setContentText("Testo:");

        Optional<String> result = dialog.showAndWait();
        result.ifPresent(text -> {
            // Create a dummy cart item just for printing a tag?
            // Or use PrintService directly if exposed.
            // For now, let's just make a dummy product and print it as a single ticket?
            // PrintService needs generic method or we abuse printReceipt.
            // Let's mimic python logic: create a temp product and print it.
            // Actually printService.printReceipt expects a list.
            // Implementation of pure manual tag printing via PrintService would be cleaner if added there.
            // For now, we can skip or implement a basic workaround.
            showAlert("Info", "Funzionalità talloncino manuale non ancora collegata al servizio di stampa.");
        });
    }

    @FXML
    public void showDailyReport() {
        DataService.DailyStats stats = dataService.getDailyStats();

        StringBuilder sb = new StringBuilder();
        sb.append("Report Giornaliero: ").append(DateUtils.todayFile()).append("\n\n");
        sb.append("Totale Scontrini: ").append(stats.getTotalReceipts()).append("\n");
        sb.append("Totale Incasso: ").append(CurrencyFormatter.format(stats.getTotalRevenue())).append("\n");
        sb.append("--------------------------------\n");
        sb.append("Vendite per Articolo:\n");

        stats.getItemQuantities().entrySet().stream()
                .sorted((e1, e2) -> e2.getValue().compareTo(e1.getValue()))
                .forEach(e -> sb.append(String.format("%-20s : %d\n", e.getKey(), e.getValue())));

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Report Giornaliero");
        alert.setHeaderText(null);
        TextArea area = new TextArea(sb.toString());
        area.setEditable(false);
        area.setWrapText(true);
        area.setMaxWidth(Double.MAX_VALUE);
        area.setMaxHeight(Double.MAX_VALUE);

        alert.getDialogPane().setContent(area);
        alert.showAndWait();
    }

    @FXML
    private void onPayAndPrint() {
        handlePay("Contanti");
    }

    private void handlePay(String method) {
        if (cartItems.isEmpty()) {
            showAlert("Attenzione", "Il carrello è vuoto.");
            return;
        }

        double total = getTotal();

        // 1. Record Sale
        String receiptId = generateReceiptId();
        String timestamp = DateUtils.nowIso();

        for (CartItem item : cartItems) {
            Sale sale = new Sale(
                    timestamp,
                    receiptId,
                    "", // Table number placeholder
                    item.getProduct().getName(),
                    item.getUnitPrice(),
                    item.getQuantity(),
                    item.getSubtotal(),
                    method
            );
            dataService.recordSale(sale);
        }

        // Record discount
        if (discountAmount > 0) {
             Sale discountSale = new Sale(
                    timestamp,
                    receiptId,
                    "",
                    "SCONTO",
                    -discountAmount,
                    1,
                    -discountAmount,
                    method
            );
            dataService.recordSale(discountSale);
        }

        // 2. Print
        printService.printReceipt(receiptId, new ArrayList<>(cartItems), total, discountAmount, "");

        // 3. Clear & Refresh
        clearCartState();
        refreshFavorites();

        showAlert("Successo", "Vendita registrata e stampa inviata.");
    }

    private void updateTotals() {
        double subtotal = getSubtotal();
        double total = subtotal - discountAmount;
        if (total < 0) total = 0;

        String text = "TOTALE: " + CurrencyFormatter.format(total);
        if (discountAmount > 0) {
            text += " (Sconto: " + CurrencyFormatter.format(discountAmount) + ")";
        }
        totalLabel.setText(text);
        calculateChange();
    }

    private void calculateChange() {
        try {
            String val = paymentField.getText();
            if (val == null || val.isEmpty()) {
                changeLabel.setText("Resto: € 0.00");
                return;
            }
            double received = Double.parseDouble(val.replace(",", ".").trim());
            double total = getTotal();
            double change = received - total;
            changeLabel.setText("Resto: " + CurrencyFormatter.format(change));
        } catch (Exception e) {
            changeLabel.setText("Resto: € 0.00");
        }
    }

    private double getSubtotal() {
        return cartItems.stream().mapToDouble(CartItem::getSubtotal).sum();
    }

    private double getTotal() {
        double t = getSubtotal() - discountAmount;
        return t < 0 ? 0 : t;
    }

    private String generateReceiptId() {
        return DateUtils.todayFile().replace("-", "") + "-" + (System.currentTimeMillis() % 10000);
    }

    private boolean confirmAction(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        return alert.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK;
    }

    private void showAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
