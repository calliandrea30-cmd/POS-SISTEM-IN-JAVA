package com.pos.controller;

import com.pos.model.Settings;
import com.pos.service.DataService;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;

public class ReceiptEditorController {

    @FXML private TextField titleField;
    @FXML private Spinner<Integer> fontSizeSpinner;
    @FXML private ComboBox<String> alignCombo;
    @FXML private CheckBox boldCheck;
    @FXML private CheckBox italicCheck;
    @FXML private CheckBox underlineCheck;
    @FXML private CheckBox logoCheck;
    @FXML private Label logoPathLabel;
    @FXML private Label footerImagePathLabel;
    @FXML private TextArea notesArea;

    private final DataService dataService = new DataService();
    private Settings settings;

    @FXML
    public void initialize() {
        settings = dataService.getSettings();

        fontSizeSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 4, 1));
        alignCombo.getItems().addAll("left", "center", "right");

        populateFields();
    }

    private void populateFields() {
        titleField.setText(settings.getReceiptTitle());
        fontSizeSpinner.getValueFactory().setValue(Math.max(1, Math.min(4, settings.getReceiptFontSize()))); // Clamp 1-4
        alignCombo.setValue(settings.getReceiptTextAlign());
        boldCheck.setSelected(settings.isReceiptUseBoldTitle());
        italicCheck.setSelected(settings.isReceiptUseItalicTitle());
        underlineCheck.setSelected(settings.isReceiptUseUnderlineTitle());

        logoCheck.setSelected(settings.isReceiptUseLogo());
        logoPathLabel.setText(settings.getReceiptLogoPath() != null ? settings.getReceiptLogoPath() : "Nessun file selezionato");
        footerImagePathLabel.setText(settings.getReceiptFooterImagePath() != null ? settings.getReceiptFooterImagePath() : "Nessun file selezionato");

        notesArea.setText(String.join("\n", settings.getReceiptNotes()));
    }

    @FXML
    private void handleChooseLogo() {
        File file = chooseImage("Seleziona Logo");
        if (file != null) {
            settings.setReceiptLogoPath(file.getAbsolutePath());
            logoPathLabel.setText(file.getAbsolutePath());
            logoCheck.setSelected(true);
        }
    }

    @FXML
    private void handleChooseFooterImage() {
        File file = chooseImage("Seleziona Immagine Footer (QR)");
        if (file != null) {
            settings.setReceiptFooterImagePath(file.getAbsolutePath());
            footerImagePathLabel.setText(file.getAbsolutePath());
        }
    }

    private File chooseImage(String title) {
        FileChooser fc = new FileChooser();
        fc.setTitle(title);
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Immagini", "*.png", "*.jpg", "*.jpeg"));
        return fc.showOpenDialog(titleField.getScene().getWindow());
    }

    @FXML
    private void handleSave() {
        settings.setReceiptTitle(titleField.getText());
        settings.setReceiptFontSize(fontSizeSpinner.getValue());
        settings.setReceiptTextAlign(alignCombo.getValue());
        settings.setReceiptUseBoldTitle(boldCheck.isSelected());
        settings.setReceiptUseItalicTitle(italicCheck.isSelected());
        settings.setReceiptUseUnderlineTitle(underlineCheck.isSelected());
        settings.setReceiptUseLogo(logoCheck.isSelected());
        settings.setReceiptNotes(java.util.Arrays.asList(notesArea.getText().split("\\n")));

        dataService.saveSettings(settings);
        closeWindow();
    }

    @FXML
    private void closeWindow() {
        ((Stage) titleField.getScene().getWindow()).close();
    }
}
