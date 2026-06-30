package com.example.yes;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.*;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;
import java.math.BigDecimal;
import java.io.IOException;
import java.net.URL;
import java.sql.*;
import java.util.ResourceBundle;

// Controller untuk Master.fxml.
// Sekarang hanya menampilkan produk milik toko yang sedang login (lihat AppSession),
// dan form di sebelah kanan dipecah menjadi dua bagian: data Produk dan data Variant,
// karena satu produk bisa punya banyak variant.
public class MasterController implements Initializable {

    // --- FXML fields sesuai fx:id di Master.fxml ---
    @FXML private Label lblStoreName;

    @FXML private TableView<ProductRow>            tableProduct;
    @FXML private TableColumn<ProductRow, Integer> colId;
    @FXML private TableColumn<ProductRow, String>  colName;
    @FXML private TableColumn<ProductRow, String>  colCategory;
    @FXML private TableColumn<ProductRow, String>  colPrice;
    @FXML private TableColumn<ProductRow, Integer> colStock;

    @FXML private TableView<VariantRow>            tableVariant;
    @FXML private TableColumn<VariantRow, String>  colVarLabel;
    @FXML private TableColumn<VariantRow, Integer> colVarStock;
    @FXML private TableColumn<VariantRow, String>  colVarPrice;

    @FXML private TextField  txtName;
    @FXML private ComboBox<Category> cbCategory;

    @FXML private TextField  txtVariantLabel;
    @FXML private TextField  txtPrice;
    @FXML private TextField  txtStock;

    // DAO
    private final CategoryDao categoryDao = new CategoryDao();

    // ID produk / variant yang sedang dipilih
    private Integer selectedVariantId = null;
    private Integer selectedProductId = null;

    // ----------------------------------------------------------------
    // Inner classes: baris tabel
    // ----------------------------------------------------------------

    // Baris tabel utama: satu baris = satu Produk (bukan per-variant).
    // "price" menampilkan harga variant utama (is_primary, atau variant pertama jika
    // tidak ada yang ditandai utama), "stock" menampilkan total stok dari SEMUA variant.
    public static class ProductRow {
        private final Integer productId;
        private final String  name;
        private final String  category;
        private final String  price;
        private final Integer stock;

        public ProductRow(Integer productId, String name, String category,
                           String price, Integer stock) {
            this.productId = productId;
            this.name      = name;
            this.category  = category;
            this.price     = price;
            this.stock     = stock;
        }

        public Integer getProductId() { return productId; }
        public String  getName()      { return name; }
        public String  getCategory()  { return category; }
        public String  getPrice()     { return price; }
        public Integer getStock()     { return stock; }
        // colId memakai "productId" lewat PropertyValueFactory
        public Integer getId()        { return productId; }
    }

    // Baris sub-tabel variant: hanya data milik satu produk
    public static class VariantRow {
        private final Integer variantId;
        private final String  label;
        private final Integer stock;
        private final String  price;

        public VariantRow(Integer variantId, String label, Integer stock, String price) {
            this.variantId = variantId;
            this.label     = label;
            this.stock     = stock;
            this.price     = price;
        }

        public Integer getVariantId() { return variantId; }
        public String  getLabel()     { return label; }
        public Integer getStock()     { return stock; }
        public String  getPrice()     { return price; }
    }

    // ----------------------------------------------------------------
    // initialize dipanggil otomatis setelah FXML di-load
    // ----------------------------------------------------------------

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        // Sambungkan kolom tabel produk ke property ProductRow
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colCategory.setCellValueFactory(new PropertyValueFactory<>("category"));
        colPrice.setCellValueFactory(new PropertyValueFactory<>("price"));
        colStock.setCellValueFactory(new PropertyValueFactory<>("stock"));

        // Sambungkan kolom sub-tabel variant ke property VariantRow
        colVarLabel.setCellValueFactory(new PropertyValueFactory<>("label"));
        colVarStock.setCellValueFactory(new PropertyValueFactory<>("stock"));
        colVarPrice.setCellValueFactory(new PropertyValueFactory<>("price"));

        // Jaga-jaga bila Master.fxml ter-load tanpa melalui Login.fxml
        if (!AppSession.getInstance().isLoggedIn()) {
            showAlert("Sesi Tidak Valid", "Tidak ada sesi toko yang aktif. Silakan login kembali melalui halaman Login.");
        }

        String storeName = AppSession.getInstance().getStoreName();
        lblStoreName.setText("Toko: " + (storeName != null ? storeName : "-"));

        // Isi ComboBox kategori
        loadCategories();

        // Isi tabel produk (hanya milik toko yang sedang login)
        loadData();
    }

    // Isi ComboBox dengan data dari tabel Categories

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

    // Satu baris per Produk. Harga yang ditampilkan = harga variant utama
    // (is_primary = true; kalau tidak ada, fallback ke variant dengan id terkecil).
    // Stok yang ditampilkan = total stok dari SELURUH variant produk tsb.

    private void loadData() {
        ObservableList<ProductRow> list = FXCollections.observableArrayList();

        Connection conn = JdbcConnection.getConnection().orElse(null);
        if (conn == null) {
            showAlert("Error", "Koneksi database gagal.");
            return;
        }

        String sql = """
            SELECT
                p.product_id,
                p.name AS product_name,
                c.name AS category_name,
                (
                    SELECT pv.price
                    FROM "Product_Variants" pv
                    WHERE pv.product_id = p.product_id
                    ORDER BY pv.is_primary DESC, pv.variant_id ASC
                    LIMIT 1
                ) AS rep_price,
                (
                    SELECT COALESCE(SUM(pv2.stock), 0)
                    FROM "Product_Variants" pv2
                    WHERE pv2.product_id = p.product_id
                ) AS total_stock
            FROM "Products" p
            JOIN "Categories" c ON c.category_id = p.category_id
            WHERE p.store_id = ?
            ORDER BY p.product_id
            """;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, AppSession.getInstance().getStoreId());

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BigDecimal repPrice = rs.getBigDecimal("rep_price");
                    list.add(new ProductRow(
                            rs.getInt("product_id"),
                            rs.getString("product_name"),
                            rs.getString("category_name"),
                            repPrice != null ? repPrice.toPlainString() : "-",
                            rs.getInt("total_stock")
                    ));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("SQL Error", e.getMessage());
        }

        tableProduct.setItems(list);
    }

    // Isi sub-tabel variant untuk satu produk

    private void loadVariantsForProduct(Integer productId) {
        ObservableList<VariantRow> list = FXCollections.observableArrayList();

        if (productId == null) {
            tableVariant.setItems(list);
            return;
        }

        Connection conn = JdbcConnection.getConnection().orElse(null);
        if (conn == null) {
            showAlert("Error", "Koneksi database gagal.");
            return;
        }

        String sql = """
            SELECT variant_id, variant_label, stock, price
            FROM "Product_Variants"
            WHERE product_id = ?
            ORDER BY is_primary DESC, variant_id ASC
            """;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new VariantRow(
                            rs.getInt("variant_id"),
                            rs.getString("variant_label"),
                            rs.getInt("stock"),
                            rs.getBigDecimal("price").toPlainString()
                    ));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("SQL Error", e.getMessage());
        }

        tableVariant.setItems(list);
    }

    // Setelah loadData()/loadVariantsForProduct() dipanggil, daftar item di tabel diganti
    // total sehingga baris yang sebelumnya ter-pilih jadi tidak ter-sorot lagi walau
    // datanya sebenarnya sudah berhasil diperbarui. Helper ini menyorot ulang baris
    // produk (dan variant, bila ada) yang sedang aktif supaya perubahan terlihat jelas.
    private void reselectCurrentRows() {
        if (selectedProductId != null) {
            for (ProductRow row : tableProduct.getItems()) {
                if (row.getProductId().equals(selectedProductId)) {
                    tableProduct.getSelectionModel().select(row);
                    break;
                }
            }
        }
        if (selectedVariantId != null) {
            for (VariantRow vr : tableVariant.getItems()) {
                if (vr.getVariantId().equals(selectedVariantId)) {
                    tableVariant.getSelectionModel().select(vr);
                    break;
                }
            }
        }
    }

    // ----------------------------------------------------------------
    // Aksi PRODUK
    // ----------------------------------------------------------------

    // Tombol "Tambah Produk": membuat Product baru + 1 variant pertamanya sekaligus
    @FXML
    void addProduct(ActionEvent event) {
        if (!validateProductFields() || !validateVariantFields()) return;

        Connection conn = JdbcConnection.getConnection().orElse(null);
        if (conn == null) { showAlert("Error", "Koneksi database gagal."); return; }

        try {
            conn.setAutoCommit(false);

            // 1. Insert ke Products, milik toko yang sedang login
            String sqlProd = """
                INSERT INTO "Products" (store_id, category_id, name, description)
                VALUES (?, ?, ?, '')
                RETURNING product_id
                """;
            int newProductId;
            try (PreparedStatement ps = conn.prepareStatement(sqlProd)) {
                ps.setInt(1, AppSession.getInstance().getStoreId());
                ps.setInt(2, cbCategory.getValue().getCategoryId());
                ps.setString(3, txtName.getText().trim());
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    newProductId = rs.getInt("product_id");
                }
            }

            // 2. Insert variant pertama menggunakan label yang diisi user
            String sqlVar = """
                INSERT INTO "Product_Variants" (product_id, variant_label, stock, price, is_primary)
                VALUES (?, ?, ?, ?, true)
                """;
            try (PreparedStatement ps = conn.prepareStatement(sqlVar)) {
                ps.setInt(1, newProductId);
                ps.setString(2, txtVariantLabel.getText().trim());
                ps.setInt(3, Integer.parseInt(txtStock.getText().trim()));
                ps.setBigDecimal(4, new BigDecimal(txtPrice.getText().trim()));
                ps.executeUpdate();
            }

            conn.commit();
            clearForm(null);
            loadData();

            // Sorot baris produk yang baru saja dibuat, sebagai konfirmasi visual
            for (ProductRow row : tableProduct.getItems()) {
                if (row.getProductId().equals(newProductId)) {
                    tableProduct.getSelectionModel().select(row);
                    tableProduct.scrollTo(row);
                    break;
                }
            }

        } catch (Exception e) {
            try { conn.rollback(); } catch (SQLException ex) { ex.printStackTrace(); }
            e.printStackTrace();
            showAlert("Error Tambah", e.getMessage());
        } finally {
            try { conn.setAutoCommit(true); } catch (SQLException e) { e.printStackTrace(); }
        }
    }

    // Tombol "Update Produk": hanya mengubah data tingkat Produk (nama & kategori)
    @FXML
    void editProduct(ActionEvent event) {
        if (selectedProductId == null) {
            showAlert("Peringatan", "Pilih produk terlebih dahulu.");
            return;
        }
        if (!validateProductFields()) return;

        Connection conn = JdbcConnection.getConnection().orElse(null);
        if (conn == null) { showAlert("Error", "Koneksi database gagal."); return; }

        // store_id ikut dicek di WHERE supaya tidak mungkin mengedit produk toko lain
        String sql = """
            UPDATE "Products"
            SET name = ?, category_id = ?
            WHERE product_id = ? AND store_id = ?
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, txtName.getText().trim());
            ps.setInt(2, cbCategory.getValue().getCategoryId());
            ps.setInt(3, selectedProductId);
            ps.setInt(4, AppSession.getInstance().getStoreId());

            int rows = ps.executeUpdate();
            if (rows == 0) {
                showAlert("Update Gagal", "Produk tidak ditemukan atau bukan milik toko ini, tidak ada yang diperbarui.");
                return;
            }

            loadData();
            loadVariantsForProduct(selectedProductId);
            reselectCurrentRows();

        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error Update", e.getMessage());
        }
    }

    // Tombol "Hapus Produk": menghapus seluruh produk beserta semua variant-nya
    @FXML
    void deleteProduct(ActionEvent event) {
        if (selectedProductId == null) {
            showAlert("Peringatan", "Pilih produk terlebih dahulu.");
            return;
        }

        Connection conn = JdbcConnection.getConnection().orElse(null);
        if (conn == null) { showAlert("Error", "Koneksi database gagal."); return; }

        try {
            conn.setAutoCommit(false);

            // Hapus semua variant dulu (FK constraint)
            try (PreparedStatement ps = conn.prepareStatement(
                    "DELETE FROM \"Product_Variants\" WHERE product_id = ?")) {
                ps.setInt(1, selectedProductId);
                ps.executeUpdate();
            }

            // Hapus product-nya, dibatasi store_id agar tidak bisa menghapus produk toko lain
            int rows;
            try (PreparedStatement ps = conn.prepareStatement(
                    "DELETE FROM \"Products\" WHERE product_id = ? AND store_id = ?")) {
                ps.setInt(1, selectedProductId);
                ps.setInt(2, AppSession.getInstance().getStoreId());
                rows = ps.executeUpdate();
            }

            conn.commit();

            if (rows == 0) {
                showAlert("Hapus Gagal", "Produk tidak ditemukan atau bukan milik toko ini.");
            }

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

    // ----------------------------------------------------------------
    // Aksi VARIANT
    // ----------------------------------------------------------------

    // Tombol "Tambah" (variant): menambah variant baru ke produk yang sedang dipilih
    @FXML
    void addVariant(ActionEvent event) {
        if (selectedProductId == null) {
            showAlert("Peringatan", "Pilih produk di tabel kiri terlebih dahulu sebelum menambah variant.");
            return;
        }
        if (!validateVariantFields()) return;

        Connection conn = JdbcConnection.getConnection().orElse(null);
        if (conn == null) { showAlert("Error", "Koneksi database gagal."); return; }

        String sql = """
            INSERT INTO "Product_Variants" (product_id, variant_label, stock, price)
            SELECT ?, ?, ?, ?
            WHERE EXISTS (
                SELECT 1 FROM "Products" WHERE product_id = ? AND store_id = ?
            )
            RETURNING variant_id
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, selectedProductId);
            ps.setString(2, txtVariantLabel.getText().trim());
            ps.setInt(3, Integer.parseInt(txtStock.getText().trim()));
            ps.setBigDecimal(4, new BigDecimal(txtPrice.getText().trim()));
            ps.setInt(5, selectedProductId);
            ps.setInt(6, AppSession.getInstance().getStoreId());

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    showAlert("Tambah Variant Gagal", "Produk tidak ditemukan atau bukan milik toko ini.");
                    return;
                }
                // Tandai variant baru ini sebagai yang aktif, supaya setelah refresh
                // sub-tabel di bawah, baris yang baru dibuat langsung tersorot.
                selectedVariantId = rs.getInt("variant_id");
            }

            loadData();
            loadVariantsForProduct(selectedProductId);
            reselectCurrentRows();

        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error Tambah Variant", e.getMessage());
        }
    }

    // Tombol "Update" (variant): mengubah label/harga/stok variant yang sedang dipilih
    @FXML
    void updateVariant(ActionEvent event) {
        if (selectedVariantId == null) {
            showAlert("Peringatan", "Pilih variant terlebih dahulu (klik baris di sub-tabel variant).");
            return;
        }
        if (!validateVariantFields()) return;

        Connection conn = JdbcConnection.getConnection().orElse(null);
        if (conn == null) { showAlert("Error", "Koneksi database gagal."); return; }

        String sql = """
            UPDATE "Product_Variants" pv
            SET variant_label = ?, stock = ?, price = ?
            WHERE pv.variant_id = ?
              AND EXISTS (
                  SELECT 1 FROM "Products" p
                  WHERE p.product_id = pv.product_id AND p.store_id = ?
              )
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, txtVariantLabel.getText().trim());
            ps.setInt(2, Integer.parseInt(txtStock.getText().trim()));
            ps.setBigDecimal(3, new BigDecimal(txtPrice.getText().trim()));
            ps.setInt(4, selectedVariantId);
            ps.setInt(5, AppSession.getInstance().getStoreId());

            int rows = ps.executeUpdate();
            if (rows == 0) {
                showAlert("Update Gagal", "Variant tidak ditemukan atau bukan milik toko ini, tidak ada yang diperbarui.");
                return;
            }

            loadData();
            loadVariantsForProduct(selectedProductId);
            reselectCurrentRows();

        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error Update Variant", e.getMessage());
        }
    }

    // Tombol "Hapus" (variant): menghapus satu variant saja, tidak boleh sampai produk 0 variant
    @FXML
    void deleteVariant(ActionEvent event) {
        if (selectedVariantId == null || selectedProductId == null) {
            showAlert("Peringatan", "Pilih variant terlebih dahulu (klik baris di sub-tabel variant).");
            return;
        }

        Connection conn = JdbcConnection.getConnection().orElse(null);
        if (conn == null) { showAlert("Error", "Koneksi database gagal."); return; }

        try {
            int variantCount = 0;
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT COUNT(*) AS total FROM \"Product_Variants\" WHERE product_id = ?")) {
                ps.setInt(1, selectedProductId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) variantCount = rs.getInt("total");
                }
            }

            if (variantCount <= 1) {
                showAlert("Tidak Bisa Dihapus",
                        "Setiap produk harus memiliki minimal 1 variant. " +
                        "Gunakan tombol 'Hapus Produk' jika Anda ingin menghapus produk ini sepenuhnya.");
                return;
            }

            try (PreparedStatement ps = conn.prepareStatement(
                    "DELETE FROM \"Product_Variants\" pv " +
                    "WHERE pv.variant_id = ? " +
                    "AND EXISTS (SELECT 1 FROM \"Products\" p WHERE p.product_id = pv.product_id AND p.store_id = ?)")) {
                ps.setInt(1, selectedVariantId);
                ps.setInt(2, AppSession.getInstance().getStoreId());
                int rows = ps.executeUpdate();
                if (rows == 0) {
                    showAlert("Hapus Gagal", "Variant tidak ditemukan atau bukan milik toko ini.");
                    return;
                }
            }

            loadData();
            loadVariantsForProduct(selectedProductId);
            reselectCurrentRows();
            clearVariantFields();

        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error Hapus Variant", e.getMessage());
        }
    }

    // ----------------------------------------------------------------
    // Navigasi & helper
    // ----------------------------------------------------------------

    @FXML
    void openCustomerHistory(ActionEvent event) {
        try {
            FXMLLoader fxmlLoader = new FXMLLoader(getClass().getResource("CustomerHistory.fxml"));
            Parent root = fxmlLoader.load();
            Stage stage = new Stage();
            stage.setTitle("Laporan Aktivitas - Riwayat Transaksi Pelanggan");
            stage.setScene(new Scene(root));
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
            showAlert("Error Navigasi", "Gagal membuka halaman riwayat pelanggan.");
        }
    }

    // Tombol Logout: bersihkan sesi dan kembali ke Login.fxml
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
        } catch (IOException e) {
            e.printStackTrace();
            showAlert("Error Navigasi", "Gagal kembali ke halaman login.");
        }
    }

    // Tombol Clear: bersihkan semua field (produk & variant) dan pilihan tabel
    @FXML
    void clearForm(ActionEvent event) {
        txtName.clear();
        cbCategory.getSelectionModel().clearSelection();

        clearVariantFields();
        tableVariant.setItems(FXCollections.observableArrayList());

        selectedProductId = null;
        selectedVariantId = null;
        tableProduct.getSelectionModel().clearSelection();
    }

    // Bersihkan hanya field variant (dipakai setelah tambah/hapus variant)
    private void clearVariantFields() {
        txtVariantLabel.clear();
        txtPrice.clear();
        txtStock.clear();
        selectedVariantId = null;
        tableVariant.getSelectionModel().clearSelection();
    }

    // Klik baris di tabel utama (kiri) → isi form produk, lalu muat sub-tabel variant
    // dan otomatis pilih variant utamanya (variant pertama hasil loadVariantsForProduct,
    // yang sudah diurutkan is_primary terlebih dahulu).
    @FXML
    void getSelectedRow(MouseEvent event) {
        ProductRow selected = tableProduct.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        selectedProductId = selected.getProductId();

        txtName.setText(selected.getName());
        cbCategory.getItems().stream()
                .filter(c -> c.getName().equals(selected.getCategory()))
                .findFirst()
                .ifPresent(c -> cbCategory.setValue(c));

        loadVariantsForProduct(selectedProductId);

        if (!tableVariant.getItems().isEmpty()) {
            VariantRow primary = tableVariant.getItems().get(0);
            tableVariant.getSelectionModel().select(primary);
            selectedVariantId = primary.getVariantId();
            txtVariantLabel.setText(primary.getLabel());
            txtPrice.setText(primary.getPrice());
            txtStock.setText(String.valueOf(primary.getStock()));
        } else {
            clearVariantFields();
        }
    }

    // Klik baris di sub-tabel variant (kanan) → isi ulang form variant tanpa mengubah produk terpilih
    @FXML
    void getSelectedVariantRow(MouseEvent event) {
        VariantRow selected = tableVariant.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        selectedVariantId = selected.getVariantId();
        txtVariantLabel.setText(selected.getLabel());
        txtPrice.setText(selected.getPrice());
        txtStock.setText(String.valueOf(selected.getStock()));
    }

    // Validasi field tingkat Produk (nama & kategori)
    private boolean validateProductFields() {
        if (txtName.getText().trim().isEmpty()) {
            showAlert("Validasi", "Nama produk tidak boleh kosong.");
            return false;
        }
        if (cbCategory.getValue() == null) {
            showAlert("Validasi", "Pilih kategori terlebih dahulu.");
            return false;
        }
        return true;
    }

    // Validasi field tingkat Variant (label, harga, stok)
    private boolean validateVariantFields() {
        if (txtVariantLabel.getText().trim().isEmpty()) {
            showAlert("Validasi", "Label variant tidak boleh kosong (contoh: 128GB - Hitam).");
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
