package com.library.client.gui;

import com.library.common.model.Book;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

/**
 * TableModel hiển thị danh sách sách trên giao diện Swing.
 */
public class BookTableModel extends AbstractTableModel {
    private final String[] columnNames = {
            "Mã sách", "ISBN", "Tên sách", "Tác giả", "Thể loại", "Năm XB", "Tổng số", "Còn lại", "Tình trạng"
    };

    private List<Book> books = new ArrayList<>();

    public void setBooks(List<Book> books) {
        this.books = (books != null) ? books : new ArrayList<>();
        fireTableDataChanged();
    }

    public Book getBookAt(int rowIndex) {
        if (rowIndex >= 0 && rowIndex < books.size()) {
            return books.get(rowIndex);
        }
        return null;
    }

    @Override
    public int getRowCount() {
        return books.size();
    }

    @Override
    public int getColumnCount() {
        return columnNames.length;
    }

    @Override
    public String getColumnName(int column) {
        return columnNames[column];
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Book b = books.get(rowIndex);
        switch (columnIndex) {
            case 0: return b.getId();
            case 1: return b.getIsbn();
            case 2: return b.getTitle();
            case 3: return b.getAuthor();
            case 4: return b.getCategory();
            case 5: return b.getPublishYear();
            case 6: return b.getTotalQuantity();
            case 7: return b.getAvailableQuantity();
            case 8: return b.isAvailable() ? "Còn sách (" + b.getAvailableQuantity() + ")" : "HẾT SÁCH";
            default: return "";
        }
    }

    @Override
    public Class<?> getColumnClass(int columnIndex) {
        if (columnIndex == 5 || columnIndex == 6 || columnIndex == 7) {
            return Integer.class;
        }
        return String.class;
    }
}
