package com.pos.controller;

import com.pos.model.Settings;
import com.pos.service.DataService;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.util.Map;

public class PromoCodeEditorController {

    @FXML private TableView<Map.Entry<String, Settings.PromoCode>> promoTable;
    @FXML private TableColumn<Map.Entry<String, Settings.PromoCode>, String> colCode;
    @FXML private TableColumn<Map.Entry<String, Settings.PromoCode>, String> colType;
    @FXML private TableColumn<Map.Entry<String, Settings.PromoCode>, String> colValue;
    @FXML private TableColumn<Map.Entry<String, Settings.PromoCode>, String> colDesc;

    private final DataService dataService = new DataService();
    private Settings settings;
    private ObservableList<Map.Entry<String, Settings.PromoCode>> promoList;

    @FXML
    public void initialize() {
        settings = dataService.loadSettings();
        promoList = FXCollections.observableArrayList(settings.getPromoCodes().entrySet());

        setupTable();
    }

    private void setupTable() {
        colCode.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getKey()));
        colType.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getValue().getType()));
        colValue.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getValue().getValue())));
        colDesc.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getValue().getDescription()));

        promoTable.setItems(promoList);
    }

    @FXML
    private void handleAdd() {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Nuovo Promo");
        dialog.setHeaderText("Inserisci codice (es. SALE10)");
        dialog.showAndWait().ifPresent(code -> {
            code = code.toUpperCase();
            if (settings.getPromoCodes().containsKey(code)) {
                Alert alert = new Alert(Alert.AlertType.ERROR, "Codice esistente.");
                alert.showAndWait();
                return;
            }

            Settings.PromoCode p = new Settings.PromoCode();
            p.setType("percent");
            p.setValue(10);
            p.setDescription("Nuovo Promo");

            settings.getPromoCodes().put(code, p);
            refreshList();
            dataService.saveSettings(settings);
        });
    }

    @FXML
    private void handleRemove() {
        var selected = promoTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            settings.getPromoCodes().remove(selected.getKey());
            refreshList();
            dataService.saveSettings(settings);
        }
    }

    private void refreshList() {
        promoList.setAll(settings.getPromoCodes().entrySet());
    }

    @FXML
    private void closeWindow() {
        ((Stage) promoTable.getScene().getWindow()).close();
    }
}
