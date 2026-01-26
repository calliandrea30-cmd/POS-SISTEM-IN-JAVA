package com.pos.controller;

import com.pos.model.Settings;
import com.pos.service.DataService;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;
import java.util.Optional;

public class SettingsController {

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

    private final DataService dataService = new DataService();
    private Settings settings;

    @FXML
    public void initialize() {
        // FIX: Initialize Spinners first!
        // ValueFactory must be set before setting value in populateFields
        fontSizeSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 4, 1));
        fortuneFrequencySpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 1000, 50));

        settings = dataService.loadSettings();
        populateFields();
    }

    private void populateFields() {
        // General
        receiptTitleField.setText(settings.getReceiptTitle());
        // Handle font size mapping if needed, assuming direct int 1-4
        fontSizeSpinner.getValueFactory().setValue(settings.getReceiptFontSize());

        receiptNotesArea.setText(String.join("\n", settings.getReceiptNotes()));

        // Printer
        Settings.PrinterConfig pc = settings.getPrinterConfig();
        if ("network".equals(pc.getType())) {
            rbNetwork.setSelected(true);
        } else {
            rbStandard.setSelected(true);
        }
        printerNameField.setText(pc.getPrinterServiceName());
        printerIpField.setText(pc.getNetworkIp());

        // Fortune
        fortuneEnableCheck.setSelected(settings.isFortuneEnabled());
        fortuneFrequencySpinner.getValueFactory().setValue(settings.getFortuneInterval());
        fortuneCodeField.setText(settings.getFortunePromoCode());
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
        settings.setReceiptTitle(receiptTitleField.getText());
        settings.setReceiptFontSize(fontSizeSpinner.getValue());
        settings.setReceiptNotes(java.util.Arrays.asList(receiptNotesArea.getText().split("\\n")));

        Settings.PrinterConfig pc = settings.getPrinterConfig();
        pc.setType(rbNetwork.isSelected() ? "network" : "standard");
        pc.setPrinterServiceName(printerNameField.getText());
        pc.setNetworkIp(printerIpField.getText());
        settings.setPrinterConfig(pc);

        settings.setFortuneEnabled(fortuneEnableCheck.isSelected());
        settings.setFortuneInterval(fortuneFrequencySpinner.getValue());
        settings.setFortunePromoCode(fortuneCodeField.getText());

        dataService.saveSettings(settings);
        closeWindow();
    }

    @FXML
    private void closeWindow() {
        ((Stage) receiptTitleField.getScene().getWindow()).close();
    }
}
