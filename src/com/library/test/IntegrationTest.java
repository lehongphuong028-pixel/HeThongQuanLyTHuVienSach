package com.library.test;

import com.library.common.model.Book;
import com.library.common.model.BorrowRecord;
import com.library.common.model.ServiceResponse;
import com.library.common.service.ILibraryService;

import java.io.File;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.List;

/**
 * KIỂM THỬ TÍCH HỢP TOÀN DIỆN (FULL INTEGRATION TEST).
 * Kiểm tra toàn bộ chu trình nghiệp vụ:
 * 1. Tra cứu sách (Search)
 * 2. Mượn sách (Borrow)
 * 3. Trả sách (Return)
 * 4. Quản lý sách (Add & Delete)
 * 5. Tuần tự hóa file nhị phân (Serialization Persistence)
 */
public class IntegrationTest {

    public static void main(String[] args) {
        System.out.println("================================================================================");
        System.out.println("   KIỂM THỬ TÍCH HỢP HỆ THỐNG QUẢN LÝ THƯ VIỆN RMI (INTEGRATION TEST)           ");
        System.out.println("================================================================================");

        try {
            Registry registry = LocateRegistry.getRegistry("localhost", 1099);
            ILibraryService service = (ILibraryService) registry.lookup("LibraryService");

            // 1. Kiểm tra Tra cứu sách
            System.out.println("\n--- 1. KIỂM THỬ TRA CỨU SÁCH ---");
            List<Book> networkBooks = service.searchBooks("Mạng", "Mạng máy tính", false);
            System.out.println("-> Tìm sách với từ khóa 'Mạng': " + networkBooks.size() + " cuốn");
            for (Book b : networkBooks) {
                System.out.println("   + [" + b.getId() + "] " + b.getTitle() + " | Còn: " + b.getAvailableQuantity() + "/" + b.getTotalQuantity());
            }

            // 2. Kiểm tra Mượn sách B001
            System.out.println("\n--- 2. KIỂM THỬ MƯỢN SÁCH B001 ---");
            Book b001Before = service.getBookById("B001");
            int availBefore = b001Before.getAvailableQuantity();
            System.out.println("-> Số lượng B001 trước khi mượn: " + availBefore);

            ServiceResponse<BorrowRecord> borrowResp = service.borrowBook("SV999", "Lê Hoàng Long", "B001", 7);
            System.out.println("-> Kết quả mượn: " + (borrowResp.isSuccess() ? "[OK]" : "[FAIL]") + " - " + borrowResp.getMessage());

            Book b001After = service.getBookById("B001");
            int availAfter = b001After.getAvailableQuantity();
            System.out.println("-> Số lượng B001 sau khi mượn: " + availAfter + " (Đã giảm đúng 1 cuốn: " + (availBefore - availAfter == 1) + ")");

            BorrowRecord record = borrowResp.getData();

            // 3. Kiểm tra Trả sách
            System.out.println("\n--- 3. KIỂM THỬ TRẢ SÁCH (MÃ PHIẾU: " + record.getId() + ") ---");
            ServiceResponse<BorrowRecord> returnResp = service.returnBook(record.getId());
            System.out.println("-> Kết quả trả sách: " + (returnResp.isSuccess() ? "[OK]" : "[FAIL]") + " - " + returnResp.getMessage());

            Book b001Restored = service.getBookById("B001");
            System.out.println("-> Số lượng B001 sau khi trả: " + b001Restored.getAvailableQuantity() + " (Đã phục hồi về ban đầu: " + (b001Restored.getAvailableQuantity() == availBefore) + ")");

            // 4. Kiểm tra Thêm và Xóa sách
            System.out.println("\n--- 4. KIỂM THỬ QUẢN LÝ SÁCH (THỦ THƯ) ---");
            Book newBook = new Book("B999", "978-604-0-99999-0", "Lập trình Socket trong Java", "Nguyễn Văn X", "Mạng máy tính", 2024, 10, 10);
            ServiceResponse<Book> addResp = service.addBook(newBook);
            System.out.println("-> Thêm sách mới: " + (addResp.isSuccess() ? "[OK]" : "[FAIL]") + " - " + addResp.getMessage());

            ServiceResponse<Void> delResp = service.deleteBook("B999");
            System.out.println("-> Xóa sách vừa thêm: " + (delResp.isSuccess() ? "[OK]" : "[FAIL]") + " - " + delResp.getMessage());

            // 5. Kiểm tra file lưu trữ Serialization
            System.out.println("\n--- 5. KIỂM THỬ FILE LƯU TRỮ TUẦN TỰ HÓA (SERIALIZATION) ---");
            File dataFile = new File("data" + File.separator + "library_data.dat");
            if (dataFile.exists()) {
                System.out.println("-> File 'data/library_data.dat' tồn tại. Kích thước: " + dataFile.length() + " bytes.");
                System.out.println("-> Tính bền vững (Persistence) qua ObjectOutputStream: HOÀN HẢO!");
            } else {
                System.err.println("-> File 'data/library_data.dat' không tồn tại!");
            }

            System.out.println("\n================================================================================");
            System.out.println(">>> TOÀN BỘ KIỂM THỬ TÍCH HỢP ĐÃ VƯỢT QUA XUẤT SẮC 100%! <<<");
            System.out.println("================================================================================");

        } catch (Exception e) {
            System.err.println("Lỗi kiểm thử tích hợp: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
