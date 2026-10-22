package com.library.common.service;

import com.library.common.model.Book;
import com.library.common.model.BorrowRecord;
import com.library.common.model.ServiceResponse;
import com.library.common.model.Student;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

/**
 * Interface từ xa (RMI Remote Interface) quy định các phương thức dịch vụ
 * mà Client có thể gọi từ xa đến Server thông qua Java RMI.
 * Tất cả phương thức bắt buộc phải khai báo throws RemoteException.
 */
public interface ILibraryService extends Remote {

    /**
     * Lấy toàn bộ danh sách sách trong thư viện.
     */
    List<Book> getAllBooks() throws RemoteException;

    /**
     * Tìm kiếm sách theo từ khóa (tiêu đề, tác giả, ISBN), thể loại và tình trạng còn sách.
     *
     * @param keyword       Từ khóa tìm kiếm (có thể rỗng hoặc null)
     * @param category      Thể loại sách (có thể rỗng hoặc "Tất cả")
     * @param onlyAvailable Chỉ lấy các sách có availableQuantity > 0
     */
    List<Book> searchBooks(String keyword, String category, boolean onlyAvailable) throws RemoteException;

    /**
     * Lấy thông tin chi tiết một cuốn sách theo mã ID.
     */
    Book getBookById(String bookId) throws RemoteException;

    /**
     * Mượn sách.
     * Được kiểm soát tương tranh chặt chẽ (concurrency control) trên Server:
     * Đảm bảo không cho 2 độc giả mượn trùng 1 quyển cùng lúc khi số lượng tồn kho chỉ còn 1.
     *
     * @param studentId   Mã số sinh viên
     * @param studentName Họ tên sinh viên
     * @param bookId      Mã sách cần mượn
     * @param borrowDays  Số ngày mượn
     */
    ServiceResponse<BorrowRecord> borrowBook(String studentId, String studentName, String bookId, int borrowDays) throws RemoteException;

    /**
     * Trả sách đã mượn.
     * Cập nhật trạng thái phiếu mượn sang RETURNED và hoàn trả số lượng khả dụng cho sách.
     *
     * @param recordId Mã phiếu mượn
     */
    ServiceResponse<BorrowRecord> returnBook(String recordId) throws RemoteException;

    /**
     * Lấy danh sách phiếu mượn của một sinh viên cụ thể.
     */
    List<BorrowRecord> getBorrowRecordsByStudent(String studentId) throws RemoteException;

    /**
     * Tra cứu thông tin sinh viên theo mã số sinh viên (MSSV).
     */
    Student getStudentById(String studentId) throws RemoteException;

    /**
     * Lấy danh sách toàn bộ sinh viên trong hệ thống.
     */
    List<Student> getAllStudents() throws RemoteException;

    /**
     * Lấy toàn bộ lịch sử phiếu mượn trong hệ thống (dành cho thủ thư).
     */
    List<BorrowRecord> getAllBorrowRecords() throws RemoteException;

    /**
     * Thêm một cuốn sách mới vào kho thư viện.
     */
    ServiceResponse<Book> addBook(Book book) throws RemoteException;

    /**
     * Cập nhật thông tin một cuốn sách.
     */
    ServiceResponse<Book> updateBook(Book book) throws RemoteException;

    /**
     * Xóa một cuốn sách khỏi thư viện (nếu không có ai đang mượn).
     */
    ServiceResponse<Void> deleteBook(String bookId) throws RemoteException;

    /**
     * Lấy danh sách tất cả các thể loại sách hiện có.
     */
    List<String> getCategories() throws RemoteException;

    /**
     * Khôi phục dữ liệu mẫu ban đầu (phục vụ demo và kiểm thử).
     */
    void resetSampleData() throws RemoteException;
}
