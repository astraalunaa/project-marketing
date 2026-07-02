package com.example.yes;

import java.math.BigDecimal;
import java.sql.*;
import java.util.Optional;

public class DummyOrderTest {

    // GANTI ke user_id yang BENAR-BENAR ADA di tabel Users kamu
    // dan pastikan user itu sudah punya minimal 1 baris di tabel Addresses
    private static final int TEST_USER_ID = 1;

    public static void main(String[] args) {
        Optional<Connection> connOpt = JdbcConnection.getConnection();
        if (connOpt.isEmpty()) {
            System.out.println("Koneksi database gagal — cek JdbcConnection.java (url/user/password).");
            return;
        }
        Connection conn = connOpt.get();

        try {
            conn.setAutoCommit(false);

            int variantId;
            BigDecimal price;
            String productName;
            String sqlPick = """
                SELECT pv.variant_id, pv.price, p.name AS product_name
                FROM "Product_Variants" pv
                JOIN "Products" p ON p.product_id = pv.product_id
                WHERE pv.stock > 0
                LIMIT 1
                """;
            try (PreparedStatement ps = conn.prepareStatement(sqlPick);
                 ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    System.out.println("Tidak ada produk dengan stok > 0 di database.");
                    return;
                }
                variantId = rs.getInt("variant_id");
                price = rs.getBigDecimal("price");
                productName = rs.getString("product_name");
            }

            System.out.println("Mencoba pesan dummy: " + productName + " (variant_id=" + variantId + ") untuk user_id=" + TEST_USER_ID);

            int orderId = OrderService.placeOrder(conn, TEST_USER_ID, variantId, price);
            conn.commit();

            System.out.println("BERHASIL! order_id baru = " + orderId);

        } catch (SQLException e) {
            System.out.println("GAGAL. Detail error lengkap:");
            e.printStackTrace();
            try { conn.rollback(); } catch (SQLException ignored) {}
        } finally {
            try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
        }
    }
}