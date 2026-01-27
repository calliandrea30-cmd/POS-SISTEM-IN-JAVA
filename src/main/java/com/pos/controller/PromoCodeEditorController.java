package com.pos.controller;

import com.pos.model.Settings;
import com.pos.service.DataService;
import javafx.beans.property.SimpleStringProperty;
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
        settings = dataService.getSettings();
        promoList = FXCollections.observableArrayList(settings.getPromoCodes().entrySet());

        colCode.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getKey()));
        colType.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getValue().getType()));
        colValue.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getValue().getValue())));
        colDesc.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getValue().getDescription()));

        promoTable.setItems(promoList);
    }

    @FXML
    private void handleAdd() {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Nuovo Codice Promo");
        dialog.setHeaderText("Inserisci il codice (es. SCONTO10):");
        dialog.setContentText("Codice:");

        dialog.showAndWait().ifPresent(code -> {
            code = code.toUpperCase().trim();
            if (code.isEmpty()) return;

            if (settings.getPromoCodes().containsKey(code)) {
                showAlert("Errore", "Codice già esistente.");
                return;
            }

            // Ask for type
            ChoiceDialog<String> typeDialog = new ChoiceDialog<>("Percentuale (%)", "Percentuale (%)", "Fisso (€)");
            typeDialog.setTitle("Tipo Sconto");
            typeDialog.setHeaderText("Scegli il tipo di sconto:");
            typeDialog.setContentText("Tipo:");

            String typeResult = typeDialog.showAndWait().orElse(null);
            if (typeResult == null) return;

            String type = typeResult.equals("Percentuale (%)") ? "percent" : "fixed";

            // Ask for value
            TextInputDialog valDialog = new TextInputDialog("0");
            valDialog.setTitle("Valore Sconto");
            valDialog.setHeaderText("Inserisci il valore (es. 10):");
            valDialog.setContentText("Valore:");

            String valStr = valDialog.showAndWait().orElse(null);
            if (valStr == null) return;

            try {
                double value = Double.parseDouble(valStr.replace(',', '.'));

                Settings.PromoCode p = new Settings.PromoCode();
                p.setType(type);
                p.setValue(value);
                p.setDescription("Promo Manuale");

                settings.getPromoCodes().put(code, p);
                refreshTable();
                dataService.saveSettings(settings);

            } catch (NumberFormatException e) {
                showAlert("Errore", "Valore numerico non valido.");
            }
        });
    }

    @FXML
    private void handleRemove() {
        var selected = promoTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            settings.getPromoCodes().remove(selected.getKey());
            refreshTable();
            dataService.saveSettings(settings);
        } else {
            showAlert("Attenzione", "Seleziona un codice da rimuovere.");
        }
    }

    private void refreshTable() {
        promoList.setAll(settings.getPromoCodes().entrySet());
    }

    @FXML
    private void closeWindow() {
        Stage stage = (Stage) promoTable.getScene().getWindow();
        stage.close();
    }

    private void showAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
