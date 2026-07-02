package com.example.yes;

import java.math.BigDecimal;
import java.sql.*;

public class OrderService {

    /**
     * Membuat 1 order baru untuk userId dengan 1 item (variantId, price).
     * Tidak melakukan commit/rollback — itu jadi tanggung jawab pemanggil,
     * supaya method ini reusable baik dari UI maupun dari test.
     */
    public static int placeOrder(Connection conn, int userId, int variantId, BigDecimal price) throws SQLException {

        // 0. Cari status_id untuk "Pending" secara dinamis (jangan hardcode angka)
        int pendingStatusId;
        String statusSql = "SELECT status_id FROM \"Status\" WHERE name ILIKE 'Pending' LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(statusSql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) pendingStatusId = rs.getInt("status_id");
            else throw new SQLException("Status 'Pending' tidak ditemukan di tabel Status.");
        }

        // 1. Ambil alamat user (prioritas yang is_primary)
        int addressId;
        String addrSql = "SELECT address_id FROM \"Addresses\" WHERE user_id = ? ORDER BY is_primary DESC LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(addrSql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) addressId = rs.getInt("address_id");
                else throw new SQLException("User_id=" + userId + " belum punya alamat di tabel Addresses.");
            }
        }

        // 2. Buat Order
        int orderId;
        String sqlOrder = "INSERT INTO \"Orders\" (user_id, address_id, status_id) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sqlOrder, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, userId);
            ps.setInt(2, addressId);
            ps.setInt(3, pendingStatusId);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) orderId = rs.getInt(1);
                else throw new SQLException("Gagal membuat Order, tidak ada generated key.");
            }
        }

        // 3. Insert Order_Details
        String sqlDetail = "INSERT INTO \"Order_Details\" (order_id, variant_id, quantity, price) VALUES (?, ?, 1, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sqlDetail)) {
            ps.setInt(1, orderId);
            ps.setInt(2, variantId);
            ps.setBigDecimal(3, price);
            ps.executeUpdate();
        }

        // 4. Kurangi stok
        String sqlStock = "UPDATE \"Product_Variants\" SET stock = stock - 1 WHERE variant_id = ? AND stock > 0";
        try (PreparedStatement ps = conn.prepareStatement(sqlStock)) {
            ps.setInt(1, variantId);
            if (ps.executeUpdate() == 0) throw new SQLException("Stok variant_id=" + variantId + " sudah habis.");
        }

        return orderId;
    }
}