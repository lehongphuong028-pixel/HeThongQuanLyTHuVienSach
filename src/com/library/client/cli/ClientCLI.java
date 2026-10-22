package com.library.client.cli;

import com.library.common.model.Book;
import com.library.common.model.BorrowRecord;
import com.library.common.model.ServiceResponse;
import com.library.common.service.ILibraryService;

import java.rmi.RemoteException;
import java.util.List;
import java.util.Scanner;

/**
 * Client dòng lệnh (Console CLI) tương tác với RMI Server.
 * Hỗ trợ tra cứu, mượn và trả sách trực tiếp trên Terminal/CMD.
 */
public class ClientCLI {
    private final ILibraryService service;
    private final Scanner scanner = new Scanner(System.in);

    public ClientCLI(ILibraryService service) {
        this.service = service;
    }

    public void start() {
        while (true) {
            System.out.println("\n=======================================================");
            System.out.println("   HỆ THỐNG QUẢN LÝ THƯ VIỆN TRƯỜNG HỌC (CLIENT CLI)   ");
            System.out.println("=======================================================");
            System.out.println("1. Xem tất cả sách trong thư viện");
            System.out.println("2. Tìm kiếm và tra cứu sách");
            System.out.println("3. Đăng ký mượn sách");
            System.out.println("4. Trả sách theo mã phiếu mượn");
            System.out.println("5. Xem danh sách phiếu mượn của sinh viên");
            System.out.println("6. Xem toàn bộ phiếu mượn (Lịch sử)");
            System.out.println("0. Thoát chương trình");
            System.out.print("👉 Lựa chọn chức năng [0-6]: ");

            String choice = scanner.nextLine().trim();
            try {
                switch (choice) {
                    case "1":
                        showAllBooks();
                        break;
                    case "2":
                        searchBooks();
                        break;
                    case "3":
                        borrowBook();
                        break;
                    case "4":
                        returnBook();
                        break;
                    case "5":
                        showStudentBorrows();
                        break;
                    case "6":
                        showAllBorrows();
                        break;
                    case "0":
                        System.out.println("Cảm ơn bạn đã sử dụng hệ thống thư viện!");
                        return;
                    default:
                        System.out.println("Lựa chọn không hợp lệ, vui lòng chọn lại.");
                }
            } catch (RemoteException e) {
                System.err.println("Lỗi kết nối RMI: " + e.getMessage());
            }
        }
    }

    private void showAllBooks() throws RemoteException {
        List<Book> books = service.getAllBooks();
        printBookTable(books);
    }

    private void searchBooks() throws RemoteException {
        System.out.print("Nhập từ khóa tìm kiếm (tiêu đề, tác giả, ISBN): ");
        String kw = scanner.nextLine().trim();
        System.out.print("Nhập thể loại (hoặc Enter để bỏ qua): ");
        String cat = scanner.nextLine().trim();

        List<Book> books = service.searchBooks(kw, cat, false);
        System.out.println("-> Tìm thấy " + books.size() + " quyển sách phù hợp:");
        printBookTable(books);
    }

    private void printBookTable(List<Book> books) {
        System.out.println("------------------------------------------------------------------------------------------------------------------");
        System.out.printf("%-6s | %-16s | %-32s | %-22s | %-14s | %-8s | %-8s%n",
                "Mã", "ISBN", "Tên sách", "Tác giả", "Thể loại", "Tổng", "Còn lại");
        System.out.println("------------------------------------------------------------------------------------------------------------------");
        for (Book b : books) {
            String title = b.getTitle().length() > 30 ? b.getTitle().substring(0, 27) + "..." : b.getTitle();
            String author = b.getAuthor().length() > 20 ? b.getAuthor().substring(0, 17) + "..." : b.getAuthor();
            System.out.printf("%-6s | %-16s | %-32s | %-22s | %-14s | %-8d | %-8d%n",
                    b.getId(), b.getIsbn(), title, author, b.getCategory(), b.getTotalQuantity(), b.getAvailableQuantity());
        }
        System.out.println("------------------------------------------------------------------------------------------------------------------");
    }

    private void borrowBook() throws RemoteException {
        System.out.println("\n--- ĐĂNG KÝ MƯỢN SÁCH ---");
        System.out.print("Nhập Mã sách cần mượn: ");
        String bookId = scanner.nextLine().trim();
        System.out.print("Nhập Mã số sinh viên: ");
        String studentId = scanner.nextLine().trim();
        System.out.print("Nhập Họ tên sinh viên: ");
        String studentName = scanner.nextLine().trim();
        System.out.print("Nhập số ngày mượn (1-90, mặc định 14): ");
        String daysStr = scanner.nextLine().trim();
        int days = 14;
        try {
            if (!daysStr.isEmpty()) {
                days = Integer.parseInt(daysStr);
            }
        } catch (NumberFormatException ignored) {
        }

        System.out.println("Đang gửi yêu cầu mượn tới Máy chủ RMI...");
        ServiceResponse<BorrowRecord> resp = service.borrowBook(studentId, studentName, bookId, days);

        if (resp.isSuccess()) {
            BorrowRecord r = resp.getData();
            System.out.println(" [THÀNH CÔNG] " + resp.getMessage());
            System.out.println(" Mã phiếu mượn: " + r.getId());
            System.out.println(" Sách: " + r.getBookTitle());
            System.out.println(" Ngày mượn: " + r.getFormattedBorrowDate());
            System.out.println(" Hạn trả: " + r.getFormattedDueDate());
        } else {
            System.out.println(" [THẤT BẠI] " + resp.getMessage());
        }
    }

    private void returnBook() throws RemoteException {
        System.out.println("\n--- TRẢ SÁCH ---");
        System.out.print("Nhập Mã phiếu mượn (VD: PM00001): ");
        String recordId = scanner.nextLine().trim();

        ServiceResponse<BorrowRecord> resp = service.returnBook(recordId);
        if (resp.isSuccess()) {
            System.out.println(" [THÀNH CÔNG] " + resp.getMessage());
        } else {
            System.out.println(" [THẤT BẠI] " + resp.getMessage());
        }
    }

    private void showStudentBorrows() throws RemoteException {
        System.out.print("Nhập Mã số sinh viên: ");
        String studentId = scanner.nextLine().trim();
        List<BorrowRecord> records = service.getBorrowRecordsByStudent(studentId);
        printBorrowTable(records);
    }

    private void showAllBorrows() throws RemoteException {
        List<BorrowRecord> records = service.getAllBorrowRecords();
        printBorrowTable(records);
    }

    private void printBorrowTable(List<BorrowRecord> records) {
        System.out.println("------------------------------------------------------------------------------------------------------------------");
        System.out.printf("%-8s | %-10s | %-18s | %-28s | %-16s | %-10s%n",
                "Mã phiếu", "Mã SV", "Tên sinh viên", "Tên sách", "Hạn trả", "Trạng thái");
        System.out.println("------------------------------------------------------------------------------------------------------------------");
        for (BorrowRecord r : records) {
            String title = r.getBookTitle().length() > 26 ? r.getBookTitle().substring(0, 24) + "..." : r.getBookTitle();
            System.out.printf("%-8s | %-10s | %-18s | %-28s | %-16s | %-10s%n",
                    r.getId(), r.getStudentId(), r.getStudentName(), title, r.getFormattedDueDate(), r.getStatusDisplay());
        }
        System.out.println("------------------------------------------------------------------------------------------------------------------");
    }
}
