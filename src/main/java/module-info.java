module com.example.yes {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;

    // ✅ FIX: Buka package ke javafx.fxml agar @FXML injection bisa bekerja
    opens com.example.yes to javafx.fxml;
    exports com.example.yes;
}