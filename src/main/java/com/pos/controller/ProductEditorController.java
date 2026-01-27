package com.pos.controller;

import com.pos.model.Product;
import com.pos.service.DataService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.paint.Color;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.stream.Collectors;

public class ProductEditorController {

    @FXML private TableView<Product> productTable;
    @FXML private TableColumn<Product, String> colName;
    @FXML private TableColumn<Product, String> colPrice;
    @FXML private TableColumn<Product, String> colCategory;
    @FXML private TableColumn<Product, String> colStock;

    @FXML private TextField nameField;
    @FXML private TextField priceField;
    @FXML private ComboBox<String> categoryCombo;
    @FXML private ColorPicker colorPicker;
    @FXML private CheckBox stockCheck;
    @FXML private TextField stockField;

    @FXML private ImageView imagePreview;
    @FXML private Label imagePathLabel;

    private final DataService dataService = new DataService();
    private ObservableList<Product> productList;
    private Product currentSelection;

    @FXML
    public void initialize() {
        productList = FXCollections.observableArrayList(dataService.getProducts());

        colName.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getName()));
        colPrice.setCellValueFactory(data -> new SimpleStringProperty(String.format("%.2f", data.getValue().getPrice())));
        colCategory.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getCategory()));
        colStock.setCellValueFactory(data -> {
            if (data.getValue().isManageStock()) {
                return new SimpleStringProperty(String.valueOf(data.getValue().getStockQuantity()));
            }
            return new SimpleStringProperty("-");
        });

        productTable.setItems(productList);

        // Populate categories
        categoryCombo.getItems().addAll(
            productList.stream().map(Product::getCategory).distinct().sorted().collect(Collectors.toList())
        );

        stockCheck.selectedProperty().addListener((obs, oldVal, newVal) -> stockField.setDisable(!newVal));

        productTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> loadProduct(newVal));

        colorPicker.setValue(Color.WHITE);
    }

    private void loadProduct(Product p) {
        currentSelection = p;
        if (p != null) {
            nameField.setText(p.getName());
            priceField.setText(String.valueOf(p.getPrice()));
            categoryCombo.setValue(p.getCategory());

            try {
                if (p.getButtonColor() != null && !p.getButtonColor().isEmpty()) {
                    colorPicker.setValue(Color.web(p.getButtonColor()));
                } else {
                    colorPicker.setValue(Color.WHITE);
                }
            } catch (Exception e) { colorPicker.setValue(Color.WHITE); }

            stockCheck.setSelected(p.isManageStock());
            stockField.setText(p.getStockQuantity() != null ? String.valueOf(p.getStockQuantity()) : "0");

            // Image
            String imgPath = p.getImagePath();
            if (imgPath != null && !imgPath.isEmpty()) {
                imagePathLabel.setText(imgPath);
                try {
                    // Try relative to data dir
                    Path path = dataService.getImagesPath().getParent().resolve(imgPath);
                    if (Files.exists(path)) {
                        imagePreview.setImage(new Image(path.toUri().toString()));
                    } else {
                        imagePreview.setImage(null);
                    }
                } catch (Exception e) { imagePreview.setImage(null); }
            } else {
                imagePathLabel.setText("Nessuna");
                imagePreview.setImage(null);
            }
        } else {
            handleNew();
        }
    }

    @FXML
    private void handleNew() {
        productTable.getSelectionModel().clearSelection();
        currentSelection = null;
        nameField.clear();
        priceField.clear();
        categoryCombo.getSelectionModel().clearSelection();
        colorPicker.setValue(Color.WHITE);
        stockCheck.setSelected(false);
        stockField.clear();
        imagePathLabel.setText("Nessuna");
        imagePreview.setImage(null);
    }

    @FXML
    private void handleChooseImage() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Scegli Immagine Prodotto");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Immagini", "*.png", "*.jpg", "*.jpeg"));
        File file = fc.showOpenDialog(productTable.getScene().getWindow());

        if (file != null) {
            try {
                // Copy to data/images
                String fileName = file.getName();
                Path destDir = dataService.getImagesPath();
                if (!Files.exists(destDir)) Files.createDirectories(destDir);

                Path destFile = destDir.resolve(fileName);
                Files.copy(file.toPath(), destFile, StandardCopyOption.REPLACE_EXISTING);

                String relativePath = "images/" + fileName;
                imagePathLabel.setText(relativePath);
                imagePreview.setImage(new Image(destFile.toUri().toString()));

            } catch (IOException e) {
                showAlert("Errore", "Impossibile copiare l'immagine: " + e.getMessage());
            }
        }
    }

    @FXML
    private void handleSave() {
        try {
            String name = nameField.getText();
            if (name == null || name.isEmpty()) {
                showAlert("Errore", "Il nome è obbligatorio.");
                return;
            }

            double price = Double.parseDouble(priceField.getText().replace(',', '.'));
            String category = categoryCombo.getValue();
            if (category == null) category = "Vari";

            String color = toHexString(colorPicker.getValue());
            boolean stock = stockCheck.isSelected();
            int stockQty = 0;
            if (stock) {
                stockQty = Integer.parseInt(stockField.getText());
            }

            Product p = (currentSelection != null) ? currentSelection : new Product();
            p.setName(name);
            p.setPrice(price);
            p.setCategory(category);
            p.setButtonColor(color);
            p.setManageStock(stock);
            p.setStockQuantity(stockQty);

            String imgPath = imagePathLabel.getText();
            if (!"Nessuna".equals(imgPath)) {
                p.setImagePath(imgPath);
            }

            if (currentSelection == null) {
                productList.add(p);
                // Also default ticket text
                p.setTicketText(name);
            } else {
                productTable.refresh();
            }

            dataService.saveProducts(productList);

            // Add new category to combo if unique
            if (!categoryCombo.getItems().contains(category)) {
                categoryCombo.getItems().add(category);
            }

            if (currentSelection == null) {
                handleNew(); // Reset after add
            }

        } catch (NumberFormatException e) {
            showAlert("Errore", "Formato numerico non valido (Prezzo o Stock).");
        }
    }

    @FXML
    private void handleDelete() {
        Product selected = productTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "Eliminare " + selected.getName() + "?", ButtonType.YES, ButtonType.NO);
            if (alert.showAndWait().orElse(ButtonType.NO) == ButtonType.YES) {
                productList.remove(selected);
                dataService.saveProducts(productList);
                handleNew();
            }
        }
    }

    private String toHexString(Color c) {
        return String.format("#%02X%02X%02X",
            (int) (c.getRed() * 255),
            (int) (c.getGreen() * 255),
            (int) (c.getBlue() * 255));
    }

    @FXML
    private void closeWindow() {
        ((Stage) productTable.getScene().getWindow()).close();
    }

    private void showAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
