package com.pos.controller;

import com.pos.model.Settings;
import com.pos.service.DataService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;

public class TagEditorController {

    @FXML private ListView<String> templateList;
    @FXML private TextField titleField;
    @FXML private TextArea contentArea;

    private final DataService dataService = new DataService();
    private Settings settings;
    private ObservableList<Settings.TagTemplate> templates;

    @FXML
    public void initialize() {
        settings = dataService.loadSettings();
        templates = FXCollections.observableArrayList(settings.getTagTemplates());

        templateList.setItems(FXCollections.observableArrayList());
        updateListUI();

        templateList.getSelectionModel().selectedIndexProperty().addListener((o, old, newVal) -> {
            if (newVal.intValue() >= 0) {
                loadTemplate(templates.get(newVal.intValue()));
            }
        });
    }

    private void updateListUI() {
        ObservableList<String> names = FXCollections.observableArrayList();
        for (Settings.TagTemplate t : templates) {
            names.add(t.getTitle());
        }
        templateList.setItems(names);
    }

    private void loadTemplate(Settings.TagTemplate t) {
        titleField.setText(t.getTitle());
        contentArea.setText(t.getText());
    }

    @FXML
    private void handleAdd() {
        Settings.TagTemplate t = new Settings.TagTemplate("Nuovo Talloncino", "TESTO");
        templates.add(t);
        updateListUI();
        templateList.getSelectionModel().selectLast();
    }

    @FXML
    private void handleRemove() {
        int idx = templateList.getSelectionModel().getSelectedIndex();
        if (idx >= 0) {
            templates.remove(idx);
            updateListUI();
        }
    }

    @FXML
    private void handleSave() {
        int idx = templateList.getSelectionModel().getSelectedIndex();
        if (idx >= 0) {
            // Update currently selected before saving all
            Settings.TagTemplate t = templates.get(idx);
            t.setTitle(titleField.getText());
            t.setText(contentArea.getText());
        }

        settings.setTagTemplates(new java.util.ArrayList<>(templates));
        dataService.saveSettings(settings);
        closeWindow();
    }

    @FXML
    private void closeWindow() {
        ((Stage) titleField.getScene().getWindow()).close();
    }
}
