package com.library.server.storage;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Lớp tiện ích quản lý kết nối cơ sở dữ liệu MySQL (chạy qua Laragon / XAMPP).
 * Cấu hình kết nối mặc định:
 * - Host: localhost:3306 (hoặc 127.0.0.1:3306)
 * - Database: QuanLyThuVien
 * - User: root
 * - Password: "" (rỗng)
 * Khi mang dự án sang bất kỳ máy tính nào khác có bật Laragon/XAMPP,
 * hệ thống sẽ tự động kết nối thành công mà không cần cấu hình lại tên máy!
 */
public class DatabaseConnection {
    private static final String DB_HOST = "localhost";
    private static final int DB_PORT = 3306;
    private static final String DB_NAME = "QuanLyThuVien";
    private static final String DB_USER = "root";
    private static final String DB_PASSWORD = "";

    private static final String DB_URL = "jdbc:mysql://" + DB_HOST + ":" + DB_PORT + "/" + DB_NAME
            + "?useUnicode=true&characterEncoding=UTF-8&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Ho_Chi_Minh";

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            try {
                // Tương thích ngược phiên bản driver cũ
                Class.forName("com.mysql.jdbc.Driver");
            } catch (ClassNotFoundException ignored) {
                System.err.println("[DatabaseConnection] Không tìm thấy MySQL JDBC Driver!");
            }
        }
    }

    /**
     * Lấy một kết nối mới tới cơ sở dữ liệu MySQL.
     */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
    }

    /**
     * Kiểm tra trạng thái kết nối tới MySQL Database.
     */
    public static boolean testConnection() {
        try (Connection conn = getConnection()) {
            return conn != null && !conn.isClosed();
        } catch (SQLException e) {
            System.err.println("[DatabaseConnection] Kiểm tra kết nối thất bại: " + e.getMessage());
            return false;
        }
    }

    public static String getDbUrl() {
        return DB_URL;
    }

    public static void main(String[] args) {
        System.out.println("Kiểm tra kết nối MySQL: " + getDbUrl());
        if (testConnection()) {
            System.out.println("[OK] Kết nối MySQL thành công!");
        } else {
            System.err.println("[FAIL] Không thể kết nối tới MySQL!");
        }
    }
}
