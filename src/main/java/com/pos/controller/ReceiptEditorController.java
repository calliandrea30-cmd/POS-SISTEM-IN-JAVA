package com.pos.controller;

import com.pos.model.ReceiptElement;
import com.pos.model.ReceiptTemplate;
import com.pos.model.Settings;
import com.pos.service.DataService;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

public class ReceiptEditorController {

    @FXML private ListView<ReceiptElement> elementsListView;
    @FXML private TextField contentField;
    @FXML private ComboBox<String> alignmentCombo;
    @FXML private CheckBox boldCheck;
    @FXML private CheckBox doubleHeightCheck;
    @FXML private ComboBox<ReceiptElement.Type> typeCombo;

    // Campi per gestire i dati
    private DataService dataService;
    private ReceiptTemplate currentTemplate;

    // COSTRUTTORE VUOTO (Obbligatorio per JavaFX)
    public ReceiptEditorController() {
    }

    // Metodo da chiamare SUBITO DOPO aver caricato l'FXML
    public void setDataService(DataService dataService) {
        this.dataService = dataService;
        loadData();
    }

    @FXML
    public void initialize() {
        // Configurazione statica dell'interfaccia (non dipende dai dati)
        alignmentCombo.setItems(FXCollections.observableArrayList("LEFT", "CENTER", "RIGHT"));
        typeCombo.setItems(FXCollections.observableArrayList(ReceiptElement.Type.values()));

        // Listener selezione
        elementsListView.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                populateForm(newVal);
            }
        });
    }

    private void loadData() {
        if (dataService == null) return;

        Settings settings = dataService.getSettings();
        currentTemplate = settings.getActiveTemplate();

        // Configura la lista
        elementsListView.setItems(FXCollections.observableArrayList(currentTemplate.getElements()));
        elementsListView.setCellFactory(param -> new ListCell<>() {
            @Override
            protected void updateItem(ReceiptElement item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(String.format("[%s] %s", item.getType(), item.getContent()));
                }
            }
        });

        // Seleziona il primo elemento
        if (!currentTemplate.getElements().isEmpty()) {
            elementsListView.getSelectionModel().select(0);
        }
    }

    private void populateForm(ReceiptElement el) {
        contentField.setText(el.getContent());
        alignmentCombo.setValue(el.getAlignment());
        boldCheck.setSelected(el.isBold());
        doubleHeightCheck.setSelected(el.isDoubleHeight());
        typeCombo.setValue(el.getType());

        boolean isTextType = (el.getType() == ReceiptElement.Type.TEXT || el.getType() == ReceiptElement.Type.BARCODE || el.getType() == ReceiptElement.Type.IMAGE);
        contentField.setDisable(!isTextType);
    }

    @FXML
    private void handleApplyChanges() {
        ReceiptElement selected = elementsListView.getSelectionModel().getSelectedItem();
        if (selected != null) {
            selected.setContent(contentField.getText());
            selected.setAlignment(alignmentCombo.getValue());
            selected.setBold(boldCheck.isSelected());
            selected.setDoubleHeight(doubleHeightCheck.isSelected());
            selected.setType(typeCombo.getValue());
            elementsListView.refresh();
        }
    }

    @FXML
    private void handleAddElement() {
        if (currentTemplate == null) return;
        ReceiptElement newEl = new ReceiptElement(ReceiptElement.Type.TEXT, "Nuova Riga", "LEFT", false, false);
        currentTemplate.getElements().add(newEl);
        elementsListView.setItems(FXCollections.observableArrayList(currentTemplate.getElements()));
        elementsListView.getSelectionModel().select(newEl);
    }

    @FXML
    private void handleRemoveElement() {
        ReceiptElement selected = elementsListView.getSelectionModel().getSelectedItem();
        if (selected != null && currentTemplate != null) {
            currentTemplate.getElements().remove(selected);
            elementsListView.setItems(FXCollections.observableArrayList(currentTemplate.getElements()));
        }
    }

    @FXML
    private void handleMoveUp() {
        int index = elementsListView.getSelectionModel().getSelectedIndex();
        if (index > 0 && currentTemplate != null) {
            ReceiptElement el = currentTemplate.getElements().remove(index);
            currentTemplate.getElements().add(index - 1, el);
            elementsListView.setItems(FXCollections.observableArrayList(currentTemplate.getElements()));
            elementsListView.getSelectionModel().select(index - 1);
        }
    }

    @FXML
    private void handleMoveDown() {
        int index = elementsListView.getSelectionModel().getSelectedIndex();
        if (currentTemplate != null && index >= 0 && index < currentTemplate.getElements().size() - 1) {
            ReceiptElement el = currentTemplate.getElements().remove(index);
            currentTemplate.getElements().add(index + 1, el);
            elementsListView.setItems(FXCollections.observableArrayList(currentTemplate.getElements()));
            elementsListView.getSelectionModel().select(index + 1);
        }
    }

    @FXML
    private void handleSave() {
        if (dataService != null) {
            dataService.saveSettings();
            Alert alert = new Alert(Alert.AlertType.INFORMATION, "Layout scontrino salvato!");
            alert.show();
        }
    }
}