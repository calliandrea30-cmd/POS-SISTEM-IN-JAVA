package com.pos.controller;

import com.pos.model.CartItem;
import com.pos.model.Product;
import com.pos.model.Sale;
import com.pos.model.Settings;
import com.pos.service.DataService;
import com.pos.service.PrintService;
import com.pos.util.CurrencyFormatter;
import com.pos.util.DateUtils;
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
    private final List<Product> allProducts;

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
    private static final Map<String, String> CATEGORY_COLORS = new HashMap<>();
    static {
        CATEGORY_COLORS.put("Cucina", "btn-cucina");
        CATEGORY_COLORS.put("Bar", "btn-bar");
        CATEGORY_COLORS.put("Bevande", "btn-bevande");
        CATEGORY_COLORS.put("Dolci", "btn-dolci");
        CATEGORY_COLORS.put("Antipasti", "btn-antipasti");
        CATEGORY_COLORS.put("Primi", "btn-primi");
        CATEGORY_COLORS.put("Secondi", "btn-secondi");
        CATEGORY_COLORS.put("Contorni", "btn-contorni");
        CATEGORY_COLORS.put("Vari", "btn-vari");
        CATEGORY_COLORS.put("Default", "btn-default");
    }

    public MainController() {
        // Initialize services (In a real app, use Dependency Injection)
        this.dataService = new DataService();
        this.settings = dataService.loadSettings();
        this.printService = new PrintService(settings);
        this.allProducts = dataService.loadProducts();
    }

    @FXML
    public void initialize() {
        setupCartTable();
        setupProductGrid();
        setupSearch();
        updateTotals();
        setupPaymentListener();
    }

    private void setupCartTable() {
        colItem.setCellValueFactory(data -> new SimpleObjectProperty<>(data.getValue().getProduct().getName()));
        colQty.setCellValueFactory(data -> new SimpleObjectProperty<>(data.getValue().getQuantity()));
        colTotal.setCellValueFactory(data -> new SimpleObjectProperty<>(CurrencyFormatter.format(data.getValue().getSubtotal())));

        cartTable.setItems(cartItems);
    }

    private void setupProductGrid() {
        // Group products by category
        Map<String, List<Product>> productsByCategory = allProducts.stream()
                .collect(Collectors.groupingBy(p -> p.getCategory() != null && !p.getCategory().isEmpty() ? p.getCategory() : "Vari"));

        // Sort categories
        List<String> sortedCategories = new ArrayList<>(productsByCategory.keySet());
        Collections.sort(sortedCategories);

        for (String category : sortedCategories) {
            Tab tab = new Tab(category);
            FlowPane grid = new FlowPane();
            grid.setHgap(10);
            grid.setVgap(10);
            grid.setPadding(new javafx.geometry.Insets(10));
            grid.setStyle("-fx-background-color: transparent;");

            List<Product> products = productsByCategory.get(category);
            for (Product product : products) {
                Button btn = createProductButton(product, category);
                grid.getChildren().add(btn);
            }

            ScrollPane scrollPane = new ScrollPane(grid);
            scrollPane.setFitToWidth(true);
            scrollPane.setPannable(true);
            tab.setContent(scrollPane);
            categoryTabPane.getTabs().add(tab);
        }

        // Favorites (Top 5 simple logic for now, usually needs sales history)
        // Just adding first 5 products as dummy favorites for visual completeness
        for (int i=0; i<Math.min(5, allProducts.size()); i++) {
            Product p = allProducts.get(i);
            Button favBtn = new Button(p.getName());
            favBtn.getStyleClass().addAll("action-button", "btn-info"); // Simplified style
            favBtn.setOnAction(e -> addToCart(p));
            favoritesBox.getChildren().add(favBtn);
        }
    }

    private Button createProductButton(Product product, String category) {
        Button btn = new Button(product.getName() + "\n" + CurrencyFormatter.format(product.getPrice()));
        btn.getStyleClass().add("product-button");

        // Add specific color class
        String colorClass = CATEGORY_COLORS.getOrDefault(category, "btn-default");
        // Also check if product has override color (not implemented in CSS yet, but model has it)
        // For now rely on category CSS classes
        btn.getStyleClass().add(colorClass);

        btn.setOnAction(e -> addToCart(product));
        return btn;
    }

    private void setupSearch() {
        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal == null || newVal.isEmpty()) {
                // Restore all tabs?
                // Filtering inside tabs is complex with this layout.
                // For simplicity, we might switch to a "Search Results" tab or filter the current grid.
                // Let's implement basic filtering by selecting the tab that contains the product or highlighting?
                // Actually, the requirements asked for a "Filterable by Category (Tabs or Buttons) AND Search bar".
                // A common pattern is: Search filters ALL products and shows them in a special view or filters the grids.
                // Let's keep it simple: Search finds the first match and adds it? Or filters view?
                // The python code filters the list.
                // Implementing full search filter in this TabPane structure requires rebuilding tabs.
                // Let's defer complex search for now or just log it.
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
            item.setQuantity(item.getQuantity() + 1);
            // Refresh table view item
            cartTable.refresh();
        } else {
            cartItems.add(new CartItem(product, 1));
        }
        updateTotals();
    }

    @FXML
    private void onQtyInc() {
        CartItem selected = cartTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            selected.setQuantity(selected.getQuantity() + 1);
            cartTable.refresh();
            updateTotals();
        }
    }

    @FXML
    private void onQtyDec() {
        CartItem selected = cartTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            selected.setQuantity(selected.getQuantity() - 1);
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
            cartItems.clear();
            discountAmount = 0.0;
            promoApplied = null;
            discountField.clear();
            paymentField.clear();
            changeLabel.setText("Resto: € 0.00");
            updateTotals();
        }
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
        // Implement logic to add a temporary product
        // Dialog to ask name and price
    }

    @FXML
    private void onPrintManualTag() {
        // Implement logic to print a manual tag
    }

    @FXML
    private void onPayAndPrint() {
        if (cartItems.isEmpty()) {
            showAlert("Attenzione", "Il carrello è vuoto.");
            return;
        }

        double total = getTotal();

        // Simple payment confirmation (in real app, choose method)
        String paymentMethod = "Contanti"; // Default for now

        // 1. Record Sale
        String receiptId = generateReceiptId();
        String timestamp = DateUtils.nowIso();

        for (CartItem item : cartItems) {
            Sale sale = new Sale(
                    timestamp,
                    receiptId,
                    "", // Table number (add UI if needed)
                    item.getProduct().getName(),
                    item.getUnitPrice(),
                    item.getQuantity(),
                    item.getSubtotal(),
                    paymentMethod
            );
            dataService.recordSale(sale);
        }

        // Record discount if any
        if (discountAmount > 0) {
             Sale discountSale = new Sale(
                    timestamp,
                    receiptId,
                    "",
                    "SCONTO",
                    -discountAmount,
                    1,
                    -discountAmount,
                    paymentMethod
            );
            dataService.recordSale(discountSale);
        }

        // 2. Print
        printService.printReceipt(receiptId, new ArrayList<>(cartItems), total, discountAmount, "");

        // 3. Clear
        cartItems.clear();
        discountAmount = 0.0;
        discountField.clear();
        paymentField.clear();
        changeLabel.setText("Resto: € 0.00");
        updateTotals();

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
            double received = Double.parseDouble(paymentField.getText().replace(",", ".").trim());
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
        // Simple ID generation mimicking python logic (YYYYMMDD-XXX)
        // Ideally DataService should handle this state
        return DateUtils.todayFile().replace("-", "") + "-" + System.currentTimeMillis() % 1000;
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
