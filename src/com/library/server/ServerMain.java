package com.library.server;

import com.library.server.gui.ServerMonitorFrame;
import com.library.server.service.LibraryServiceImpl;
import com.library.server.storage.DataStorage;

import javax.swing.*;
import java.awt.*;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

/**
 * Điểm khởi chạy chính (Entry Point) của Máy chủ Thư viện RMI.
 * Khởi tạo RMI Registry trên cổng 1099, nạp tầng dữ liệu lưu trữ
 * và đăng ký đối tượng từ xa LibraryService.
 */
public class ServerMain {
    public static final int RMI_PORT = 1099;
    public static final String SERVICE_NAME = "LibraryService";

    public static void main(String[] args) {
        boolean noGui = false;
        for (String arg : args) {
            if ("--no-gui".equalsIgnoreCase(arg) || "--headless".equalsIgnoreCase(arg)) {
                noGui = true;
            }
        }

        System.out.println("==================================================================");
        System.out.println("   ĐỒ ÁN LẬP TRÌNH MẠNG - HỆ THỐNG QUẢN LÝ THƯ VIỆN TRƯỜNG HỌC   ");
        System.out.println("            CÔNG NGHỆ: JAVA RMI + OBJECT SERIALIZATION            ");
        System.out.println("==================================================================");

        try {
            // 1. Khởi tạo tầng lưu trữ dữ liệu với Serialization
            System.out.println("[Server] Đang khởi tạo tầng lưu trữ dữ liệu (DataStorage)...");
            DataStorage storage = new DataStorage();

            // 2. Khởi tạo đối tượng RMI Service
            System.out.println("[Server] Đang khởi tạo dịch vụ RMI (LibraryServiceImpl)...");
            LibraryServiceImpl service = new LibraryServiceImpl(storage);

            // 3. Khởi chạy hoặc kết nối tới RMI Registry trên cổng 1099
            Registry registry;
            try {
                registry = LocateRegistry.createRegistry(RMI_PORT);
                System.out.println("[Server] Đã tạo mới RMI Registry thành công trên cổng: " + RMI_PORT);
            } catch (Exception e) {
                System.out.println("[Server] RMI Registry đã chạy sẵn, đang lấy registry hiện tại trên cổng: " + RMI_PORT);
                registry = LocateRegistry.getRegistry(RMI_PORT);
            }

            // 4. Đăng ký tên dịch vụ vào Registry
            registry.rebind(SERVICE_NAME, service);
            String rmiUrl = "rmi://localhost:" + RMI_PORT + "/" + SERVICE_NAME;
            System.out.println("[Server] Dịch vụ đã đăng ký thành công!");
            System.out.println("[Server] Địa chỉ RMI: " + rmiUrl);
            System.out.println("[Server] Sẵn sàng phục vụ các yêu cầu từ Client...");
            System.out.println("==================================================================");

            // 5. Khởi động Giao diện Dashboard Giám sát (nếu môi trường hỗ trợ đồ họa và không có flag --no-gui)
            if (!noGui && !GraphicsEnvironment.isHeadless()) {
                SwingUtilities.invokeLater(() -> {
                    try {
                        UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                    } catch (Exception ignored) {
                    }
                    ServerMonitorFrame monitor = new ServerMonitorFrame(service, storage, RMI_PORT, SERVICE_NAME);
                    monitor.setAlwaysOnTop(true);
                    monitor.setVisible(true);
                    monitor.toFront();
                    monitor.requestFocus();
                    new javax.swing.Timer(2000, evt -> monitor.setAlwaysOnTop(false)).start();
                });
            } else {
                System.out.println("[Server] Đang chạy ở chế độ dòng lệnh (Console mode).");
            }

        } catch (Exception e) {
            System.err.println("[Server] LỖI KHỞI ĐỘNG SERVER: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
