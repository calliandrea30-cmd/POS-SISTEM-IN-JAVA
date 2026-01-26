package com.pos.controller;

import com.pos.model.Product;
import com.pos.service.DataService;
import com.pos.util.CurrencyFormatter;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.List;

public class ProductEditorController {

    @FXML private TableView<Product> productTable;
    @FXML private TableColumn<Product, String> colName;
    @FXML private TableColumn<Product, String> colPrice;
    @FXML private TableColumn<Product, String> colCategory;

    @FXML private TextField nameField;
    @FXML private TextField priceField;
    @FXML private TextField categoryField;
    @FXML private ColorPicker colorPicker;
    @FXML private CheckBox stockCheck;
    @FXML private Spinner<Integer> stockSpinner;
    @FXML private Label imageLabel;
    @FXML private ImageView previewImage;

    private final DataService dataService = new DataService();
    private final ObservableList<Product> productList = FXCollections.observableArrayList();
    private Product selectedProduct;

    @FXML
    public void initialize() {
        setupTable();
        loadProducts();
        setupForm();

        // Stock spinner value factory
        stockSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 10000, 0));
    }

    private void setupTable() {
        colName.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getName()));
        colPrice.setCellValueFactory(data -> new SimpleStringProperty(CurrencyFormatter.format(data.getValue().getPrice())));
        colCategory.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getCategory()));

        productTable.setItems(productList);

        productTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                populateForm(newVal);
            }
        });
    }

    private void loadProducts() {
        productList.setAll(dataService.loadProducts());
    }

    private void setupForm() {
        // Clear form logic could go here
    }

    private void populateForm(Product p) {
        selectedProduct = p;
        nameField.setText(p.getName());
        priceField.setText(String.valueOf(p.getPrice()));
        categoryField.setText(p.getCategory());
        stockCheck.setSelected(p.isManageStock());
        stockSpinner.getValueFactory().setValue(p.getStockQuantity());

        try {
            if (p.getButtonColor() != null && !p.getButtonColor().isEmpty()) {
                colorPicker.setValue(javafx.scene.paint.Color.web(p.getButtonColor()));
            } else {
                colorPicker.setValue(javafx.scene.paint.Color.WHITE);
            }
        } catch (Exception e) {
            colorPicker.setValue(javafx.scene.paint.Color.WHITE);
        }

        if (p.getImagePath() != null && !p.getImagePath().isEmpty()) {
            imageLabel.setText(p.getImagePath());
            File imgFile = dataService.getImagesPath().resolve(p.getImagePath()).toFile();
            if (imgFile.exists()) {
                previewImage.setImage(new Image(imgFile.toURI().toString()));
            } else {
                previewImage.setImage(null);
            }
        } else {
            imageLabel.setText("Nessuna");
            previewImage.setImage(null);
        }
    }

    @FXML
    private void handleNew() {
        selectedProduct = null;
        productTable.getSelectionModel().clearSelection();
        nameField.clear();
        priceField.clear();
        categoryField.clear();
        stockCheck.setSelected(false);
        stockSpinner.getValueFactory().setValue(0);
        imageLabel.setText("Nessuna");
        previewImage.setImage(null);
        colorPicker.setValue(javafx.scene.paint.Color.WHITE);
        nameField.requestFocus();
    }

    @FXML
    private void handleDelete() {
        Product selected = productTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            productList.remove(selected);
            dataService.saveProducts(productList);
            handleNew();
        }
    }

    @FXML
    private void handleSelectImage() {
        FileChooser fc = new FileChooser();
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Image Files", "*.png", "*.jpg", "*.jpeg"));
        File file = fc.showOpenDialog(productTable.getScene().getWindow());

        if (file != null) {
            try {
                String fileName = file.getName();
                File dest = dataService.getImagesPath().resolve(fileName).toFile();
                Files.copy(file.toPath(), dest.toPath(), StandardCopyOption.REPLACE_EXISTING);

                imageLabel.setText(fileName);
                previewImage.setImage(new Image(dest.toURI().toString()));
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    @FXML
    private void handleSave() {
        String name = nameField.getText();
        if (name == null || name.isEmpty()) {
            return;
        }

        double price = 0.0;
        try {
            price = Double.parseDouble(priceField.getText().replace(",", "."));
        } catch (Exception e) {}

        String color = toHexString(colorPicker.getValue());

        if (selectedProduct == null) {
            // Create New
            Product p = new Product();
            updateProductFromForm(p, name, price, color);
            productList.add(p);
        } else {
            // Update Existing
            updateProductFromForm(selectedProduct, name, price, color);
            productTable.refresh();
        }

        dataService.saveProducts(productList);
    }

    private void updateProductFromForm(Product p, String name, double price, String color) {
        p.setName(name);
        p.setPrice(price);
        p.setCategory(categoryField.getText());
        p.setButtonColor(color);
        p.setManageStock(stockCheck.isSelected());
        p.setStockQuantity(stockSpinner.getValue());

        if (!"Nessuna".equals(imageLabel.getText())) {
            p.setImagePath(imageLabel.getText());
        }
    }

    private String toHexString(javafx.scene.paint.Color color) {
        return String.format("#%02X%02X%02X",
                (int) (color.getRed() * 255),
                (int) (color.getGreen() * 255),
                (int) (color.getBlue() * 255));
    }

    @FXML
    private void closeWindow() {
        ((Stage) productTable.getScene().getWindow()).close();
    }
}
