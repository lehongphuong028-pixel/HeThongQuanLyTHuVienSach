package com.library.test;

import com.library.common.model.Book;
import com.library.common.model.BorrowRecord;
import com.library.common.model.ServiceResponse;
import com.library.common.service.ILibraryService;

import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;

/**
 * CHƯƠNG TRÌNH KIỂM THỬ TỰ ĐỘNG TÍNH ĐỒNG THỜI (CONCURRENCY & RACE CONDITION TEST).
 *
 * Mục tiêu: Chứng minh Server RMI xử lý an toàn đa luồng (Thread-safe),
 * bảo đảm khi 1 cuốn sách chỉ còn 1 bản duy nhất (availableQuantity = 1),
 * 2 hoặc nhiều Client bấm mượn đồng thời vào đúng cùng 1 mili-giây,
 * thì:
 *  - CHỈ DUY NHẤT 1 sinh viên mượn thành công.
 *  - Các sinh viên còn lại nhận thông báo lỗi "Sách đã hết".
 *  - Số lượng sách không bao giờ bị âm (-1) và không bị tạo trùng phiếu.
 */
public class ConcurrencyTest {

    public static void main(String[] args) {
        System.out.println("================================================================================");
        System.out.println("   BÀI THỬ NGHIỆM ĐỒNG THỜI: KIỂM TRA CHỐNG MƯỢN TRÙNG SÁCH (RACE CONDITION)    ");
        System.out.println("                 CÔNG NGHỆ: JAVA RMI CONCURRENCY LOCK                           ");
        System.out.println("================================================================================");

        try {
            // 1. Kết nối tới RMI Server
            System.out.println("[Test] Đang kết nối tới RMI Registry localhost:1099...");
            Registry registry = LocateRegistry.getRegistry("localhost", 1099);
            ILibraryService service = (ILibraryService) registry.lookup("LibraryService");
            System.out.println("[Test] Kết nối thành công!");

            // 2. Khôi phục dữ liệu mẫu để đưa sách B008 về trạng thái còn đúng 1 cuốn duy nhất
            System.out.println("\n[Test] Bước 1: Chuẩn bị dữ liệu kiểm thử...");
            service.resetSampleData();

            String targetBookId = "B008"; // "Chuyên đề Lập trình phân tán & RMI"
            Book bookBefore = service.getBookById(targetBookId);

            if (bookBefore == null) {
                System.err.println("[Test] Lỗi: Không tìm thấy sách kiểm thử " + targetBookId);
                return;
            }

            System.out.println("-> Sách kiểm thử: [" + bookBefore.getId() + "] " + bookBefore.getTitle());
            System.out.println("-> Số lượng tổng: " + bookBefore.getTotalQuantity());
            System.out.println("-> Số lượng khả dụng ban đầu: " + bookBefore.getAvailableQuantity() + " (ĐÚNG 1 CUỐN DUY NHẤT)");

            // 3. Chuẩn bị 2 sinh viên (2 luồng đồng thời) tranh mượn cuốn sách này
            System.out.println("\n[Test] Bước 2: Khởi tạo 2 luồng Client đại diện cho 2 sinh viên tranh mượn cùng lúc:");
            System.out.println("   + Client 1: SV001 - Nguyễn Văn A");
            System.out.println("   + Client 2: SV002 - Trần Thị B");

            int threadCount = 2;
            CountDownLatch startGate = new CountDownLatch(1); // Cổng xuất phát đồng thời
            CountDownLatch endGate = new CountDownLatch(threadCount);

            List<TestResult> results = Collections.synchronizedList(new ArrayList<>());

            // Định nghĩa 2 sinh viên
            String[][] students = {
                    {"SV001", "Nguyễn Văn A"},
                    {"SV002", "Trần Thị B"}
            };

            for (int i = 0; i < threadCount; i++) {
                final String sId = students[i][0];
                final String sName = students[i][1];
                final int threadNum = i + 1;

                new Thread(() -> {
                    try {
                        // Chờ tín hiệu xuất phát để cả 2 luồng bắn request cùng 1 tích tắc
                        startGate.await();

                        long startTime = System.currentTimeMillis();
                        ServiceResponse<BorrowRecord> response = service.borrowBook(sId, sName, targetBookId, 14);
                        long elapsed = System.currentTimeMillis() - startTime;

                        results.add(new TestResult(threadNum, sId, sName, response, elapsed));
                    } catch (Exception e) {
                        e.printStackTrace();
                    } finally {
                        endGate.countDown();
                    }
                }, "Client-Thread-" + threadNum).start();
            }

            // Mở cổng xuất phát đồng thời!
            System.out.println("\n[Test] BẮT ĐẦU PHÁT LỆNH: Bắn 2 yêu cầu mượn đồng thời vào Server RMI...");
            startGate.countDown();

            // Chờ cả 2 luồng hoàn thành
            endGate.await();

            // 4. Phân tích kết quả thực nghiệm
            System.out.println("\n================================================================================");
            System.out.println("                         KẾT QUẢ PHẢN HỒI TỪ MÁY CHỦ RMI                         ");
            System.out.println("================================================================================");

            int successCount = 0;
            int failureCount = 0;

            for (TestResult tr : results) {
                System.out.printf("Luồng %d [SV: %s - %s] (Thời gian: %d ms):%n",
                        tr.threadId, tr.studentId, tr.studentName, tr.elapsedMs);
                if (tr.response.isSuccess()) {
                    successCount++;
                    System.out.println("   --> KẾT QUẢ: [THÀNH CÔNG]");
                    System.out.println("   --> Thông báo: " + tr.response.getMessage());
                    System.out.println("   --> Mã phiếu mượn được cấp: " + tr.response.getData().getId());
                } else {
                    failureCount++;
                    System.out.println("   --> KẾT QUẢ: [BỊ TỪ CHỐI / THẤT BẠI]");
                    System.out.println("   --> Lý do từ Server: " + tr.response.getMessage());
                }
                System.out.println("--------------------------------------------------------------------------------");
            }

            // 5. Kiểm tra tính nhất quán dữ liệu của Server
            Book bookAfter = service.getBookById(targetBookId);
            System.out.println("\n[Test] Bước 3: Kiểm tra tính toàn vẹn dữ liệu trong kho sách:");
            System.out.println("-> Số lượng khả dụng sau khi tranh mượn: " + bookAfter.getAvailableQuantity());

            System.out.println("\n================================================================================");
            System.out.println("                               ĐÁNH GIÁ KẾT LUẬN                                ");
            System.out.println("================================================================================");

            boolean isConsistent = (successCount == 1) && (failureCount == 1) && (bookAfter.getAvailableQuantity() == 0);

            if (isConsistent) {
                System.out.println(">>> [ĐẠT - PASS] CƠ CHẾ ĐỒNG BỘ HÓA HOẠT ĐỘNG HOÀN HẢO! <<<");
                System.out.println("1. Server đã phát hiện 2 yêu cầu đồng thời và phân xử bằng khóa phân đoạn.");
                System.out.println("2. Chính xác 1 người mượn thành công cuốn sách duy nhất.");
                System.out.println("3. Người còn lại được Server từ chối an toàn với thông báo hết sách rõ ràng.");
                System.out.println("4. Số lượng tồn kho là 0 (KHÔNG BỊ ÂM, KHÔNG BỊ TRÙNG PHIẾU).");
            } else {
                System.err.println(">>> [LỖI - FAIL] PHÁT HIỆN LỖI RACE CONDITION! <<<");
                System.err.println("Số lượt thành công: " + successCount + ", Số lượt thất bại: " + failureCount);
            }
            System.out.println("================================================================================");

        } catch (Exception e) {
            System.err.println("[Test] Lỗi thực thi kiểm thử: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static class TestResult {
        int threadId;
        String studentId;
        String studentName;
        ServiceResponse<BorrowRecord> response;
        long elapsedMs;

        public TestResult(int threadId, String studentId, String studentName, ServiceResponse<BorrowRecord> response, long elapsedMs) {
            this.threadId = threadId;
            this.studentId = studentId;
            this.studentName = studentName;
            this.response = response;
            this.elapsedMs = elapsedMs;
        }
    }
}
