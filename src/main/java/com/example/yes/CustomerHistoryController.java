package com.example.yes;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.net.URL;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ResourceBundle;

public class CustomerHistoryController implements Initializable {

    @FXML private TextField txtSearchUser;
    @FXML private Label transactionText;
    @FXML private TableView<TransactionHistory> tableHistory;
    @FXML private TableColumn<TransactionHistory, Integer> colOrderId;
    @FXML private TableColumn<TransactionHistory, String> colUsername;
    @FXML private TableColumn<TransactionHistory, String> colProduct;
    @FXML private TableColumn<TransactionHistory, Integer> colQty;
    @FXML private TableColumn<TransactionHistory, String> colTotalPrice;
    @FXML private TableColumn<TransactionHistory, String> colStatus;
    @FXML private TableColumn<TransactionHistory, LocalDateTime> colDate;

    private Connection conn;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        // Ambil koneksi database dari JdbcConnection
        conn = JdbcConnection.getConnection().orElse(null);

        // Hubungkan kolom tabel dengan atribut di TransactionHistory.java
        colOrderId.setCellValueFactory(new PropertyValueFactory<>("orderId"));
        colUsername.setCellValueFactory(new PropertyValueFactory<>("username"));
        colProduct.setCellValueFactory(new PropertyValueFactory<>("productName"));
        colQty.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        colTotalPrice.setCellValueFactory(new PropertyValueFactory<>("totalPrice"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        colDate.setCellValueFactory(new PropertyValueFactory<>("orderDate"));

        // Muat data awal saat halaman dibuka
        loadTransactionHistory("");

        // Hitung jumlah transaksi
        countTransaction();
    }

    @FXML
    void handleSearch(ActionEvent event) {
        String keyword = txtSearchUser.getText().trim();
        loadTransactionHistory(keyword);
    }

    private void countTransaction() {
        if (conn == null) {
            showAlert("Error", "Koneksi database tidak tersedia.");
            return;
        }

        String sql = """
                SELECT COUNT(order_id) as order_count FROM public.\"Orders\";
                """;

        int totalTransactions = 0;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    totalTransactions = rs.getInt("order_count");
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("SQL Error", e.getMessage());
        }

        transactionText.setText("Total Transaksi: " + totalTransactions);
    }

    private void loadTransactionHistory(String keyword) {
        ObservableList<TransactionHistory> list = FXCollections.observableArrayList();

        if (conn == null) {
            showAlert("Error", "Koneksi database tidak tersedia.");
            return;
        }

        // Query SQL yang aman untuk struktur tabel PostgreSQL Anda
        String sql = "SELECT o.order_id, u.displayname AS username, (p.name || ' (' || pd.variant_label || ')') AS product_name, " +
                "od.quantity, (od.quantity * od.price) AS total_price, " +
                "s.name AS status_name, o.order_date AS order_date " +
                "FROM public.\"Orders\" o " +
                "JOIN public.\"Status\" s ON o.status_id = s.status_id " +
                "JOIN public.\"Users\" u ON o.user_id = u.user_id " +
                "JOIN public.\"Order_Details\" od ON o.order_id = od.order_id " +
                "JOIN public.\"Product_Variants\" pd ON od.variant_id = pd.variant_id " +
                "JOIN public.\"Products\" p ON pd.product_id = p.product_id ";

        if (!keyword.isEmpty()) {
            sql += " WHERE u.username ILIKE ? OR p.name ILIKE ? ";
        }
        sql += " ORDER BY o.order_date DESC;";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            if (!keyword.isEmpty()) {
                ps.setString(1, "%" + keyword + "%");
                ps.setString(2, "%" + keyword + "%");
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new TransactionHistory(
                            rs.getInt("order_id"),
                            rs.getString("username"),
                            rs.getString("product_name"),
                            rs.getInt("quantity"),
                            rs.getString("total_price"),
                            //rs.getBigDecimal("total_price").toPlainString(),
                            rs.getString("status_name"),
                            rs.getTimestamp("order_date").toLocalDateTime()
                    ));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("SQL Error", e.getMessage());
        }

        tableHistory.setItems(list);
    }

    private void showAlert(String title, String msg) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}