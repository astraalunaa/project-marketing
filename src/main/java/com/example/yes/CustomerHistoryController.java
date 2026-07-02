package com.example.yes;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

import java.math.BigDecimal;
import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.util.Comparator;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.TreeSet;

public class CustomerHistoryController implements Initializable {

    @FXML private TableView<HistoryRow> tableHistory;
    @FXML private TableColumn<HistoryRow, String> colDate, colCustomer, colProduct, colVariant, colTotal, colStatus;
    @FXML private TableColumn<HistoryRow, Integer> colQty;

    // --- Kontrol filter & sort (tambahkan fx:id ini di FXML) ---
    @FXML private TextField txtSearchCustomer;
    @FXML private ComboBox<String> comboFilterProduct;
    @FXML private ComboBox<String> comboSort;

    private static final String ALL_PRODUCTS = "Semua Produk";

    private final ObservableList<HistoryRow> masterData = FXCollections.observableArrayList();
    private FilteredList<HistoryRow> filteredData;
    private SortedList<HistoryRow> sortedData;

    public static class HistoryRow {
        private final String date, customer, product, variant, total, status;
        private final Integer qty;
        private final BigDecimal totalValue;

        public HistoryRow(String date, String customer, String product, String variant,
                          Integer qty, BigDecimal totalValue, String status) {
            this.date = date; this.customer = customer; this.product = product;
            this.variant = variant; this.qty = qty;
            this.totalValue = totalValue;
            this.total = formatRupiah(totalValue);
            this.status = status;
        }

        public String getDate() { return date; }
        public String getCustomer() { return customer; }
        public String getProduct() { return product; }
        public String getVariant() { return variant; }
        public Integer getQty() { return qty; }
        public String getTotal() { return total; }
        public BigDecimal getTotalValue() { return totalValue; }
        public String getStatus() { return status; }

        private static String formatRupiah(BigDecimal value) {
            NumberFormat nf = NumberFormat.getInstance(Locale.forLanguageTag("in-ID"));
            nf.setMaximumFractionDigits(0);
            return "Rp " + nf.format(value);
        }
    }

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        colDate.setCellValueFactory(new PropertyValueFactory<>("date"));
        colCustomer.setCellValueFactory(new PropertyValueFactory<>("customer"));
        colProduct.setCellValueFactory(new PropertyValueFactory<>("product"));
        colVariant.setCellValueFactory(new PropertyValueFactory<>("variant"));
        colQty.setCellValueFactory(new PropertyValueFactory<>("qty"));
        colTotal.setCellValueFactory(new PropertyValueFactory<>("total"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));

        // Pipeline: masterData -> filteredData (search + filter produk) -> sortedData (urutkan) -> tabel
        filteredData = new FilteredList<>(masterData, row -> true);
        sortedData = new SortedList<>(filteredData);
        tableHistory.setItems(sortedData);

        comboSort.setItems(FXCollections.observableArrayList(
                "Tanggal Terbaru", "Harga Tertinggi", "Harga Terendah", "Qty Terbanyak"));
        comboSort.setValue("Tanggal Terbaru");
        comboSort.valueProperty().addListener((obs, oldVal, newVal) -> applySort());

        txtSearchCustomer.textProperty().addListener((obs, oldVal, newVal) -> applyFilter());
        comboFilterProduct.valueProperty().addListener((obs, oldVal, newVal) -> applyFilter());

        loadHistoryData();
        applySort();
    }

    private void loadHistoryData() {
        masterData.clear();

        // Query ini menggabungkan semua tabel untuk mendapat rincian pesanan
        // dari SEMUA toko (laporan global, tidak difilter per-toko)
        String sql = """
            SELECT 
                o.order_date, u.displayname AS customer_name, p.name AS product_name, 
                pv.variant_label, od.quantity, (od.quantity * od.price) AS total_price, s.name AS status_name
            FROM "Orders" o
            JOIN "Users" u ON o.user_id = u.user_id
            JOIN "Order_Details" od ON o.order_id = od.order_id
            JOIN "Product_Variants" pv ON od.variant_id = pv.variant_id
            JOIN "Products" p ON p.product_id = pv.product_id
            JOIN "Status" s ON s.status_id = o.status_id
            ORDER BY o.order_date DESC
            """;

        // PENTING: jangan bungkus 'conn' di try-with-resources di sini —
        // conn adalah singleton (JdbcConnection) yang dipakai bareng-bareng
        // layar lain. Kalau ikut ditutup di sini, layar lain yang masih
        // jalan akan error "This connection has been closed".
        Connection conn = JdbcConnection.getConnection().orElse(null);
        if (conn == null) { System.out.println("Koneksi database gagal!"); return; }

        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                masterData.add(new HistoryRow(
                        rs.getTimestamp("order_date").toString(),
                        rs.getString("customer_name"),
                        rs.getString("product_name"),
                        rs.getString("variant_label"),
                        rs.getInt("quantity"),
                        rs.getBigDecimal("total_price"),
                        rs.getString("status_name")
                ));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        // Isi ulang daftar produk untuk dropdown filter (urut abjad, tanpa duplikat)
        TreeSet<String> productNames = new TreeSet<>();
        for (HistoryRow row : masterData) productNames.add(row.getProduct());
        comboFilterProduct.setItems(FXCollections.observableArrayList(productNames));
        comboFilterProduct.getItems().add(0, ALL_PRODUCTS);
        comboFilterProduct.setValue(ALL_PRODUCTS);
    }

    // Gabungkan filter pencarian nama pelanggan + filter produk
    private void applyFilter() {
        String customerKeyword = txtSearchCustomer.getText() == null
                ? "" : txtSearchCustomer.getText().trim().toLowerCase();
        String selectedProduct = comboFilterProduct.getValue();

        filteredData.setPredicate(row -> {
            boolean matchCustomer = customerKeyword.isEmpty()
                    || row.getCustomer().toLowerCase().contains(customerKeyword);
            boolean matchProduct = selectedProduct == null
                    || selectedProduct.equals(ALL_PRODUCTS)
                    || selectedProduct.equals(row.getProduct());
            return matchCustomer && matchProduct;
        });
    }

    // Terapkan urutan sesuai pilihan ComboBox "Urutkan"
    private void applySort() {
        String mode = comboSort.getValue();
        if (mode == null) mode = "Tanggal Terbaru";

        Comparator<HistoryRow> comparator;
        switch (mode) {
            case "Harga Tertinggi":
                comparator = Comparator.comparing(HistoryRow::getTotalValue).reversed();
                break;
            case "Harga Terendah":
                comparator = Comparator.comparing(HistoryRow::getTotalValue);
                break;
            case "Qty Terbanyak":
                comparator = Comparator.comparing(HistoryRow::getQty).reversed();
                break;
            default: // "Tanggal Terbaru"
                comparator = Comparator.comparing(HistoryRow::getDate).reversed();
                break;
        }
        sortedData.setComparator(comparator);
    }
}