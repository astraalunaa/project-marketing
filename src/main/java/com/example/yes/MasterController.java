package com.example.yes;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.input.MouseEvent;

import java.math.BigDecimal;
import java.net.URL;
import java.sql.*;
import java.util.ResourceBundle;

// ✅ FIX: Controller ini sekarang sesuai dengan Master.fxml
// Sebelumnya hanya berisi Label welcomeText yang tidak ada di FXML
public class MasterController implements Initializable {

    // --- FXML fields sesuai fx:id di Master.fxml ---
    @FXML private TableView<ProductRow>            tableProduct;
    @FXML private TableColumn<ProductRow, Integer> colId;
    @FXML private TableColumn<ProductRow, String>  colName;
    @FXML private TableColumn<ProductRow, String>  colCategory;
    @FXML private TableColumn<ProductRow, String>  colPrice;
    @FXML private TableColumn<ProductRow, Integer> colStock;

    @FXML private TextField  txtName;
    @FXML private TextField  txtPrice;
    @FXML private TextField  txtStock;
    @FXML private ComboBox<Category> cbCategory;

    // DAO
    private final CategoryDao categoryDao = new CategoryDao();

    // ID produk / variant yang sedang dipilih
    private Integer selectedVariantId = null;
    private Integer selectedProductId = null;

    // -------------------------------------------------------
    // Inner class: baris tabel gabungan Product + Variant
    // -------------------------------------------------------
    public static class ProductRow {
        private final Integer variantId;
        private final Integer productId;
        private final String  name;
        private final String  category;
        private final String  price;
        private final Integer stock;

        public ProductRow(Integer variantId, Integer productId,
                          String name, String category,
                          String price, Integer stock) {
            this.variantId  = variantId;
            this.productId  = productId;
            this.name       = name;
            this.category   = category;
            this.price      = price;
            this.stock      = stock;
        }

        public Integer getVariantId()  { return variantId; }
        public Integer getProductId()  { return productId; }
        public String  getName()       { return name; }
        public String  getCategory()   { return category; }
        public String  getPrice()      { return price; }
        public Integer getStock()      { return stock; }
        // colId memakai "variantId" lewat PropertyValueFactory
        public Integer getId()         { return variantId; }
    }

    // -------------------------------------------------------
    // initialize dipanggil otomatis setelah FXML di-load
    // -------------------------------------------------------
    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        // ✅ Sambungkan kolom tabel ke property ProductRow
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colCategory.setCellValueFactory(new PropertyValueFactory<>("category"));
        colPrice.setCellValueFactory(new PropertyValueFactory<>("price"));
        colStock.setCellValueFactory(new PropertyValueFactory<>("stock"));

        // ✅ Isi ComboBox kategori
        loadCategories();

        // ✅ Isi tabel produk
        loadData();
    }

    // -------------------------------------------------------
    // Isi ComboBox dengan data dari tabel Categories
    // -------------------------------------------------------
    private void loadCategories() {
        ObservableList<Category> cats =
                FXCollections.observableArrayList(categoryDao.getAll());
        cbCategory.setItems(cats);

        // Tampilkan nama kategori di ComboBox
        cbCategory.setCellFactory(lv -> new ListCell<>() {
            @Override protected void updateItem(Category item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getName());
            }
        });
        cbCategory.setButtonCell(new ListCell<>() {
            @Override protected void updateItem(Category item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getName());
            }
        });
    }

    // -------------------------------------------------------
    // Query JOIN: Products + Product_Variants + Categories
    // -------------------------------------------------------
    private void loadData() {
        ObservableList<ProductRow> list = FXCollections.observableArrayList();

        // ✅ Gunakan koneksi dari JdbcConnection (singleton)
        Connection conn = JdbcConnection.getConnection().orElse(null);
        if (conn == null) {
            showAlert("Error", "Koneksi database gagal.");
            return;
        }

        String sql = """
            SELECT pv.variant_id, p.product_id, p.name AS product_name,
                   c.name AS category_name, pv.price, pv.stock
            FROM "Products" p
            JOIN "Product_Variants" pv ON pv.product_id = p.product_id
            JOIN "Categories" c ON c.category_id = p.category_id
            ORDER BY p.product_id, pv.variant_id
            """;

        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                list.add(new ProductRow(
                        rs.getInt("variant_id"),
                        rs.getInt("product_id"),
                        rs.getString("product_name"),
                        rs.getString("category_name"),
                        rs.getBigDecimal("price").toPlainString(),
                        rs.getInt("stock")
                ));
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("SQL Error", e.getMessage());
        }

        tableProduct.setItems(list);
    }

    // -------------------------------------------------------
    // Tombol Tambah
    // -------------------------------------------------------
    @FXML
    void addProduct(ActionEvent event) {
        if (!validateForm()) return;

        Connection conn = JdbcConnection.getConnection().orElse(null);
        if (conn == null) { showAlert("Error", "Koneksi database gagal."); return; }

        try {
            conn.setAutoCommit(false);

            // 1. Insert ke Products
            String sqlProd = """
                INSERT INTO "Products" (store_id, category_id, name, description)
                VALUES (1, ?, ?, '')
                RETURNING product_id
                """;
            int newProductId;
            try (PreparedStatement ps = conn.prepareStatement(sqlProd)) {
                ps.setInt(1, cbCategory.getValue().getCategoryId());
                ps.setString(2, txtName.getText().trim());
                ResultSet rs = ps.executeQuery();
                rs.next();
                newProductId = rs.getInt("product_id");
            }

            // 2. Insert ke Product_Variants
            String sqlVar = """
                INSERT INTO "Product_Variants" (product_id, variant_label, stock, price)
                VALUES (?, 'Default', ?, ?)
                """;
            try (PreparedStatement ps = conn.prepareStatement(sqlVar)) {
                ps.setInt(1, newProductId);
                ps.setInt(2, Integer.parseInt(txtStock.getText().trim()));
                ps.setBigDecimal(3, new BigDecimal(txtPrice.getText().trim()));
                ps.executeUpdate();
            }

            conn.commit();
            clearForm(null);
            loadData();

        } catch (Exception e) {
            try { conn.rollback(); } catch (SQLException ex) { ex.printStackTrace(); }
            e.printStackTrace();
            showAlert("Error Tambah", e.getMessage());
        } finally {
            try { conn.setAutoCommit(true); } catch (SQLException e) { e.printStackTrace(); }
        }
    }

    // -------------------------------------------------------
    // Tombol Update
    // -------------------------------------------------------
    @FXML
    void editProduct(ActionEvent event) {
        if (selectedVariantId == null || selectedProductId == null) {
            showAlert("Peringatan", "Pilih baris terlebih dahulu.");
            return;
        }
        if (!validateForm()) return;

        Connection conn = JdbcConnection.getConnection().orElse(null);
        if (conn == null) { showAlert("Error", "Koneksi database gagal."); return; }

        try {
            conn.setAutoCommit(false);

            // Update Products
            String sqlProd = """
                UPDATE "Products"
                SET name = ?, category_id = ?
                WHERE product_id = ?
                """;
            try (PreparedStatement ps = conn.prepareStatement(sqlProd)) {
                ps.setString(1, txtName.getText().trim());
                ps.setInt(2, cbCategory.getValue().getCategoryId());
                ps.setInt(3, selectedProductId);
                ps.executeUpdate();
            }

            // Update Product_Variants
            String sqlVar = """
                UPDATE "Product_Variants"
                SET stock = ?, price = ?
                WHERE variant_id = ?
                """;
            try (PreparedStatement ps = conn.prepareStatement(sqlVar)) {
                ps.setInt(1, Integer.parseInt(txtStock.getText().trim()));
                ps.setBigDecimal(2, new BigDecimal(txtPrice.getText().trim()));
                ps.setInt(3, selectedVariantId);
                ps.executeUpdate();
            }

            conn.commit();
            clearForm(null);
            loadData();

        } catch (Exception e) {
            try { conn.rollback(); } catch (SQLException ex) { ex.printStackTrace(); }
            e.printStackTrace();
            showAlert("Error Update", e.getMessage());
        } finally {
            try { conn.setAutoCommit(true); } catch (SQLException e) { e.printStackTrace(); }
        }
    }

    // -------------------------------------------------------
    // Tombol Hapus
    // -------------------------------------------------------
    @FXML
    void deleteProduct(ActionEvent event) {
        if (selectedVariantId == null || selectedProductId == null) {
            showAlert("Peringatan", "Pilih baris terlebih dahulu.");
            return;
        }

        Connection conn = JdbcConnection.getConnection().orElse(null);
        if (conn == null) { showAlert("Error", "Koneksi database gagal."); return; }

        try {
            conn.setAutoCommit(false);

            // Hapus variant dulu (FK constraint)
            try (PreparedStatement ps = conn.prepareStatement(
                    "DELETE FROM \"Product_Variants\" WHERE variant_id = ?")) {
                ps.setInt(1, selectedVariantId);
                ps.executeUpdate();
            }

            // Hapus product jika sudah tidak punya variant lain
            try (PreparedStatement ps = conn.prepareStatement(
                    "DELETE FROM \"Products\" WHERE product_id = ? " +
                            "AND NOT EXISTS (SELECT 1 FROM \"Product_Variants\" WHERE product_id = ?)")) {
                ps.setInt(1, selectedProductId);
                ps.setInt(2, selectedProductId);
                ps.executeUpdate();
            }

            conn.commit();
            clearForm(null);
            loadData();

        } catch (SQLException e) {
            try { conn.rollback(); } catch (SQLException ex) { ex.printStackTrace(); }
            e.printStackTrace();
            showAlert("Error Hapus", e.getMessage());
        } finally {
            try { conn.setAutoCommit(true); } catch (SQLException e) { e.printStackTrace(); }
        }
    }

    // -------------------------------------------------------
    // Tombol Clear
    // -------------------------------------------------------
    @FXML
    void clearForm(ActionEvent event) {
        txtName.clear();
        txtPrice.clear();
        txtStock.clear();
        cbCategory.getSelectionModel().clearSelection();
        selectedVariantId = null;
        selectedProductId = null;
    }

    // -------------------------------------------------------
    // Klik baris tabel → isi form
    // -------------------------------------------------------
    @FXML
    void getSelectedRow(MouseEvent event) {
        ProductRow selected = tableProduct.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        selectedVariantId = selected.getVariantId();
        selectedProductId = selected.getProductId();

        txtName.setText(selected.getName());
        txtPrice.setText(selected.getPrice());
        txtStock.setText(String.valueOf(selected.getStock()));

        // Pilih kategori di ComboBox berdasarkan nama
        cbCategory.getItems().stream()
                .filter(c -> c.getName().equals(selected.getCategory()))
                .findFirst()
                .ifPresent(c -> cbCategory.setValue(c));
    }

    // -------------------------------------------------------
    // Helper: validasi form sebelum insert/update
    // -------------------------------------------------------
    private boolean validateForm() {
        if (txtName.getText().trim().isEmpty()) {
            showAlert("Validasi", "Nama produk tidak boleh kosong.");
            return false;
        }
        if (cbCategory.getValue() == null) {
            showAlert("Validasi", "Pilih kategori terlebih dahulu.");
            return false;
        }
        try {
            new BigDecimal(txtPrice.getText().trim());
        } catch (NumberFormatException e) {
            showAlert("Validasi", "Harga harus berupa angka (contoh: 50000).");
            return false;
        }
        try {
            Integer.parseInt(txtStock.getText().trim());
        } catch (NumberFormatException e) {
            showAlert("Validasi", "Stok harus berupa angka bulat.");
            return false;
        }
        return true;
    }

    private void showAlert(String title, String msg) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}