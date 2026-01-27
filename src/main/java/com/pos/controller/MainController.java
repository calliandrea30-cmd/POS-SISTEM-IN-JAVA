package com.pos.controller;

import com.pos.model.CartItem;
import com.pos.model.Product;
import com.pos.model.Settings;
import com.pos.service.DataService;
import com.pos.service.PrintService;
import com.pos.util.CurrencyFormatter;
import javafx.application.HostServices;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.util.*;
import java.util.stream.Collectors;

public class MainController implements Initializable {

    @FXML private Button menuButton;
    @FXML private TextField searchField;
    @FXML private ComboBox<String> categoryFilter;
    @FXML private HBox tableManagementBox;
    @FXML private TextField tableNumberField;
    @FXML private HBox favoritesBox;
    @FXML private VBox productsContainer;

    @FXML private TableView<CartItem> cartTable;
    @FXML private TableColumn<CartItem, String> colItem;
    @FXML private TableColumn<CartItem, Integer> colQty;
    @FXML private TableColumn<CartItem, String> colSubtotal;

    @FXML private Label totalLabel;
    @FXML private TextField discountField;
    @FXML private TextField paymentField;
    @FXML private Label changeLabel;

    private DataService dataService;
    private PrintService printService;
    private HostServices hostServices;

    private ObservableList<Product> allProducts = FXCollections.observableArrayList();
    private FilteredList<Product> filteredProducts;
    private ObservableList<CartItem> cartItems = FXCollections.observableArrayList();

    private double discountAmount = 0.0;
    private String appliedPromoCode = null;

    private static final Map<String, String> CATEGORY_STYLE_CLASSES = new HashMap<>();
    static {
        CATEGORY_STYLE_CLASSES.put("Cucina", "button-kitchen");
        CATEGORY_STYLE_CLASSES.put("Bar", "button-bar");
        CATEGORY_STYLE_CLASSES.put("Bevande", "button-drinks");
        CATEGORY_STYLE_CLASSES.put("Dolci", "button-dessert");
        CATEGORY_STYLE_CLASSES.put("Antipasti", "button-starters");
        CATEGORY_STYLE_CLASSES.put("Primi", "button-first-course");
        CATEGORY_STYLE_CLASSES.put("Secondi", "button-second-course");
        CATEGORY_STYLE_CLASSES.put("Contorni", "button-sides");
        CATEGORY_STYLE_CLASSES.put("Vari", "button-vari");
    }

    public void setServices(DataService dataService, PrintService printService) {
        this.dataService = dataService;
        this.printService = printService;
        loadData();
    }

    public void setHostServices(HostServices hostServices) {
        this.hostServices = hostServices;
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setupCartTable();
        setupFilters();

        paymentField.textProperty().addListener((obs, oldVal, newVal) -> calculateChange());

        discountField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                String corrected = newVal.replace(',', '.');
                if (!newVal.equals(corrected)) {
                    discountField.setText(corrected);
                }
            }
        });

        paymentField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                String corrected = newVal.replace(',', '.');
                if (!newVal.equals(corrected)) {
                    paymentField.setText(corrected);
                }
            }
        });
    }

    private void setupCartTable() {
        colItem.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getName()));
        colQty.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        colSubtotal.setCellValueFactory(data ->
            new SimpleStringProperty(CurrencyFormatter.format(data.getValue().getTotalPrice()))
        );

        cartTable.setItems(cartItems);
        cartItems.addListener((javafx.collections.ListChangeListener<CartItem>) c -> updateTotals());
    }

    private void setupFilters() {
        filteredProducts = new FilteredList<>(allProducts, p -> true);

        searchField.textProperty().addListener((obs, oldVal, newVal) -> updateFilter());
        categoryFilter.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> updateFilter());
    }

    private void updateFilter() {
        String searchText = searchField.getText().toLowerCase();
        String selectedCategory = categoryFilter.getSelectionModel().getSelectedItem();

        filteredProducts.setPredicate(product -> {
            boolean matchesSearch = product.getName().toLowerCase().contains(searchText);
            boolean matchesCategory = selectedCategory == null ||
                                      selectedCategory.equals("Tutte le Categorie") ||
                                      product.getCategory().equals(selectedCategory);
            return matchesSearch && matchesCategory;
        });

        refreshProductGrid();
    }

    private void loadData() {
        if (dataService == null) return;

        Settings settings = dataService.getSettings();
        if (!settings.isTableManagementEnabled()) {
            tableManagementBox.setVisible(false);
            tableManagementBox.setManaged(false);
        }

        List<Product> products = dataService.getProducts();
        allProducts.setAll(products);

        Set<String> categories = products.stream()
            .map(Product::getCategory)
            .collect(Collectors.toCollection(TreeSet::new));

        ObservableList<String> catList = FXCollections.observableArrayList("Tutte le Categorie");
        catList.addAll(categories);
        categoryFilter.setItems(catList);
        categoryFilter.getSelectionModel().selectFirst();

        refreshProductGrid();
        refreshFavorites();
    }

    private void refreshFavorites() {
        if (favoritesBox == null) return;
        favoritesBox.getChildren().clear();
        List<String> topSellers = dataService.getTopSellers(5);

        for (String itemName : topSellers) {
            Button btn = new Button(itemName);
            btn.getStyleClass().addAll("button", "button-info");
            btn.setOnAction(e -> addToCartByName(itemName));
            favoritesBox.getChildren().add(btn);
        }
    }

    private void addToCartByName(String itemName) {
        allProducts.stream()
            .filter(p -> p.getName().equals(itemName))
            .findFirst()
            .ifPresent(this::addToCart);
    }

    private void refreshProductGrid() {
        productsContainer.getChildren().clear();

        Button customBtn = new Button("+ Articolo Vario");
        customBtn.getStyleClass().addAll("button", "button-success");
        customBtn.setMaxWidth(Double.MAX_VALUE);
        customBtn.setOnAction(e -> handleAddCustomItem());
        productsContainer.getChildren().add(customBtn);

        Map<String, List<Product>> byCategory = filteredProducts.stream()
            .collect(Collectors.groupingBy(Product::getCategory, TreeMap::new, Collectors.toList()));

        for (Map.Entry<String, List<Product>> entry : byCategory.entrySet()) {
            String category = entry.getKey();
            List<Product> products = entry.getValue();

            Label catHeader = new Label(category);
            catHeader.getStyleClass().add("section-header");

            FlowPane flow = new FlowPane();
            flow.setHgap(10);
            flow.setVgap(10);

            for (Product p : products) {
                Button btn = createProductButton(p);
                flow.getChildren().add(btn);
            }

            VBox section = new VBox(5, catHeader, flow);
            productsContainer.getChildren().add(section);
        }
    }

    private Button createProductButton(Product p) {
        Button btn = new Button(p.getName() + "\n" + CurrencyFormatter.format(p.getPrice()));
        btn.getStyleClass().add("product-button");

        String styleClass = CATEGORY_STYLE_CLASSES.getOrDefault(p.getCategory(), "button");
        btn.getStyleClass().add(styleClass);

        if (p.getButtonColor() != null && !p.getButtonColor().isEmpty()) {
            btn.setStyle("-fx-background-color: " + p.getButtonColor() + "; -fx-text-fill: black;");
        }

        btn.setOnAction(e -> addToCart(p));
        return btn;
    }

    private void addToCart(Product p) {
        Map<String, Double> variants = p.getVariantsMap();
        if (variants != null && !variants.isEmpty()) {
            // BANNERINO (Variant Dialog)
            List<String> choices = new ArrayList<>();
            for (Map.Entry<String, Double> entry : variants.entrySet()) {
                double vPrice = entry.getValue();
                if (vPrice == 0.0) vPrice = p.getPrice(); // Default to base price if 0? Or maybe 0 is valid.
                // Requirement says "Options like Piccola: 0.0".
                // Usually variant price is the full price, or an addition.
                // Assuming it's the full price override if > 0, or maybe delta?
                // Let's assume it replaces the price for simplicity as per example "Media: 1.50".
                // Wait, 1.50 seems low for a "Media" beer if "Piccola" is 0.
                // Maybe it's an extra cost? "Piccola": 0.0 (Base), "Media": +1.50?
                // The prompt says: "Piccola": 0.0, "Media": 1.50.
                // If Base Product is 5.0, Piccola = 5.0, Media = 6.50?
                // Or maybe they are absolute prices? A beer for 1.50 is cheap.
                // Let's assume it's ADDED to the base price if the map value is small, or absolute if large?
                // Safest bet: Treat as ADD-ON to base price.

                double finalPrice = p.getPrice() + vPrice;
                choices.add(entry.getKey() + " (+" + CurrencyFormatter.format(vPrice) + ")");
            }

            ChoiceDialog<String> dialog = new ChoiceDialog<>(choices.get(0), choices);
            dialog.setTitle("Scegli Formato");
            dialog.setHeaderText("Scegli variante per " + p.getName());
            dialog.setContentText("Variante:");

            Optional<String> result = dialog.showAndWait();
            if (result.isPresent()) {
                String selection = result.get();
                String varName = selection.substring(0, selection.lastIndexOf(" (+"));
                Double extra = variants.get(varName);
                if (extra != null) {
                    addCartItem(p, varName, p.getPrice() + extra);
                }
            }
        } else {
            addCartItem(p, null, p.getPrice());
        }
    }

    private void addCartItem(Product p, String variant, double price) {
        Optional<CartItem> existing = cartItems.stream()
            .filter(item -> item.getProduct().getName().equals(p.getName()) &&
                            Objects.equals(item.getVariantName(), variant))
            .findFirst();

        if (existing.isPresent()) {
            CartItem item = existing.get();
            item.setQuantity(item.getQuantity() + 1);
            int idx = cartItems.indexOf(item);
            cartItems.set(idx, item);
        } else {
            cartItems.add(new CartItem(p, 1, variant, price));
        }
        updateTotals();
    }

    private void handleAddCustomItem() {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Articolo Vario");
        dialog.setHeaderText("Inserisci il prezzo:");
        Optional<String> result = dialog.showAndWait();

        if (result.isPresent()) {
            try {
                double price = Double.parseDouble(result.get().replace(',', '.'));
                if (price <= 0) return;

                TextInputDialog nameDialog = new TextInputDialog("Vario");
                nameDialog.setTitle("Nome Articolo");
                nameDialog.setHeaderText("Inserisci nome:");
                Optional<String> nameResult = nameDialog.showAndWait();

                if (nameResult.isPresent()) {
                    Product custom = new Product();
                    custom.setName(nameResult.get());
                    custom.setPrice(price);
                    custom.setCategory("Vari");
                    addCartItem(custom, null, price);
                }
            } catch (NumberFormatException e) {
                showAlert("Prezzo Invalido", "Inserisci un numero valido.");
            }
        }
    }

    @FXML private void handleQtyPlus() {
        CartItem selected = cartTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            selected.setQuantity(selected.getQuantity() + 1);
            cartTable.refresh();
            updateTotals();
        }
    }

    @FXML private void handleQtyMinus() {
        CartItem selected = cartTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            if (selected.getQuantity() > 1) {
                selected.setQuantity(selected.getQuantity() - 1);
            } else {
                cartItems.remove(selected);
            }
            cartTable.refresh();
            updateTotals();
        }
    }

    @FXML private void handleRemoveItem() {
        CartItem selected = cartTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            cartItems.remove(selected);
            updateTotals();
        }
    }

    @FXML private void handleClearCart() {
        if (cartItems.isEmpty()) return;
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "Svuotare il carrello?", ButtonType.YES, ButtonType.NO);
        if (alert.showAndWait().orElse(ButtonType.NO) == ButtonType.YES) {
            clearCart();
        }
    }

    private void clearCart() {
        cartItems.clear();
        discountField.clear();
        discountAmount = 0.0;
        appliedPromoCode = null;
        paymentField.clear();
        tableNumberField.clear();
        updateTotals();
    }

    @FXML private void handleApplyDiscount() {
        if (appliedPromoCode != null) {
            showAlert("Info", "Sconto manuale non disponibile con codice promo attivo.");
            return;
        }
        String val = discountField.getText().replace(',', '.');
        if (val.isEmpty()) {
            discountAmount = 0.0;
        } else {
            double subtotal = getSubtotal();
            try {
                if (val.endsWith("%")) {
                    double pct = Double.parseDouble(val.substring(0, val.length() - 1));
                    discountAmount = subtotal * (pct / 100.0);
                } else {
                    discountAmount = Double.parseDouble(val);
                }

                if (discountAmount > subtotal) {
                    showAlert("Attenzione", "Lo sconto non può superare il totale.");
                    discountAmount = 0.0;
                    discountField.clear();
                }
            } catch (NumberFormatException e) {
                showAlert("Errore", "Formato sconto non valido.");
            }
        }
        updateTotals();
    }

    @FXML private void handlePromoCode() {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Codice Promo");
        dialog.setHeaderText("Inserisci Codice Promo:");
        Optional<String> result = dialog.showAndWait();

        if (result.isPresent()) {
            String code = result.get().toUpperCase();
            Map<String, Settings.PromoCode> promos = dataService.getSettings().getPromoCodes();

            if (promos != null && promos.containsKey(code)) {
                Settings.PromoCode promo = promos.get(code);
                double subtotal = getSubtotal();

                if ("percent".equalsIgnoreCase(promo.getType())) {
                    discountAmount = subtotal * (promo.getValue() / 100.0);
                } else {
                    discountAmount = promo.getValue();
                }

                if (discountAmount > subtotal) {
                    showAlert("Attenzione", "Lo sconto promo supera il totale.");
                    discountAmount = 0.0;
                    return;
                }

                appliedPromoCode = code;
                discountField.setText(code + " applicato");
                discountField.setDisable(true);
                updateTotals();
                showAlert("Successo", "Promo applicato: " + code);
            } else {
                showAlert("Errore", "Codice Promo non valido.");
            }
        }
    }

    private double getSubtotal() {
        return cartItems.stream().mapToDouble(CartItem::getTotalPrice).sum();
    }

    private void updateTotals() {
        double subtotal = getSubtotal();
        double total = subtotal - discountAmount;
        if (total < 0) total = 0;

        String text = CurrencyFormatter.format(total);
        if (discountAmount > 0) {
            text += " (Sconto: -" + CurrencyFormatter.format(discountAmount) + ")";
        }
        totalLabel.setText(text);
        calculateChange();
    }

    private void calculateChange() {
        try {
            double total = getSubtotal() - discountAmount;
            if (total < 0) total = 0;

            String payText = paymentField.getText();
            if (payText == null || payText.isEmpty()) {
                changeLabel.setText(CurrencyFormatter.format(0));
                changeLabel.setTextFill(Color.BLUE);
                return;
            }

            double received = Double.parseDouble(payText.replace(',', '.'));
            double change = received - total;

            changeLabel.setText(CurrencyFormatter.format(change));
            if (change < 0) {
                changeLabel.setTextFill(Color.RED);
            } else {
                changeLabel.setTextFill(Color.GREEN);
            }
        } catch (NumberFormatException e) {
            changeLabel.setText(CurrencyFormatter.format(0));
        }
    }

    @FXML private void handlePayAndPrint() {
        if (cartItems.isEmpty()) {
            showAlert("Carrello Vuoto", "Aggiungi articoli prima di pagare.");
            return;
        }

        List<String> choices = new ArrayList<>();
        choices.add("Contanti");
        choices.add("Carta/POS");

        ChoiceDialog<String> dialog = new ChoiceDialog<>("Contanti", choices);
        dialog.setTitle("Metodo di Pagamento");
        dialog.setHeaderText("Scegli Metodo di Pagamento");
        dialog.setContentText("Metodo:");

        Optional<String> result = dialog.showAndWait();
        if (result.isPresent()) {
            String method = result.get();
            processSale(method);
        }
    }

    private void processSale(String paymentMethod) {
        String receiptId = dataService.generateReceiptId();
        String tableNum = tableNumberField.getText();

        for (CartItem item : cartItems) {
            // Store item name WITH variant for record
            String itemName = item.getDisplayName();
            dataService.recordSale(receiptId, tableNum, itemName, item.getUnitPrice(), item.getQuantity(), item.getTotalPrice(), paymentMethod);
        }

        if (discountAmount > 0) {
             String discName = (appliedPromoCode != null) ? "PROMO: " + appliedPromoCode : "SCONTO";
             dataService.recordSale(receiptId, tableNum, discName, -discountAmount, 1, -discountAmount, paymentMethod);
        }

        double total = getSubtotal() - discountAmount;
        printService.printReceipt(receiptId, new ArrayList<>(cartItems), total, discountAmount, tableNum);

        clearCart();
        discountField.setDisable(false);
        refreshFavorites();
    }

    @FXML private void handlePrintManualTag() {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Talloncino Manuale");
        dialog.setHeaderText("Inserisci testo per talloncino:");
        Optional<String> result = dialog.showAndWait();
        if (result.isPresent()) {
            printService.printManualTag(result.get(), 1);
        }
    }

    @FXML private void handleNewReceipt() {
        handleClearCart();
    }

    @FXML private void handleMenuButton() {
        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle("Menu Principale");

        VBox layout = new VBox(15);
        layout.setAlignment(Pos.CENTER);
        layout.setPadding(new Insets(20));
        layout.setStyle("-fx-background-color: #f4f4f4;");

        Button btnHistory = createLargeMenuButton("Storico Vendite");
        btnHistory.setOnAction(e -> { stage.close(); openView("sales-history-view.fxml", "Storico Vendite"); });

        Button btnReport = createLargeMenuButton("Chiusura Cassa (Report)");
        btnReport.setOnAction(e -> { stage.close(); handleDailyReport(); });

        Button btnReprint = createLargeMenuButton("Ristampa (Ordini Oggi)");
        btnReprint.setOnAction(e -> { stage.close(); openView("sales-history-view.fxml", "Ristampa Ordini"); }); // Reusing history for now

        Button btnList = createLargeMenuButton("Listino Prodotti");
        btnList.setOnAction(e -> { stage.close(); openView("product-editor-view.fxml", "Gestione Listino"); });

        Button btnSettings = createLargeMenuButton("Impostazioni");
        btnSettings.setOnAction(e -> { stage.close(); openView("settings-view.fxml", "Impostazioni"); });

        Button btnPromo = createLargeMenuButton("Promo & Coupon");
        btnPromo.setOnAction(e -> { stage.close(); openView("promo-editor-view.fxml", "Codici Promo"); });

        Button btnExit = createLargeMenuButton("Esci");
        btnExit.setStyle("-fx-background-color: #dc3545; -fx-text-fill: white; -fx-font-size: 18px; -fx-pref-width: 300; -fx-pref-height: 60;");
        btnExit.setOnAction(e -> Platform.exit());

        layout.getChildren().addAll(btnHistory, btnReport, btnReprint, btnList, btnSettings, btnPromo, btnExit);

        Scene scene = new Scene(layout, 400, 600);
        stage.setScene(scene);
        stage.show();
    }

    private Button createLargeMenuButton(String text) {
        Button btn = new Button(text);
        btn.setStyle("-fx-font-size: 18px; -fx-pref-width: 300; -fx-pref-height: 60;");
        return btn;
    }

    private void openView(String fxml, String title) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/pos/view/" + fxml));
            Parent root = loader.load();
            Stage stage = new Stage();
            stage.setTitle(title);
            stage.setScene(new Scene(root));
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
            showAlert("Errore", "Impossibile aprire la finestra: " + fxml);
        }
    }

    private void handleDailyReport() {
        DataService.DailyStats stats = dataService.getDailyStats();
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Report Giornaliero");
        alert.setHeaderText("Report di Oggi");
        String content = String.format("Scontrini: %d\nIncasso: %s\n\n(Vedi stampa per dettagli)",
                                        stats.getTotalReceipts(), CurrencyFormatter.format(stats.getTotalRevenue()));
        alert.setContentText(content);
        alert.showAndWait();
        printService.printDailyReport(stats);
    }

    private void showAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
