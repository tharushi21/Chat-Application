
module ChatApplication {
    // JavaFX modules required
    requires javafx.controls;
    requires javafx.fxml;
    requires java.desktop;

    // Allow FXML to access controllers
    opens lk.ijse.controller to javafx.fxml;

    // Export main package for main classes
    exports lk.ijse;
}
