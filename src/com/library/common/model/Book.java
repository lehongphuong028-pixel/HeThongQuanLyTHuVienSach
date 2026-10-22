package com.library.common.model;

import java.io.Serializable;
import java.util.Objects;

/**
 * Lớp đại diện cho một quyển sách trong hệ thống thư viện.
 * Implements Serializable để có thể truyền qua mạng bằng Java RMI
 * và lưu trữ nhị phân bằng ObjectOutputStream/ObjectInputStream.
 */
public class Book implements Serializable {
    private static final long serialVersionUID = 1L;

    private String id;
    private String isbn;
    private String title;
    private String author;
    private String category;
    private int publishYear;
    private int totalQuantity;
    private int availableQuantity;

    public Book() {
    }

    public Book(String id, String isbn, String title, String author, String category, int publishYear, int totalQuantity, int availableQuantity) {
        this.id = id;
        this.isbn = isbn;
        this.title = title;
        this.author = author;
        this.category = category;
        this.publishYear = publishYear;
        this.totalQuantity = totalQuantity;
        this.availableQuantity = availableQuantity;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getIsbn() {
        return isbn;
    }

    public void setIsbn(String isbn) {
        this.isbn = isbn;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public int getPublishYear() {
        return publishYear;
    }

    public void setPublishYear(int publishYear) {
        this.publishYear = publishYear;
    }

    public int getTotalQuantity() {
        return totalQuantity;
    }

    public void setTotalQuantity(int totalQuantity) {
        this.totalQuantity = totalQuantity;
    }

    public int getAvailableQuantity() {
        return availableQuantity;
    }

    public void setAvailableQuantity(int availableQuantity) {
        this.availableQuantity = availableQuantity;
    }

    public boolean isAvailable() {
        return availableQuantity > 0;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Book book = (Book) o;
        return Objects.equals(id, book.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return String.format("[%s] %s - %s (%d/%d bản có sẵn)", id, title, author, availableQuantity, totalQuantity);
    }
}
