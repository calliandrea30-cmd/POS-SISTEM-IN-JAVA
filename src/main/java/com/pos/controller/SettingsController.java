package com.pos.controller;

import com.pos.model.Settings;
import com.pos.service.DataService;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

public class SettingsController {

    private static final Logger LOGGER = Logger.getLogger(SettingsController.class.getName());

    @FXML private TextField receiptTitleField;
    @FXML private Spinner<Integer> fontSizeSpinner;
    @FXML private TextArea receiptNotesArea;

    @FXML private RadioButton rbStandard;
    @FXML private RadioButton rbNetwork;
    @FXML private ToggleGroup printerGroup;
    @FXML private TextField printerNameField;
    @FXML private TextField printerIpField;

    @FXML private CheckBox fortuneEnableCheck;
    @FXML private Spinner<Integer> fortuneFrequencySpinner;
    @FXML private TextField fortuneCodeField;

    @FXML private CheckBox tableMgmtCheck; // Added for table management check

    private final DataService dataService = new DataService();
    private Settings settings;

    @FXML
    public void initialize() {
        try {
            // SAFE INITIALIZATION OF SPINNERS
            if (fontSizeSpinner != null) {
                fontSizeSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 4, 1));
            }
            if (fortuneFrequencySpinner != null) {
                fortuneFrequencySpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 1000, 50));
            }

            settings = dataService.getSettings();
            if (settings == null) {
                settings = new Settings(); // Fallback
            }

            populateFields();

        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error initializing SettingsController", e);
            Alert alert = new Alert(Alert.AlertType.ERROR, "Errore caricamento impostazioni: " + e.getMessage());
            alert.showAndWait();
        }
    }

    private void populateFields() {
        // General
        if (receiptTitleField != null) receiptTitleField.setText(settings.getReceiptTitle());
        if (fontSizeSpinner != null) fontSizeSpinner.getValueFactory().setValue(Math.max(1, Math.min(4, settings.getReceiptFontSize())));

        if (receiptNotesArea != null) {
            String notes = (settings.getReceiptNotes() != null) ? String.join("\n", settings.getReceiptNotes()) : "";
            receiptNotesArea.setText(notes);
        }

        // Printer
        Settings.PrinterConfig pc = settings.getPrinterConfig();
        if (pc == null) pc = new Settings.PrinterConfig(); // Safety

        if ("network".equals(pc.getType())) {
            if (rbNetwork != null) rbNetwork.setSelected(true);
        } else {
            if (rbStandard != null) rbStandard.setSelected(true);
        }

        if (printerNameField != null) printerNameField.setText(pc.getPrinterServiceName());
        if (printerIpField != null) printerIpField.setText(pc.getNetworkIp());

        // Fortune
        if (fortuneEnableCheck != null) fortuneEnableCheck.setSelected(settings.isFortuneEnabled());
        if (fortuneFrequencySpinner != null) fortuneFrequencySpinner.getValueFactory().setValue(settings.getFortuneInterval());
        if (fortuneCodeField != null) fortuneCodeField.setText(settings.getFortunePromoCode());

        // Table Management
        if (tableMgmtCheck != null) tableMgmtCheck.setSelected(settings.isTableManagementEnabled());
    }

    @FXML
    private void handleResetBusinessDay() {
        // Password Check
        String pwd = settings.getManagementPassword();
        if (pwd != null && !pwd.isEmpty()) {
            TextInputDialog dialog = new TextInputDialog("");
            dialog.setTitle("Password");
            dialog.setHeaderText("Inserisci password gestione");
            Optional<String> res = dialog.showAndWait();
            if (res.isEmpty() || !res.get().equals(pwd)) {
                Alert alert = new Alert(Alert.AlertType.ERROR, "Accesso Negato: Password errata.");
                alert.showAndWait();
                return;
            }
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "Sei sicuro di voler resettare la giornata?", ButtonType.YES, ButtonType.NO);
        alert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.YES) {
                dataService.resetBusinessDay();
                Alert info = new Alert(Alert.AlertType.INFORMATION, "Reset eseguito. Nuova data business impostata.");
                info.showAndWait();
            }
        });
    }

    @FXML
    private void handleSave() {
        try {
            settings.setReceiptTitle(receiptTitleField.getText());
            settings.setReceiptFontSize(fontSizeSpinner.getValue());
            settings.setReceiptNotes(java.util.Arrays.asList(receiptNotesArea.getText().split("\\n")));

            Settings.PrinterConfig pc = settings.getPrinterConfig();
            if (pc == null) pc = new Settings.PrinterConfig();

            pc.setType(rbNetwork.isSelected() ? "network" : "standard");
            pc.setPrinterServiceName(printerNameField.getText());
            pc.setNetworkIp(printerIpField.getText());
            settings.setPrinterConfig(pc);

            settings.setFortuneEnabled(fortuneEnableCheck.isSelected());
            settings.setFortuneInterval(fortuneFrequencySpinner.getValue());
            settings.setFortunePromoCode(fortuneCodeField.getText());

            // Add table management toggle support in UI if needed, for now explicit prompt didn't ask for CheckBox in UI but logic implies it.
            // Wait, previous iteration settings view might not have the checkbox. I added the field `tableMgmtCheck`.
            // I should ensure the FXML has it or ignore if null to avoid crash.
            if (tableMgmtCheck != null) settings.setTableManagementEnabled(tableMgmtCheck.isSelected());

            dataService.saveSettings(settings);
            closeWindow();
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error saving settings", e);
            Alert alert = new Alert(Alert.AlertType.ERROR, "Errore salvataggio: " + e.getMessage());
            alert.showAndWait();
        }
    }

    @FXML
    private void closeWindow() {
        if (receiptTitleField != null && receiptTitleField.getScene() != null) {
            ((Stage) receiptTitleField.getScene().getWindow()).close();
        }
    }
}
