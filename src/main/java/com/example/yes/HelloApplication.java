package com.example.yes;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

// ✅ FIX: File ini adalah entry point JavaFX yang benar
// Sebelumnya file ini berisi isi MasterController (salah class, salah package)
public class HelloApplication extends Application {

    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(
                HelloApplication.class.getResource("Master.fxml")
        );
        Scene scene = new Scene(fxmlLoader.load());
        stage.setTitle("Marketing Dashboard - Manajemen Produk");
        stage.setScene(scene);
        stage.show();
    }
}