package com.pos;

import com.pos.controller.MainController;
import com.pos.service.DataService;
import com.pos.service.PrintService;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class App extends Application {

    private static Scene scene;
    private DataService dataService;
    private PrintService printService;

    @Override
    public void start(Stage stage) throws IOException {
        // Initialize services
        dataService = new DataService();
        printService = new PrintService(dataService.getSettings());

        FXMLLoader loader = new FXMLLoader(App.class.getResource("/com/pos/view/main_layout.fxml"));

        // Use a controller factory if we wanted to pass dependencies via constructor,
        // but for simplicity with FXML we will get the controller after load and set dependencies.
        Parent root = loader.load();

        MainController controller = loader.getController();
        controller.setServices(dataService, printService);
        controller.setHostServices(getHostServices()); // Useful for opening browsers/files

        scene = new Scene(root, 1280, 800);

        // Add CSS
        scene.getStylesheets().add(App.class.getResource("/com/pos/view/styles.css").toExternalForm());

        stage.setTitle("POS System - Java Edition");
        stage.setScene(scene);
        stage.setMaximized(true);
        stage.setOnCloseRequest(event -> {
            // Perform any cleanup
            dataService.saveSettings();
        });
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}
