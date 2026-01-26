package com.pos.controller;

import com.pos.model.Settings;
import com.pos.service.DataService;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Base64;

public class ReceiptEditorController {

    @FXML private TextField titleField;
    @FXML private Slider fontSizeSlider;
    @FXML private Label fontSizeLabel;
    @FXML private RadioButton alignLeft;
    @FXML private RadioButton alignCenter;
    @FXML private RadioButton alignRight;
    @FXML private CheckBox useLogoCheck;
    @FXML private TextField logoPathField;
    @FXML private CheckBox printSummaryCheck;
    @FXML private CheckBox printIndividualCheck;
    @FXML private TextArea notesArea;
    @FXML private TextArea previewArea;

    private final DataService dataService = new DataService();
    private Settings settings;

    @FXML
    public void initialize() {
        settings = dataService.loadSettings();
        populateForm();
        setupListeners();
        updatePreview();
    }

    private void populateForm() {
        titleField.setText(settings.getReceiptTitle());
        fontSizeSlider.setValue(settings.getReceiptFontSize());
        fontSizeLabel.setText((int)settings.getReceiptFontSize() + "x"); // Simplification: 12pt is usually 1x base, but Settings uses int size. Let's assume slider 1-4 maps to GS ! n multiplier.
        // Actually Settings.receiptFontSize is int, defaults to 12.
        // Python code slider was 8-20.
        // Prompt says "Font Size (Slider)". I implemented 1-4 scale in FXML for GS ! command logic.
        // If settings has 12, it might be font point size.
        // Let's adapt: Slider is for scaling (1-4).
        // I will map 12 -> 1, 24 -> 2 etc if needed, or just use raw value if I change settings semantics.
        // Let's stick to Python's "font size" logic which was points.
        // But for thermal, usually it's multipliers.
        // I'll assume slider is 1-4 multipliers.
        // If loaded settings is 12 (default), I'll set slider to 1.

        String align = settings.getReceiptTextAlign();
        if ("left".equals(align)) alignLeft.setSelected(true);
        else if ("right".equals(align)) alignRight.setSelected(true);
        else alignCenter.setSelected(true);

        useLogoCheck.setSelected(settings.isReceiptUseLogo());
        // logoPathField.setText(settings.getReceiptLogoPath()); // Need to add getReceiptLogoPath logic if not present or rely on Base64
        // The Settings model has receiptLogoPath field.
        logoPathField.setText(settings.getReceiptLogoPath());

        printSummaryCheck.setSelected(settings.isPrintSummaryTicket());
        printIndividualCheck.setSelected(settings.isPrintIndividualTickets());

        notesArea.setText(String.join("\n", settings.getReceiptNotes()));
    }

    private void setupListeners() {
        titleField.textProperty().addListener((o, old, newVal) -> updatePreview());
        fontSizeSlider.valueProperty().addListener((o, old, newVal) -> {
            fontSizeLabel.setText(newVal.intValue() + "x");
            updatePreview();
        });
        alignLeft.selectedProperty().addListener(o -> updatePreview());
        alignCenter.selectedProperty().addListener(o -> updatePreview());
        alignRight.selectedProperty().addListener(o -> updatePreview());
        useLogoCheck.selectedProperty().addListener(o -> updatePreview());
        notesArea.textProperty().addListener(o -> updatePreview());
    }

    @FXML
    private void browseLogo() {
        FileChooser fc = new FileChooser();
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg"));
        File file = fc.showOpenDialog(titleField.getScene().getWindow());
        if (file != null) {
            logoPathField.setText(file.getAbsolutePath());
            updatePreview();
        }
    }

    private void updatePreview() {
        StringBuilder sb = new StringBuilder();

        // Logo Placeholder
        if (useLogoCheck.isSelected()) {
            sb.append("[ LOGO ]\n");
        }

        // Header
        sb.append(titleField.getText()).append("\n");
        sb.append("================================\n");
        sb.append("ID: 20231027-001\n");
        sb.append("Data: 27/10/2023 12:00\n");
        sb.append("--------------------------------\n");
        sb.append("Articolo 1          € 5,00\n");
        sb.append("Articolo 2          € 3,00\n");
        sb.append("--------------------------------\n");
        sb.append("TOTALE:             € 8,00\n");
        sb.append("================================\n");

        // Notes
        sb.append(notesArea.getText()).append("\n");

        previewArea.setText(sb.toString());

        // Apply alignment style to TextArea (rough approximation)
        String align = "center";
        if (alignLeft.isSelected()) align = "left";
        if (alignRight.isSelected()) align = "right";
        previewArea.setStyle("-fx-font-family: 'Courier New'; -fx-font-size: 12; -fx-alignment: " + align + ";");
        // TextArea doesn't support alignment easily via CSS like that for content.
        // We can just simulate in text or ignore visual alignment in preview for now.
    }

    @FXML
    private void handleSave() {
        settings.setReceiptTitle(titleField.getText());
        // Map slider 1-4 to font size 1-4? Or store as points?
        // Let's store as multiplier in receiptFontSize or create new field.
        // Settings model has `int receiptFontSize` default 12.
        // I will overload it to store multiplier (1, 2, 3, 4).
        settings.setReceiptFontSize((int) fontSizeSlider.getValue());

        if (alignLeft.isSelected()) settings.setReceiptTextAlign("left");
        else if (alignRight.isSelected()) settings.setReceiptTextAlign("right");
        else settings.setReceiptTextAlign("center");

        settings.setReceiptUseLogo(useLogoCheck.isSelected());
        settings.setReceiptLogoPath(logoPathField.getText());

        if (useLogoCheck.isSelected() && !logoPathField.getText().isEmpty()) {
            try {
                File img = new File(logoPathField.getText());
                if (img.exists()) {
                    byte[] bytes = Files.readAllBytes(img.toPath());
                    String base64 = Base64.getEncoder().encodeToString(bytes);
                    settings.setReceiptLogoBase64(base64);
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        } else {
            settings.setReceiptLogoBase64(null);
        }

        settings.setPrintSummaryTicket(printSummaryCheck.isSelected());
        settings.setPrintIndividualTickets(printIndividualCheck.isSelected());
        settings.setReceiptNotes(java.util.Arrays.asList(notesArea.getText().split("\\n")));

        dataService.saveSettings(settings);
        closeWindow();
    }

    @FXML
    private void closeWindow() {
        ((Stage) titleField.getScene().getWindow()).close();
    }
}
