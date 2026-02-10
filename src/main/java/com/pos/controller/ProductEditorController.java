package com.pos.controller;

import com.pos.model.Product;
import com.pos.service.DataService;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.util.Callback;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ProductEditorController {

    @FXML private TableView<Product> productTable;
    @FXML private TableColumn<Product, String> colName;
    @FXML private TableColumn<Product, Double> colPrice;
    @FXML private TableColumn<Product, String> colCategory;
    @FXML private TableColumn<Product, Integer> colStock; // Nuova colonna Stock

    private final DataService dataService = new DataService();
    private ObservableList<Product> productList;

    @FXML
    public void initialize() {
        productList = FXCollections.observableArrayList(dataService.getProducts());

        colName.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getName()));
        colPrice.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getPrice()));
        colCategory.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCategory()));

        // Configurazione Colonna Stock
        colStock.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue().getStockQuantity()));
        colStock.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(Integer item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item.toString());
                    if (item < 5) setStyle("-fx-text-fill: red; -fx-font-weight: bold;");
                    else setStyle("");
                }
            }
        });

        productTable.setItems(productList);
    }

    @FXML
    private void handleAddProduct() {
        openEditDialog(new Product("Nuovo", 0.0, "Vari", "", "", "", "", ""));
    }

    @FXML
    private void handleEditProduct() {
        Product selected = productTable.getSelectionModel().getSelectedItem();
        if (selected != null) openEditDialog(selected);
    }

    @FXML
    private void handleRemoveProduct() {
        Product selected = productTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            productList.remove(selected);
            dataService.saveProducts(new ArrayList<>(productList));
        }
    }

    @FXML
    private void closeWindow() {
        ((javafx.stage.Stage) productTable.getScene().getWindow()).close();
    }

    private void openEditDialog(Product product) {
        Dialog<Product> dialog = new Dialog<>();
        dialog.setTitle("Modifica Prodotto");
        dialog.setHeaderText("Dettagli Prodotto: " + product.getName());

        ButtonType saveButtonType = new ButtonType("Salva", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));

        TextField nameField = new TextField(product.getName());
        TextField priceField = new TextField(String.valueOf(product.getPrice()));
        ComboBox<String> categoryField = new ComboBox<>();
        categoryField.setEditable(true);
        categoryField.getItems().addAll("Cucina", "Bar", "Bevande", "Dolci", "Vari");
        categoryField.setValue(product.getCategory());

        TextField stockField = new TextField(String.valueOf(product.getStockQuantity() != null ? product.getStockQuantity() : 0));
        CheckBox manageStockCheck = new CheckBox("Gestisci Magazzino");
        manageStockCheck.setSelected(product.isManageStock());

        // Campo per il testo ticket standard
        TextField ticketTextField = new TextField(product.getTicketText() != null ? product.getTicketText() : "");

        // Button per Stampe Avanzate
        Button btnAdvancedPrint = new Button("Configura Stampe Extra (es. 7 Calici)");
        // Variabile temporanea per le regole
        final StringBuilder tempRules = new StringBuilder(product.getAdvancedPrint() != null ? product.getAdvancedPrint() : "");

        btnAdvancedPrint.setOnAction(e -> {
            // Dialogo semplice per gestire la stringa delle regole
            TextInputDialog ruleDialog = new TextInputDialog(tempRules.toString());
            ruleDialog.setTitle("Stampe Extra");
            ruleDialog.setHeaderText("Formato: Label,Copie;Label,Copie");
            ruleDialog.setContentText("Esempio: Calice,7;Tovagliolo,1");
            ruleDialog.showAndWait().ifPresent(val -> tempRules.replace(0, tempRules.length(), val));
        });

        grid.add(new Label("Nome:"), 0, 0);
        grid.add(nameField, 1, 0);
        grid.add(new Label("Prezzo:"), 0, 1);
        grid.add(priceField, 1, 1);
        grid.add(new Label("Categoria:"), 0, 2);
        grid.add(categoryField, 1, 2);
        grid.add(new Label("Testo Ticket:"), 0, 3);
        grid.add(ticketTextField, 1, 3);
        grid.add(manageStockCheck, 0, 4);
        grid.add(new Label("Qtà Stock:"), 0, 5);
        grid.add(stockField, 1, 5);
        grid.add(btnAdvancedPrint, 0, 6, 2, 1);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == saveButtonType) {
                product.setName(nameField.getText());
                try {
                    product.setPrice(Double.parseDouble(priceField.getText().replace(",", ".")));
                } catch (NumberFormatException e) {
                    product.setPrice(0.0);
                }
                product.setCategory(categoryField.getValue());
                product.setTicketText(ticketTextField.getText());
                product.setManageStock(manageStockCheck.isSelected());
                try {
                    product.setStockQuantity(Integer.parseInt(stockField.getText()));
                } catch (Exception ex) { product.setStockQuantity(0); }

                product.setAdvancedPrint(tempRules.toString()); // Salva le regole
                return product;
            }
            return null;
        });

        Optional<Product> result = dialog.showAndWait();

        result.ifPresent(p -> {
            if (!productList.contains(p)) productList.add(p);
            productTable.refresh();
            dataService.saveProducts(new ArrayList<>(productList));
        });
    }
}
