package com.pos.controller;

import com.pos.model.Settings;
import com.pos.service.DataService;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Base64;

public class ReceiptEditorController {

    // Campi Intestazione
    @FXML private TextField titleField;
    @FXML private Spinner<Integer> fontSizeSpinner;
    @FXML private ComboBox<String> alignCombo;
    @FXML private CheckBox boldCheck;
    @FXML private CheckBox italicCheck;
    @FXML private CheckBox underlineCheck;

    // Campi Logo (Nuovi)
    @FXML private ImageView logoPreview;
    @FXML private CheckBox logoCheck;

    // Campi Footer
    @FXML private Label footerImagePathLabel;
    @FXML private TextArea notesArea;

    private DataService dataService;
    private Settings settings;

    // Variabile temporanea per il logo in Base64 (prima del salvataggio)
    private String tempLogoBase64;
    private String tempFooterPath;

    @FXML
    public void initialize() {
        dataService = new DataService();
        settings = dataService.getSettings();

        // Configurazione Spinner
        fontSizeSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 4, 1));

        // Configurazione ComboBox
        alignCombo.setItems(FXCollections.observableArrayList("Sinistra", "Centro", "Destra"));

        loadSettings();
    }

    private void loadSettings() {
        if (settings == null) return;

        // 1. Carica Intestazione
        titleField.setText(settings.getReceiptTitle());
        fontSizeSpinner.getValueFactory().setValue(Math.max(1, settings.getReceiptFontSize()));

        String align = settings.getReceiptTextAlign();
        if ("left".equalsIgnoreCase(align)) alignCombo.setValue("Sinistra");
        else if ("right".equalsIgnoreCase(align)) alignCombo.setValue("Destra");
        else alignCombo.setValue("Centro");

        boldCheck.setSelected(settings.isReceiptUseBoldTitle());
        italicCheck.setSelected(settings.isReceiptUseItalicTitle());
        underlineCheck.setSelected(settings.isReceiptUseUnderlineTitle());

        // 2. Carica Logo (Base64 + Preview)
        logoCheck.setSelected(settings.isPrintLogoEnabled()); // Usa il nuovo flag
        tempLogoBase64 = settings.getLogoBase64(); // Usa il nuovo campo Base64

        if (tempLogoBase64 != null && !tempLogoBase64.isEmpty()) {
            try {
                byte[] imgBytes = Base64.getDecoder().decode(tempLogoBase64);
                logoPreview.setImage(new Image(new ByteArrayInputStream(imgBytes)));
            } catch (Exception e) {
                System.err.println("Errore caricamento preview logo: " + e.getMessage());
            }
        }

        // 3. Carica Footer
        tempFooterPath = settings.getReceiptFooterImagePath();
        if (tempFooterPath != null) {
            footerImagePathLabel.setText(new File(tempFooterPath).getName());
        }

        if (settings.getReceiptNotes() != null) {
            notesArea.setText(String.join("\n", settings.getReceiptNotes()));
        }
    }

    @FXML
    private void handleChooseLogo() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Seleziona Logo");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Immagini", "*.png", "*.jpg", "*.jpeg"));

        File file = fileChooser.showOpenDialog(titleField.getScene().getWindow());
        if (file != null) {
            try {
                // Leggi file e converti in Base64
                byte[] fileContent = Files.readAllBytes(file.toPath());
                tempLogoBase64 = Base64.getEncoder().encodeToString(fileContent);

                // Aggiorna anteprima
                logoPreview.setImage(new Image(new ByteArrayInputStream(fileContent)));
                logoCheck.setSelected(true);

            } catch (IOException e) {
                Alert alert = new Alert(Alert.AlertType.ERROR, "Errore lettura immagine: " + e.getMessage());
                alert.showAndWait();
            }
        }
    }

    @FXML
    private void handleRemoveLogo() {
        tempLogoBase64 = null;
        logoPreview.setImage(null);
        logoCheck.setSelected(false);
    }

    @FXML
    private void handleChooseFooterImage() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Seleziona Immagine Footer");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Immagini", "*.png", "*.jpg", "*.jpeg"));

        File file = fileChooser.showOpenDialog(titleField.getScene().getWindow());
        if (file != null) {
            tempFooterPath = file.getAbsolutePath();
            footerImagePathLabel.setText(file.getName());
        }
    }

    @FXML
    private void handleSave() {
        // Salva Intestazione
        settings.setReceiptTitle(titleField.getText());
        settings.setReceiptFontSize(fontSizeSpinner.getValue());

        String alignSel = alignCombo.getValue();
        if ("Sinistra".equals(alignSel)) settings.setReceiptTextAlign("left");
        else if ("Destra".equals(alignSel)) settings.setReceiptTextAlign("right");
        else settings.setReceiptTextAlign("center");

        settings.setReceiptUseBoldTitle(boldCheck.isSelected());
        settings.setReceiptUseItalicTitle(italicCheck.isSelected());
        settings.setReceiptUseUnderlineTitle(underlineCheck.isSelected());

        // Salva Logo (Nuovi campi)
        settings.setLogoBase64(tempLogoBase64);
        settings.setPrintLogoEnabled(logoCheck.isSelected());
        // Aggiorna anche i vecchi campi per compatibilità se necessario, o ignorali
        settings.setReceiptUseLogo(logoCheck.isSelected());

        // Salva Footer
        settings.setReceiptFooterImagePath(tempFooterPath);

        String notes = notesArea.getText();
        if (notes != null && !notes.isEmpty()) {
            settings.setReceiptNotes(Arrays.asList(notes.split("\\n")));
        } else {
            settings.setReceiptNotes(Arrays.asList());
        }

        dataService.saveSettings(settings);
        closeWindow();
    }

    @FXML
    private void closeWindow() {
        if (titleField.getScene() != null && titleField.getScene().getWindow() != null) {
            ((Stage) titleField.getScene().getWindow()).close();
        }
    }
}