package com.pos.controller;

import com.pos.model.Product;
import com.pos.service.DataService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.util.List;

public class ProductEditorController {

    @FXML private TableView<Product> productTable;
    @FXML private TableColumn<Product, String> colName;
    @FXML private TableColumn<Product, String> colPrice;
    @FXML private TableColumn<Product, String> colCategory;
    @FXML private TableColumn<Product, String> colColor;
    @FXML private TableColumn<Product, String> colVariants;

    @FXML private TextField nameField;
    @FXML private TextField priceField;
    @FXML private TextField categoryField;
    @FXML private TextField colorField;
    @FXML private TextField variantsField;

    private final DataService dataService = new DataService();
    private ObservableList<Product> productList;

    @FXML
    public void initialize() {
        productList = FXCollections.observableArrayList(dataService.loadProducts());

        colName.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getName()));
        colPrice.setCellValueFactory(data -> new SimpleStringProperty(String.valueOf(data.getValue().getPrice())));
        colCategory.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getCategory()));
        colColor.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getButtonColor()));
        colVariants.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getVariants()));

        productTable.setItems(productList);

        productTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                nameField.setText(newVal.getName());
                priceField.setText(String.valueOf(newVal.getPrice()));
                categoryField.setText(newVal.getCategory());
                colorField.setText(newVal.getButtonColor());
                variantsField.setText(newVal.getVariants());
            }
        });
    }

    @FXML
    private void handleAdd() {
        try {
            String name = nameField.getText();
            double price = Double.parseDouble(priceField.getText().replace(',', '.'));
            String category = categoryField.getText();
            String color = colorField.getText();
            String variants = variantsField.getText();

            Product p = new Product();
            p.setName(name);
            p.setPrice(price);
            p.setCategory(category);
            p.setButtonColor(color);
            p.setVariants(variants != null && !variants.isEmpty() ? variants : "[]");
            p.setTicketText(name); // Default

            productList.add(p);
            save();
            clearFields();
        } catch (Exception e) {
            showAlert("Errore", "Dati non validi.");
        }
    }

    @FXML
    private void handleUpdate() {
        Product selected = productTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            try {
                selected.setName(nameField.getText());
                selected.setPrice(Double.parseDouble(priceField.getText().replace(',', '.')));
                selected.setCategory(categoryField.getText());
                selected.setButtonColor(colorField.getText());
                selected.setVariants(variantsField.getText());

                productTable.refresh();
                save();
                clearFields();
            } catch (Exception e) {
                showAlert("Errore", "Dati non validi.");
            }
        }
    }

    @FXML
    private void handleDelete() {
        Product selected = productTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            productList.remove(selected);
            save();
            clearFields();
        }
    }

    private void save() {
        dataService.saveProducts(productList);
    }

    private void clearFields() {
        nameField.clear();
        priceField.clear();
        categoryField.clear();
        colorField.clear();
        variantsField.clear();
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
