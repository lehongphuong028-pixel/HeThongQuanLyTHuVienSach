package com.library.server.service;

import com.library.common.model.Book;
import com.library.common.model.BorrowRecord;
import com.library.common.model.ServiceResponse;
import com.library.common.model.Student;
import com.library.common.service.ILibraryService;
import com.library.server.storage.DataStorage;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Lớp triển khai Remote Interface ILibraryService (RMI Server).
 * Kế thừa UnicastRemoteObject để phục vụ các cuộc gọi thủ tục từ xa qua TCP/IP.
 *
 * ĐẶC BIỆT: Triển khai cơ chế kiểm soát tương tranh (Concurrency Control)
 * sử dụng khóa phân đoạn theo từng quyển sách (Per-Book Lock) kết hợp synchronized
 * để loại bỏ hoàn toàn hiện tượng Race Condition khi nhiều client mượn cùng lúc.
 */
public class LibraryServiceImpl extends UnicastRemoteObject implements ILibraryService {
    private static final long serialVersionUID = 1L;

    private final DataStorage storage;

    // Quản lý khóa độc quyền theo từng mã sách để ngăn mượn trùng đồng thời
    private final ConcurrentHashMap<String, Object> bookLocks = new ConcurrentHashMap<>();

    // Bộ đếm tạo mã phiếu mượn duy nhất
    private final AtomicLong recordCounter = new AtomicLong(System.currentTimeMillis() % 100000);

    // Danh sách lắng nghe sự kiện để cập nhật giao diện Server Dashboard
    private final List<ServerLogListener> logListeners = new CopyOnWriteArrayList<>();

    public interface ServerLogListener {
        void onLog(String action, String clientInfo, String message, boolean success);
    }

    public LibraryServiceImpl(DataStorage storage) throws RemoteException {
        super();
        this.storage = storage;
    }

    public void addLogListener(ServerLogListener listener) {
        logListeners.add(listener);
    }

    private void logEvent(String action, String message, boolean success) {
        String timestamp = new SimpleDateFormat("HH:mm:ss").format(new Date());
        String logMsg = String.format("[%s] [%s] %s (Kết quả: %s)", timestamp, action, message, success ? "THÀNH CÔNG" : "THẤT BẠI");
        System.out.println(logMsg);

        for (ServerLogListener listener : logListeners) {
            try {
                listener.onLog(action, "Client", message, success);
            } catch (Exception ignored) {
            }
        }
    }

    private Object getLockForBook(String bookId) {
        return bookLocks.computeIfAbsent(bookId, k -> new Object());
    }

    @Override
    public List<Book> getAllBooks() throws RemoteException {
        return storage.getAllBooks();
    }

    @Override
    public List<Book> searchBooks(String keyword, String category, boolean onlyAvailable) throws RemoteException {
        List<Book> all = storage.getAllBooks();
        List<Book> results = new ArrayList<>();

        String kw = (keyword == null) ? "" : keyword.trim().toLowerCase();
        boolean hasCategory = (category != null && !category.trim().isEmpty() && !"Tất cả".equalsIgnoreCase(category));

        for (Book b : all) {
            boolean matchKw = kw.isEmpty()
                    || b.getTitle().toLowerCase().contains(kw)
                    || b.getAuthor().toLowerCase().contains(kw)
                    || b.getIsbn().toLowerCase().contains(kw)
                    || b.getId().toLowerCase().contains(kw);

            boolean matchCat = !hasCategory || b.getCategory().equalsIgnoreCase(category);
            boolean matchAvail = !onlyAvailable || b.getAvailableQuantity() > 0;

            if (matchKw && matchCat && matchAvail) {
                results.add(b);
            }
        }

        logEvent("TRA CỨU SÁCH", "Tìm kiếm: kw='" + kw + "', thể loại='" + (hasCategory ? category : "Tất cả") + "' -> Tìm thấy " + results.size() + " kết quả.", true);
        return results;
    }

    @Override
    public Book getBookById(String bookId) throws RemoteException {
        return storage.getBookById(bookId);
    }

    /**
     * THUẬT TOÁN ĐỒNG BỘ HÓA MƯỢN SÁCH (CHỐNG MƯỢN TRÙNG / RACE CONDITION)
     *
     * Khi có 2 hay nhiều Client đồng thời gửi yêu cầu mượn cùng 1 cuốn sách:
     * - Cả 2 luồng sẽ cùng yêu cầu khóa độc quyền getLockForBook(bookId).
     * - Chỉ duy nhất 1 luồng được vào khối synchronized tại 1 thời điểm.
     * - Luồng vào trước kiểm tra availableQuantity > 0 -> Hợp lệ -> Giảm số lượng -> Ghi nhận mượn.
     * - Luồng vào sau kiểm tra availableQuantity == 0 -> Báo lỗi "Sách vừa được người khác mượn hết".
     * -> Đảm bảo tính toàn vẹn dữ liệu (Data Consistency) tuyệt đối.
     */
    @Override
    public ServiceResponse<BorrowRecord> borrowBook(String studentId, String studentName, String bookId, int borrowDays) throws RemoteException {
        if (studentId == null || studentId.trim().isEmpty()) {
            return ServiceResponse.failure("Mã sinh viên không được để trống.");
        }
        String sid = studentId.trim();

        // 1. Kiểm tra sinh viên có tồn tại trong cơ sở dữ liệu không
        Student student = storage.getStudentById(sid);
        if (student == null) {
            logEvent("MƯỢN SÁCH [TỪ CHỐI]", "MSSV '" + sid + "' không tồn tại trong CSDL thư viện", false);
            return ServiceResponse.failure("Mã sinh viên '" + sid + "' không tồn tại trong cơ sở dữ liệu!");
        }

        String finalStudentName = (student.getFullName() != null && !student.getFullName().trim().isEmpty())
                ? student.getFullName().trim()
                : ((studentName != null && !studentName.trim().isEmpty()) ? studentName.trim() : sid);

        // 2. Kiểm tra quy tắc 1: Nếu sinh viên có bất kỳ sách nào QUÁ HẠN -> KHÔNG cho mượn tiếp
        List<BorrowRecord> studentBorrows = getBorrowRecordsByStudent(sid);
        for (BorrowRecord r : studentBorrows) {
            if (BorrowRecord.STATUS_OVERDUE.equals(r.getStatus())) {
                String overdueMsg = String.format("Sinh viên %s (%s) đang có sách QUÁ HẠN chưa trả: '%s'! Quy định thư viện yêu cầu phải trả hết sách quá hạn trước khi mượn tiếp.",
                        finalStudentName, sid, r.getBookTitle());
                logEvent("MƯỢN SÁCH [TỪ CHỐI - QUÁ HẠN]", overdueMsg, false);
                return ServiceResponse.failure(overdueMsg);
            }
        }

        // 3. Kiểm tra quy tắc 2: Mỗi sinh viên chỉ được phép mượn 1 cuốn cho mỗi đầu sách
        for (BorrowRecord r : studentBorrows) {
            if (bookId.equalsIgnoreCase(r.getBookId()) && !BorrowRecord.STATUS_RETURNED.equals(r.getStatus())) {
                String dupMsg = String.format("Sinh viên %s (%s) hiện đang mượn đầu sách này rồi ('%s') và chưa trả! Mỗi sinh viên chỉ được phép mượn 1 cuốn cho mỗi đầu sách.",
                        finalStudentName, sid, r.getBookTitle());
                logEvent("MƯỢN SÁCH [TỪ CHỐI - TRÙNG ĐẦU SÁCH]", dupMsg, false);
                return ServiceResponse.failure(dupMsg);
            }
        }

        if (borrowDays <= 0 || borrowDays > 90) {
            return ServiceResponse.failure("Số ngày mượn phải từ 1 đến 90 ngày.");
        }

        // Lấy khóa chuyên biệt cho quyển sách này để kiểm soát tương tranh
        Object bookLock = getLockForBook(bookId);

        synchronized (bookLock) {
            Book book = storage.getBookById(bookId);
            if (book == null) {
                logEvent("MƯỢN SÁCH", "SV " + finalStudentName + " (" + sid + ") mượn sách không tồn tại: " + bookId, false);
                return ServiceResponse.failure("Không tìm thấy sách có mã " + bookId);
            }

            // Kiểm tra số lượng tồn kho khả dụng
            if (book.getAvailableQuantity() <= 0) {
                String failMsg = String.format("Sách '%s' hiện đã hết bản có sẵn hoặc vừa được độc giả khác mượn trước!", book.getTitle());
                logEvent("MƯỢN SÁCH [TRANH CHẤP]", "SV " + finalStudentName + " (" + sid + ") mượn hụt: " + book.getTitle() + " (Đã hết sách)", false);
                return ServiceResponse.failure(failMsg);
            }

            // Thực hiện trừ kho một cách an toàn (Atomic within critical section)
            book.setAvailableQuantity(book.getAvailableQuantity() - 1);
            storage.putBook(book);

            // Tạo phiếu mượn
            String recordId = "PM" + String.format("%05d", recordCounter.incrementAndGet());
            Date now = new Date();
            Calendar cal = Calendar.getInstance();
            cal.setTime(now);
            cal.add(Calendar.DAY_OF_MONTH, borrowDays);
            Date dueDate = cal.getTime();

            BorrowRecord record = new BorrowRecord(
                    recordId,
                    book.getId(),
                    book.getTitle(),
                    sid.toUpperCase(),
                    finalStudentName,
                    now,
                    dueDate
            );

            storage.putBorrowRecord(record);

            // Lưu trữ tuần tự hóa ra file
            storage.saveToFile();

            String successMsg = String.format("Mượn thành công sách '%s'. Hạn trả: %s (Mã phiếu: %s)",
                    book.getTitle(), record.getFormattedDueDate(), recordId);
            logEvent("MƯỢN SÁCH", "SV " + finalStudentName + " (" + sid + ") mượn thành công '" + book.getTitle() + "' (Còn lại: " + book.getAvailableQuantity() + ")", true);

            return ServiceResponse.success(successMsg, record);
        }
    }

    /**
     * TRẢ SÁCH
     * Thu hồi sách và hoàn trả số lượng khả dụng một cách đồng bộ.
     */
    @Override
    public ServiceResponse<BorrowRecord> returnBook(String recordId) throws RemoteException {
        BorrowRecord record = storage.getBorrowRecordById(recordId);
        if (record == null) {
            logEvent("TRẢ SÁCH", "Không tìm thấy mã phiếu mượn: " + recordId, false);
            return ServiceResponse.failure("Không tìm thấy phiếu mượn có mã: " + recordId);
        }

        if (BorrowRecord.STATUS_RETURNED.equals(record.getStatus())) {
            return ServiceResponse.failure("Phiếu mượn này đã được trả trước đó vào ngày " + record.getFormattedReturnDate());
        }

        Object bookLock = getLockForBook(record.getBookId());
        synchronized (bookLock) {
            record.setStatus(BorrowRecord.STATUS_RETURNED);
            record.setReturnDate(new Date());
            storage.putBorrowRecord(record);

            Book book = storage.getBookById(record.getBookId());
            if (book != null) {
                book.setAvailableQuantity(book.getAvailableQuantity() + 1);
                storage.putBook(book);
            }

            // Lưu trữ tuần tự hóa cập nhật
            storage.saveToFile();

            String msg = String.format("Đã trả sách '%s' thành công. Cảm ơn bạn!", record.getBookTitle());
            logEvent("TRẢ SÁCH", "SV " + record.getStudentName() + " (" + record.getStudentId() + ") đã trả sách '" + record.getBookTitle() + "'", true);
            return ServiceResponse.success(msg, record);
        }
    }

    @Override
    public List<BorrowRecord> getBorrowRecordsByStudent(String studentId) throws RemoteException {
        if (studentId == null || studentId.trim().isEmpty()) {
            return Collections.emptyList();
        }
        String sid = studentId.trim().toUpperCase();
        List<BorrowRecord> all = storage.getAllBorrowRecords();
        List<BorrowRecord> result = new ArrayList<>();
        for (BorrowRecord r : all) {
            if (sid.equalsIgnoreCase(r.getStudentId())) {
                result.add(r);
            }
        }
        // Sắp xếp theo ngày mượn mới nhất trước
        result.sort((a, b) -> b.getBorrowDate().compareTo(a.getBorrowDate()));
        return result;
    }

    @Override
    public List<BorrowRecord> getAllBorrowRecords() throws RemoteException {
        List<BorrowRecord> all = storage.getAllBorrowRecords();
        all.sort((a, b) -> b.getBorrowDate().compareTo(a.getBorrowDate()));
        return all;
    }

    @Override
    public Student getStudentById(String studentId) throws RemoteException {
        if (studentId == null || studentId.trim().isEmpty()) {
            return null;
        }
        Student s = storage.getStudentById(studentId.trim());
        if (s != null) {
            logEvent("TRA CỨU SINH VIÊN", "Tìm thấy sinh viên: " + s.getFullName() + " (MSSV: " + s.getId() + ")", true);
        } else {
            logEvent("TRA CỨU SINH VIÊN", "Không tìm thấy sinh viên có MSSV: " + studentId, false);
        }
        return s;
    }

    @Override
    public List<Student> getAllStudents() throws RemoteException {
        return storage.getAllStudents();
    }

    @Override
    public ServiceResponse<Book> addBook(Book book) throws RemoteException {
        if (book == null || book.getTitle() == null || book.getTitle().trim().isEmpty()) {
            return ServiceResponse.failure("Tên sách không được để trống.");
        }
        if (book.getId() == null || book.getId().trim().isEmpty()) {
            return ServiceResponse.failure("Mã sách không được để trống.");
        }

        synchronized (getLockForBook(book.getId())) {
            if (storage.getBookById(book.getId()) != null) {
                return ServiceResponse.failure("Mã sách '" + book.getId() + "' đã tồn tại!");
            }
            if (book.getTotalQuantity() <= 0) {
                book.setTotalQuantity(1);
            }
            book.setAvailableQuantity(book.getTotalQuantity());

            storage.putBook(book);
            storage.saveToFile();
            logEvent("THÊM SÁCH", "Đã thêm sách mới: [" + book.getId() + "] " + book.getTitle(), true);
            return ServiceResponse.success("Thêm sách mới thành công!", book);
        }
    }

    @Override
    public ServiceResponse<Book> updateBook(Book book) throws RemoteException {
        if (book == null || book.getId() == null) {
            return ServiceResponse.failure("Thông tin sách không hợp lệ.");
        }

        synchronized (getLockForBook(book.getId())) {
            Book existing = storage.getBookById(book.getId());
            if (existing == null) {
                return ServiceResponse.failure("Không tìm thấy sách mã: " + book.getId());
            }

            int activeBorrows = storage.getActiveBorrowCountForBook(book.getId());
            if (book.getTotalQuantity() < activeBorrows) {
                return ServiceResponse.failure("Tổng số lượng không thể nhỏ hơn số sách đang được mượn (" + activeBorrows + ").");
            }

            existing.setTitle(book.getTitle());
            existing.setAuthor(book.getAuthor());
            existing.setCategory(book.getCategory());
            existing.setIsbn(book.getIsbn());
            existing.setPublishYear(book.getPublishYear());
            existing.setTotalQuantity(book.getTotalQuantity());
            existing.setAvailableQuantity(book.getTotalQuantity() - activeBorrows);

            storage.putBook(existing);
            storage.saveToFile();
            logEvent("CẬP NHẬT SÁCH", "Đã cập nhật thông tin sách: [" + existing.getId() + "] " + existing.getTitle(), true);
            return ServiceResponse.success("Cập nhật thông tin sách thành công!", existing);
        }
    }

    @Override
    public ServiceResponse<Void> deleteBook(String bookId) throws RemoteException {
        synchronized (getLockForBook(bookId)) {
            Book book = storage.getBookById(bookId);
            if (book == null) {
                return ServiceResponse.failure("Không tìm thấy sách mã: " + bookId);
            }

            int activeBorrows = storage.getActiveBorrowCountForBook(bookId);
            if (activeBorrows > 0) {
                return ServiceResponse.failure("Không thể xóa sách đang có " + activeBorrows + " sinh viên mượn!");
            }

            storage.removeBook(bookId);
            storage.saveToFile();
            logEvent("XÓA SÁCH", "Đã xóa sách khỏi hệ thống: [" + bookId + "] " + book.getTitle(), true);
            return ServiceResponse.success("Đã xóa sách thành công!");
        }
    }

    @Override
    public List<String> getCategories() throws RemoteException {
        Set<String> categories = new TreeSet<>();
        for (Book b : storage.getAllBooks()) {
            if (b.getCategory() != null && !b.getCategory().trim().isEmpty()) {
                categories.add(b.getCategory().trim());
            }
        }
        return new ArrayList<>(categories);
    }

    @Override
    public void resetSampleData() throws RemoteException {
        storage.seedSampleData();
        storage.saveToFile();
        logEvent("HỆ THỐNG", "Đã khôi phục dữ liệu mẫu ban đầu.", true);
    }
}
