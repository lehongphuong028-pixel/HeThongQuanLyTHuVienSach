package com.library.client;

import com.library.client.cli.ClientCLI;
import com.library.client.gui.LibraryClientFrame;
import com.library.common.service.ILibraryService;

import javax.swing.*;
import java.awt.*;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

/**
 * Điểm khởi chạy chính (Entry Point) của Client Thư viện.
 * Kết nối tới RMI Registry của máy chủ và tra cứu dịch vụ ILibraryService.
 */
public class ClientMain {
    public static final String DEFAULT_HOST = "localhost";
    public static final int DEFAULT_PORT = 1099;
    public static final String SERVICE_NAME = "LibraryService";

    public static void main(String[] args) {
        String host = DEFAULT_HOST;
        int port = DEFAULT_PORT;
        boolean forceCli = false;

        for (int i = 0; i < args.length; i++) {
            if ("--cli".equalsIgnoreCase(args[i])) {
                forceCli = true;
            } else if ("--host".equalsIgnoreCase(args[i]) && i + 1 < args.length) {
                host = args[++i];
            } else if ("--port".equalsIgnoreCase(args[i]) && i + 1 < args.length) {
                try {
                    port = Integer.parseInt(args[++i]);
                } catch (NumberFormatException ignored) {
                }
            }
        }

        String rmiUrl = "rmi://" + host + ":" + port + "/" + SERVICE_NAME;
        System.out.println("==================================================================");
        System.out.println("   KHỞI ĐỘNG CLIENT QUẢN LÝ THƯ VIỆN (JAVA RMI)                   ");
        System.out.println("==================================================================");
        System.out.println("[Client] Đang kết nối tới Máy chủ RMI tại: " + rmiUrl + "...");

        try {
            // 1. Kết nối tới RMI Registry của Server
            Registry registry = LocateRegistry.getRegistry(host, port);

            // 2. Tra cứu (Lookup) dịch vụ từ xa thông qua Interface ILibraryService
            ILibraryService libraryService = (ILibraryService) registry.lookup(SERVICE_NAME);
            System.out.println("[Client] Kết nối thành công tới dịch vụ: " + SERVICE_NAME);
            System.out.println("==================================================================");

            // 3. Khởi chạy giao diện người dùng
            if (forceCli || GraphicsEnvironment.isHeadless()) {
                System.out.println("[Client] Đang mở giao diện dòng lệnh (CLI)...");
                ClientCLI cli = new ClientCLI(libraryService);
                cli.start();
            } else {
                final String finalUrl = rmiUrl;
                SwingUtilities.invokeLater(() -> {
                    try {
                        UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                    } catch (Exception ignored) {
                    }
                    LibraryClientFrame frame = new LibraryClientFrame(libraryService, finalUrl);
                    frame.setAlwaysOnTop(true);
                    frame.setVisible(true);
                    frame.toFront();
                    frame.requestFocus();
                    new javax.swing.Timer(2000, evt -> frame.setAlwaysOnTop(false)).start();
                });
            }

        } catch (Exception e) {
            System.err.println("[Client] LỖI KẾT NỐI TỚI SERVER RMI: " + e.getMessage());
            System.err.println("Gợi ý: Hãy đảm bảo Server đã được khởi chạy trước bằng lệnh: run_server.bat hoặc java -cp bin com.library.server.ServerMain");
            if (!GraphicsEnvironment.isHeadless() && !forceCli) {
                JOptionPane.showMessageDialog(null,
                        "Không thể kết nối tới Máy chủ Thư viện RMI tại " + rmiUrl + "!\n\n" +
                                "Chi tiết lỗi: " + e.getMessage() + "\n\n" +
                                "Vui lòng kiểm tra Server đã bật chưa và thử lại.",
                        "Lỗi kết nối Máy chủ", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}
