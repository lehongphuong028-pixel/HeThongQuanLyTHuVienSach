package com.library.common.model;

import java.io.Serializable;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * Lớp đại diện cho một phiếu mượn sách.
 * Implements Serializable để truyền qua RMI và lưu trữ tuần tự hóa.
 */
public class BorrowRecord implements Serializable {
    private static final long serialVersionUID = 1L;

    public static final String STATUS_BORROWING = "BORROWING"; // Đang mượn
    public static final String STATUS_RETURNED = "RETURNED";   // Đã trả
    public static final String STATUS_OVERDUE = "OVERDUE";     // Quá hạn

    private String id;
    private String bookId;
    private String bookTitle;
    private String studentId;
    private String studentName;
    private Date borrowDate;
    private Date dueDate;
    private Date returnDate;
    private String status;

    public BorrowRecord() {
    }

    public BorrowRecord(String id, String bookId, String bookTitle, String studentId, String studentName, Date borrowDate, Date dueDate) {
        this.id = id;
        this.bookId = bookId;
        this.bookTitle = bookTitle;
        this.studentId = studentId;
        this.studentName = studentName;
        this.borrowDate = borrowDate;
        this.dueDate = dueDate;
        this.returnDate = null;
        this.status = STATUS_BORROWING;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getBookId() {
        return bookId;
    }

    public void setBookId(String bookId) {
        this.bookId = bookId;
    }

    public String getBookTitle() {
        return bookTitle;
    }

    public void setBookTitle(String bookTitle) {
        this.bookTitle = bookTitle;
    }

    public String getStudentId() {
        return studentId;
    }

    public void setStudentId(String studentId) {
        this.studentId = studentId;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public Date getBorrowDate() {
        return borrowDate;
    }

    public void setBorrowDate(Date borrowDate) {
        this.borrowDate = borrowDate;
    }

    public Date getDueDate() {
        return dueDate;
    }

    public void setDueDate(Date dueDate) {
        this.dueDate = dueDate;
    }

    public Date getReturnDate() {
        return returnDate;
    }

    public void setReturnDate(Date returnDate) {
        this.returnDate = returnDate;
    }

    public String getStatus() {
        // Tự động kiểm tra quá hạn nếu chưa trả
        if (STATUS_BORROWING.equals(status) && dueDate != null && new Date().after(dueDate)) {
            return STATUS_OVERDUE;
        }
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getFormattedBorrowDate() {
        return formatDate(borrowDate);
    }

    public String getFormattedDueDate() {
        return formatDate(dueDate);
    }

    public String getFormattedReturnDate() {
        return formatDate(returnDate);
    }

    public String getStatusDisplay() {
        String currentStatus = getStatus();
        switch (currentStatus) {
            case STATUS_BORROWING:
                return "Đang mượn";
            case STATUS_RETURNED:
                return "Đã trả";
            case STATUS_OVERDUE:
                return "Quá hạn";
            default:
                return currentStatus;
        }
    }

    private String formatDate(Date d) {
        if (d == null) return "-";
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm");
        return sdf.format(d);
    }

    @Override
    public String toString() {
        return String.format("Phiếu [%s] SV: %s (%s) - Sách: %s - Trạng thái: %s",
                id, studentName, studentId, bookTitle, getStatusDisplay());
    }
}
