package com.pos;

import com.pos.service.DataService;
import com.pos.service.PrintService;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

public class App extends Application {

    private DataService dataService;
    private PrintService printService;

    @Override
    public void start(Stage stage) {
        // Initialize Services
        dataService = new DataService();
        printService = new PrintService(dataService.loadSettings());

        // Placeholder UI
        String javaVersion = System.getProperty("java.version");
        String javafxVersion = System.getProperty("javafx.version");
        Label l = new Label("Hello, JavaFX " + javafxVersion + ", running on Java " + javaVersion + ".");
        Scene scene = new Scene(new StackPane(l), 640, 480);
        stage.setScene(scene);
        stage.setTitle("POS System");
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}
