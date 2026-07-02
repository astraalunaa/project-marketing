package com.example.yes;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URL;
import java.sql.*;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.ResourceBundle;

public class CustomerDashboardController implements Initializable {

    // --- Tab Belanja ---
    @FXML private FlowPane flowShop;

    // --- Tab Pesanan Saya ---
    @FXML private TableView<OrderRow> tableMyOrders;
    @FXML private TableColumn<OrderRow, Integer> colOrderId;
    @FXML private TableColumn<OrderRow, String> colOrderDate, colOrderProduct, colOrderVariant, colOrderStatus;

    // Baris Tabel Katalog
    public static class ShopRow {
        private final Integer variantId;
        private final String storeName, product, variant, price;
        private final Integer stock;

        public ShopRow(Integer variantId, String storeName, String product, String variant, Integer stock, String price) {
            this.variantId = variantId; this.storeName = storeName;
            this.product = product; this.variant = variant;
            this.stock = stock; this.price = price;
        }
        public Integer getVariantId() { return variantId; }
        public String getStoreName() { return storeName; }
        public String getProduct() { return product; }
        public String getVariant() { return variant; }
        public Integer getStock() { return stock; }
        public String getPrice() { return price; }
    }

    // Baris Tabel Riwayat Order
    public static class OrderRow {
        private final Integer orderId, variantId;
        private final String date, product, variant, status;

        public OrderRow(Integer orderId, Integer variantId, String date, String product, String variant, String status) {
            this.orderId = orderId; this.variantId = variantId;
            this.date = date; this.product = product;
            this.variant = variant; this.status = status;
        }
        public Integer getOrderId() { return orderId; }
        public Integer getVariantId() { return variantId; }
        public String getDate() { return date; }
        public String getProduct() { return product; }
        public String getVariant() { return variant; }
        public String getStatus() { return status; }
    }

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        // Ikat kolom tabel Riwayat Order
        colOrderId.setCellValueFactory(new PropertyValueFactory<>("orderId"));
        colOrderDate.setCellValueFactory(new PropertyValueFactory<>("date"));
        colOrderProduct.setCellValueFactory(new PropertyValueFactory<>("product"));
        colOrderVariant.setCellValueFactory(new PropertyValueFactory<>("variant"));
        colOrderStatus.setCellValueFactory(new PropertyValueFactory<>("status"));

        loadShopData();
        loadMyOrdersData();
    }

    // Muat data untuk Tab Katalog (versi card ala Shopee)
    private void loadShopData() {
        flowShop.getChildren().clear();
        String sql = """
            SELECT pv.variant_id, s.name as store_name, p.name as product_name, pv.variant_label, pv.stock, pv.price 
            FROM "Product_Variants" pv
            JOIN "Products" p ON p.product_id = pv.product_id
            JOIN "Stores" s ON s.store_id = p.store_id
            WHERE pv.stock > 0
            ORDER BY s.name, p.name
            """;
        Connection conn = JdbcConnection.getConnection().orElse(null);
        if (conn == null) { System.out.println("Koneksi database gagal!"); return; }

        // PENTING: jangan bungkus 'conn' di try-with-resources di sini —
        // conn adalah singleton yang dipakai bareng method lain, kalau
        // ikut ditutup di sini, method lain yang masih jalan akan error
        // "This connection has been closed".
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                ShopRow row = new ShopRow(rs.getInt("variant_id"), rs.getString("store_name"),
                        rs.getString("product_name"), rs.getString("variant_label"),
                        rs.getInt("stock"), rs.getBigDecimal("price").toPlainString());
                flowShop.getChildren().add(buildProductCard(row));
            }
        } catch (SQLException e) { e.printStackTrace(); }
    }

    // Bangun 1 card produk (dipanggil berulang untuk setiap baris hasil query)
    private Node buildProductCard(ShopRow row) {
        VBox card = new VBox(6);
        card.setPrefWidth(220);
        card.setStyle("-fx-background-color: white; -fx-background-radius: 10; -fx-padding: 14;" +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.12), 8, 0, 0, 2);");

        Label lblStore = new Label(row.getStoreName());
        lblStore.setStyle("-fx-text-fill: #888888; -fx-font-size: 11px;");

        Label lblProduct = new Label(row.getProduct());
        lblProduct.setWrapText(true);
        lblProduct.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");

        Label lblVariant = new Label(row.getVariant());
        lblVariant.setStyle("-fx-text-fill: #555555; -fx-font-size: 12px;");

        Label lblPrice = new Label(formatRupiah(row.getPrice()));
        lblPrice.setStyle("-fx-text-fill: #ee4d2d; -fx-font-weight: bold; -fx-font-size: 15px;");

        int stock = row.getStock() == null ? 0 : row.getStock();
        Label lblStock = new Label(stock > 0 ? "Stok: " + stock : "Stok habis");
        lblStock.setStyle(stock > 0 ? "-fx-text-fill: #2ecc71; -fx-font-size: 11px;"
                : "-fx-text-fill: #e74c3c; -fx-font-size: 11px;");

        Button btnBuy = new Button(stock > 0 ? "Beli Sekarang" : "Stok Habis");
        btnBuy.setMaxWidth(Double.MAX_VALUE);
        btnBuy.setDisable(stock <= 0);
        btnBuy.setStyle("-fx-background-color: #ee4d2d; -fx-text-fill: white; -fx-font-weight: bold;" +
                "-fx-background-radius: 6; -fx-padding: 8 0;");
        btnBuy.setOnAction(e -> buyProduct(row));

        card.getChildren().addAll(lblStore, lblProduct, lblVariant, lblPrice, lblStock, btnBuy);
        return card;
    }

    private String formatRupiah(String rawPrice) {
        try {
            BigDecimal value = new BigDecimal(rawPrice);
            NumberFormat nf = NumberFormat.getInstance(new Locale("in", "ID"));
            nf.setMaximumFractionDigits(0);
            return "Rp " + nf.format(value);
        } catch (Exception e) {
            return "Rp " + rawPrice;
        }
    }

    // Muat data untuk Tab Riwayat Order (Hanya milik User yang sedang login)
    @FXML
    private void loadMyOrdersData() {
        ObservableList<OrderRow> list = FXCollections.observableArrayList();
        String sql = """
            SELECT o.order_id, od.variant_id, o.order_date, p.name as product_name, pv.variant_label, s.name as status
            FROM "Orders" o
            JOIN "Order_Details" od ON o.order_id = od.order_id
            JOIN "Product_Variants" pv ON od.variant_id = pv.variant_id
            JOIN "Products" p ON p.product_id = pv.product_id
            JOIN "Status" s ON s.status_id = o.status_id
            WHERE o.user_id = ?
            ORDER BY o.order_id DESC
            """;
        Connection conn = JdbcConnection.getConnection().orElse(null);
        if (conn == null) { System.out.println("Koneksi database gagal!"); return; }

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, AppSession.getInstance().getUserId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new OrderRow(rs.getInt("order_id"), rs.getInt("variant_id"),
                            rs.getTimestamp("order_date").toString(), rs.getString("product_name"),
                            rs.getString("variant_label"), rs.getString("status")));
                }
            }
            tableMyOrders.setItems(list);
        } catch (SQLException e) { e.printStackTrace(); }
    }

    // Aksi tombol "Beli Sekarang" pada card (dipanggil dari buildProductCard)
    private void buyProduct(ShopRow row) {
        if (row == null) return;
        if (row.getStock() == null || row.getStock() <= 0) { showAlert("Stok habis."); return; }

        Connection conn = JdbcConnection.getConnection().orElse(null);
        if (conn == null) { showAlert("Koneksi database gagal!"); return; }

        try {
            conn.setAutoCommit(false);
            int orderId = OrderService.placeOrder(conn, AppSession.getInstance().getUserId(),
                    row.getVariantId(), new BigDecimal(row.getPrice()));
            conn.commit();
            showAlert("Berhasil memesan: " + row.getProduct() + " (" + row.getVariant() + ")\nOrder #" + orderId);
            loadShopData();
            loadMyOrdersData();
        } catch (SQLException ex) {
            try { conn.rollback(); } catch (SQLException ignored) {}
            showAlert("Gagal memesan: " + ex.getMessage());
            ex.printStackTrace();
        } finally {
            try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
        }
    }

    // Aksi tombol "Hapus / Batalkan Pesanan"
    @FXML
    void cancelOrder(ActionEvent event) {
        OrderRow selected = tableMyOrders.getSelectionModel().getSelectedItem();
        if (selected == null) { showAlert("Pilih pesanan yang ingin dihapus dari tabel."); return; }

        // Kita hanya mengizinkan penghapusan pesanan yang masih 'Pending'
        if (!selected.getStatus().equalsIgnoreCase("Pending")) {
            showAlert("Hanya pesanan berstatus 'Pending' yang bisa dihapus.");
            return;
        }

        Connection conn = JdbcConnection.getConnection().orElse(null);
        if (conn == null) { showAlert("Koneksi database gagal!"); return; }

        try {
            conn.setAutoCommit(false);

            // 1. Kembalikan Stok Barang (+1)
            String sqlStock = "UPDATE \"Product_Variants\" SET stock = stock + 1 WHERE variant_id = ?";
            try (PreparedStatement ps = conn.prepareStatement(sqlStock)) {
                ps.setInt(1, selected.getVariantId());
                ps.executeUpdate();
            }

            // 2. Hapus dari Order Details
            String sqlDelDetail = "DELETE FROM \"Order_Details\" WHERE order_id = ?";
            try (PreparedStatement ps = conn.prepareStatement(sqlDelDetail)) {
                ps.setInt(1, selected.getOrderId());
                ps.executeUpdate();
            }

            // 3. Hapus dari Orders
            String sqlDelOrder = "DELETE FROM \"Orders\" WHERE order_id = ?";
            try (PreparedStatement ps = conn.prepareStatement(sqlDelOrder)) {
                ps.setInt(1, selected.getOrderId());
                ps.executeUpdate();
            }

            conn.commit();
            showAlert("Pesanan berhasil dihapus dan stok telah dikembalikan.");
            loadShopData();
            loadMyOrdersData();
        } catch (SQLException e) {
            try { conn.rollback(); } catch (SQLException ignored) {}
            showAlert("Gagal membatalkan pesanan: " + e.getMessage());
            e.printStackTrace();
        } finally {
            try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
        }
    }

    @FXML
    void logout(ActionEvent event) {
        AppSession.getInstance().clear();
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("Login.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.setTitle("Marketing Dashboard - Login");
            stage.setScene(new Scene(root));
            stage.show();
        } catch (IOException e) { e.printStackTrace(); }
    }


    private void showAlert(String msg) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}