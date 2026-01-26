module com.pos {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.desktop; // for javax.print
    requires java.logging;

    requires com.fasterxml.jackson.databind;
    requires com.fasterxml.jackson.core;
    requires com.opencsv;

    opens com.pos to javafx.fxml;
    opens com.pos.model to com.fasterxml.jackson.databind, com.opencsv;

    exports com.pos;
    exports com.pos.model;
    exports com.pos.service;
    exports com.pos.util;
}
