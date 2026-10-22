package com.library.common.model;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * Lớp cấu trúc dữ liệu lưu trữ toàn bộ hệ thống sách và phiếu mượn.
 * Được tuần tự hóa (Serialization) và giải tuần tự hóa (Deserialization)
 * trực tiếp ra/vào file nhị phân bằng ObjectOutputStream / ObjectInputStream.
 */
public class LibraryData implements Serializable {
    private static final long serialVersionUID = 1L;

    private Map<String, Book> books = new HashMap<>();
    private Map<String, BorrowRecord> borrowRecords = new HashMap<>();
    private Map<String, Student> students = new HashMap<>();

    public LibraryData() {
    }

    public LibraryData(Map<String, Book> books, Map<String, BorrowRecord> borrowRecords) {
        this.books = books;
        this.borrowRecords = borrowRecords;
        this.students = new HashMap<>();
    }

    public LibraryData(Map<String, Book> books, Map<String, BorrowRecord> borrowRecords, Map<String, Student> students) {
        this.books = books;
        this.borrowRecords = borrowRecords;
        this.students = (students != null) ? students : new HashMap<>();
    }

    public Map<String, Book> getBooks() {
        return books;
    }

    public void setBooks(Map<String, Book> books) {
        this.books = books;
    }

    public Map<String, BorrowRecord> getBorrowRecords() {
        return borrowRecords;
    }

    public void setBorrowRecords(Map<String, BorrowRecord> borrowRecords) {
        this.borrowRecords = borrowRecords;
    }

    public Map<String, Student> getStudents() {
        if (students == null) {
            students = new HashMap<>();
        }
        return students;
    }

    public void setStudents(Map<String, Student> students) {
        this.students = students;
    }
}
