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

        // Menggunakan LEFT JOIN agar user yang tidak memiliki toko (seperti pelanggan biasa)
        // tetap bisa ditemukan di database saat login. Ditambahkan pemanggilan u.role_id
        String sql = """
                SELECT u.user_id, u.role_id, u.username, u.displayname, u.password,
                       s.store_id, s.name AS store_name
                FROM "Users" u
                LEFT JOIN "Stores" s ON s.user_id = u.user_id
                WHERE u.username = ?
                """;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    lblError.setText("Username/password salah.");
                    return;
                }

                String storedPassword = rs.getString("password");
                int roleId = rs.getInt("role_id");

                // Pengecekan password biasa (karena di database menggunakan teks biasa "admin123" / "carl123")
                if (!password.equals(storedPassword)) {
                    lblError.setText("Username/password salah.");
                    return;
                }

                // Set session umum
                AppSession session = AppSession.getInstance();
                session.setUserId(rs.getInt("user_id"));
                session.setUsername(rs.getString("username"));
                session.setDisplayName(rs.getString("displayname"));

                // Routing berdasarkan Role
                if (roleId == 1) { // 1 = Admin
                    int storeId = rs.getInt("store_id");
                    if (rs.wasNull()) {
                        lblError.setText("Akun Admin ini belum memiliki toko.");
                        return;
                    }
                    session.setStoreId(storeId);
                    session.setStoreName(rs.getString("store_name"));
                    openMaster(event); // Buka Dashboard Admin

                } else if (roleId == 3) { // 3 = User / Pelanggan
                    // Pelanggan tidak membutuhkan data session toko, langsung ke halaman belanja
                    openCustomerDashboard(event); // Buka Dashboard Pelanggan

                } else {
                    lblError.setText("Role tidak memiliki akses sistem.");
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            lblError.setText("Terjadi kesalahan database: " + e.getMessage());
        }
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
            showAlert("Error Navigasi", "Gagal membuka halaman dashboard Admin.");
        }
    }

    private void openCustomerDashboard(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("CustomerDashboard.fxml"));
            Parent root = loader.load();

            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.setTitle("Dashboard Pelanggan - Katalog Produk");
            stage.setScene(new Scene(root));
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
            showAlert("Error Navigasi", "Gagal membuka halaman dashboard Pelanggan.\nPastikan CustomerDashboard.fxml sudah ada.");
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