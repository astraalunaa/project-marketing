package com.example.yes;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Optional;

public class JdbcConnection {
    private static Optional<Connection> connection = Optional.empty();

    public static Optional<Connection> getConnection() {
        // ✅ FIX: Cek juga apakah koneksi masih hidup (isClosed) sebelum re-use
        try {
            if (connection.isPresent() && !connection.get().isClosed()) {
                return connection;
            }
        } catch (SQLException ignored) {}

        // Sesuaikan nama database, user, dan password PostgreSQL Anda di sini
        String dbUrl  = "jdbc:postgresql://localhost:5432/projectmarketing";
        String dbUser = "postgres";
        String dbPass = "admin";

        try {
            connection = Optional.ofNullable(
                    DriverManager.getConnection(dbUrl, dbUser, dbPass)
            );
            System.out.println("Koneksi database berhasil!");
        } catch (SQLException ex) {
            // ✅ FIX: Reset ke empty agar percobaan berikutnya tidak memakai koneksi gagal
            connection = Optional.empty();
            ex.printStackTrace();
        }

        return connection;
    }
}