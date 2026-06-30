package com.example.yes;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ResourceBundle;

public class LoginController implements Initializable {

    @FXML private TextField txtUsername;
    @FXML private PasswordField txtPassword;
    @FXML private Label lblError;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        // Tidak ada inisialisasi khusus untuk halaman login.
    }

    @FXML
    void login(ActionEvent event) {
        lblError.setText("");

        String username = txtUsername.getText() == null ? "" : txtUsername.getText().trim();
        String password = txtPassword.getText() == null ? "" : txtPassword.getText();

        if (username.isEmpty() || password.isEmpty()) {
            lblError.setText("Username dan password wajib diisi.");
            return;
        }

        Connection conn = JdbcConnection.getConnection().orElse(null);
        if (conn == null) {
            lblError.setText("Koneksi database gagal.");
            return;
        }

        // INNER JOIN ke "Stores" memastikan hanya user yang sudah punya toko
        // (penjual) yang bisa login ke dashboard manajemen produk ini.
        // User tanpa toko (mis. customer biasa) otomatis tidak akan muncul di hasil query.
        String sql = """
                SELECT u.user_id, u.username, u.displayname, u.password,
                       s.store_id, s.name AS store_name
                FROM "Users" u
                JOIN "Stores" s ON s.user_id = u.user_id
                WHERE u.username = ?
                """;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    // Sengaja pakai pesan generik (tidak membedakan "user tidak ada"
                    // vs "user ada tapi tidak punya toko") supaya tidak membocorkan
                    // informasi akun ke pihak yang mencoba login.
                    lblError.setText("Username/password salah, atau akun ini tidak memiliki toko terdaftar.");
                    return;
                }

                String storedPassword = rs.getString("password");

                // CATATAN PRODUKSI:
                // Data contoh di database.sql menyimpan string hash semu (placeholder),
                // jadi di sini password dicocokkan apa adanya untuk keperluan demo.
                // Pada implementasi nyata, ganti baris pengecekan di bawah dengan
                // verifikasi hash, misalnya menggunakan jBCrypt:
                //     if (!BCrypt.checkpw(password, storedPassword)) { ... }
                if (!password.equals(storedPassword)) {
                    lblError.setText("Username/password salah, atau akun ini tidak memiliki toko terdaftar.");
                    return;
                }

                AppSession session = AppSession.getInstance();
                session.setUserId(rs.getInt("user_id"));
                session.setUsername(rs.getString("username"));
                session.setDisplayName(rs.getString("displayname"));
                session.setStoreId(rs.getInt("store_id"));
                session.setStoreName(rs.getString("store_name"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
            lblError.setText("Terjadi kesalahan database: " + e.getMessage());
            return;
        }

        openMaster(event);
    }

    private void openMaster(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("Master.fxml"));
            Parent root = loader.load();

            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.setTitle("Marketing Dashboard - Manajemen Produk");
            stage.setScene(new Scene(root));
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
            showAlert("Error Navigasi", "Gagal membuka halaman dashboard.");
        }
    }

    private void showAlert(String title, String msg) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}
