module com.example.yes {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;

    opens com.example.yes to javafx.fxml;
    exports com.example.yes;
}