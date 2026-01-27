package com.pos.controller;

import com.pos.service.DataService;
import com.pos.service.PrintService;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.Node;
import javafx.event.ActionEvent;
import javafx.scene.control.TextInputDialog;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.Optional;

public class DashboardController {

    private DataService dataService;
    private PrintService printService;

    public void setServices(DataService dataService, PrintService printService) {
        this.dataService = dataService;
        this.printService = printService;
    }

    @FXML
    private void handleProducts() {
        openView("product-editor-view.fxml", "Gestione Listino");
    }

    @FXML
    private void handleHistory() {
        openView("sales-history-view.fxml", "Storico Vendite");
    }

    @FXML
    private void handleDailyReport() {
        if (printService != null && dataService != null) {
            printService.printDailyReport(dataService.getDailyStats());
            showAlert(Alert.AlertType.INFORMATION, "Stampa", "Report inviato alla stampante.");
        }
    }

    @FXML
    private void handleManualTags() {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Talloncino Manuale");
        dialog.setHeaderText("Inserisci testo per talloncino:");
        Optional<String> result = dialog.showAndWait();
        if (result.isPresent()) {
            if (printService != null) {
                printService.printManualTag(result.get(), 1);
            }
        }
    }

    @FXML
    private void handlePromo() {
        openView("promo-editor-view.fxml", "Codici Promo");
    }

    @FXML
    private void handleSettings() {
        openView("settings-view.fxml", "Impostazioni");
    }

    @FXML
    private void handleBackup() {
        if (dataService != null) {
            dataService.performBackup();
            showAlert(Alert.AlertType.INFORMATION, "Backup", "Backup completato con successo in data/backups/.");
        }
    }

    @FXML
    private void handleExit() {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "Sei sicuro di voler uscire?", ButtonType.YES, ButtonType.NO);
        if (alert.showAndWait().orElse(ButtonType.NO) == ButtonType.YES) {
            Platform.exit();
        }
    }

    @FXML
    private void handleClose(ActionEvent event) {
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        stage.close();
    }

    // Fallback for handleClose if button id isn't 'closeButton' or not injected?
    // Actually handleClose is triggered by button, so I can get source?
    // Easier: inject the button or use generic node.
    // In FXML: <Button text="Chiudi Menu" onAction="#handleClose" ... />
    // I can assume the button that called this is the source, but simpler to just get Scene from any injected node or pass event.
    // I'll make sure there is a node I can use. I didn't give fx:id to the close button in FXML.
    // I'll update logic to use `Button` source if possible, or just inject a random node like a container?
    // FXML: fx:controller="...DashboardController"
    // I'll assume I can just use `Platform.runLater` or something? No.
    // Let's rely on event source if I change signature or just add fx:id to a button in FXML?
    // I already wrote FXML without fx:id for buttons.
    // I will rewrite FXML to add fx:id to close button? Or just use `Scene` from `handleProducts` source?
    // Standard way: `((Stage)((Node)event.getSource()).getScene().getWindow()).close();`
    // I'll change signature to `handleClose(javafx.event.ActionEvent event)`.

    // Actually, I'll rewrite the method to accept event.

    private void openView(String fxml, String title) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/pos/view/" + fxml));
            Parent root = loader.load();
            Stage stage = new Stage();
            stage.setTitle(title);
            stage.setScene(new Scene(root));
            stage.initModality(Modality.APPLICATION_MODAL);

            // Re-load settings/products if needed on close?
            // The dashboard itself doesn't need to refresh much, but Main does.
            // If Settings changes, DataService in Dashboard might need refresh if it caches?
            // DataService methods like `getSettings()` reload if null, but if already loaded...
            // `DataService.loadSettings()` forces reload.
            // So if I open Settings and change logic, Dashboard `dataService` instance (shared) should reflect it?
            // `SettingsController` uses a `new DataService()` usually or shared?
            // `MainController` creates `new DataService()`.
            // `SettingsController` creates `new DataService()`.
            // Since they are stateless regarding file content (read on demand or reload), it's fine.
            // But `DataService` has `currentSettings` cache.
            // `loadSettings()` refreshes it.

            stage.showAndWait();

            // Refresh local dataService instance if needed
            if (dataService != null) {
                dataService.loadSettings();
                dataService.loadProducts();
            }

        } catch (IOException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Errore", "Impossibile aprire la finestra: " + fxml);
        }
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
