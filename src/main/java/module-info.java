module com.pos {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.desktop;
    requires java.logging;
    requires java.sql; // REQUIRED for CSV Date handling
    requires com.fasterxml.jackson.databind;
    requires com.fasterxml.jackson.core;
    requires com.opencsv;
    requires com.github.librepdf.openpdf;

    opens com.pos to javafx.fxml;
    opens com.pos.controller to javafx.fxml;
    opens com.pos.model to com.fasterxml.jackson.databind, com.opencsv;

    exports com.pos;
    exports com.pos.model;
    exports com.pos.service;
    exports com.pos.util;
    exports com.pos.controller;
}
