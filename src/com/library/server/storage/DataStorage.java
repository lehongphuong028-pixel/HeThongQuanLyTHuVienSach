package com.library.server.storage;

import com.library.common.model.Book;
import com.library.common.model.BorrowRecord;
import com.library.common.model.LibraryData;
import com.library.common.model.Student;

import java.io.*;
import java.sql.*;
import java.util.*;
import java.util.Date;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tầng lưu trữ dữ liệu bền vững (Persistence Layer).
 * Tích hợp kết nối trực tiếp với CSDL MySQL (Laragon / XAMPP) qua JDBC,
 * đồng thời duy trì cơ chế Serialization ra file nhị phân (Bài 6) làm bản sao lưu an toàn.
 * Mọi thao tác Thêm / Sửa / Mượn / Trả sách đều được đồng bộ tức thời 2 chiều với MySQL!
 */
public class DataStorage {
    private static final String DATA_DIR = "data";
    private static final String DATA_FILE = DATA_DIR + File.separator + "library_data.dat";

    private final Map<String, Book> booksCache = new ConcurrentHashMap<>();
    private final Map<String, BorrowRecord> borrowRecordsCache = new ConcurrentHashMap<>();
    private final Map<String, Student> studentsCache = new ConcurrentHashMap<>();
    private final Object fileLock = new Object();

    private boolean isDatabaseAvailable = false;
    private boolean initialSyncDone = false;

    public DataStorage() {
        initStorage();
    }

    private void initStorage() {
        // 1. Kiểm tra kết nối tới MySQL Database
        System.out.println("[DataStorage] Đang kiểm tra kết nối tới MySQL Database (Laragon)...");
        isDatabaseAvailable = DatabaseConnection.testConnection();

        if (isDatabaseAvailable) {
            System.out.println("[DataStorage] [OK] Đã kết nối thành công tới CSDL MySQL: QuanLyThuVien!");
            syncFromDatabase();
            // Tự động sao lưu ra file serialization
            saveToFile();
        } else {
            System.err.println("[DataStorage] [CẢNH BÁO] Không thể kết nối tới MySQL Database trên cổng 3306.");
            System.err.println("[DataStorage] Chuyển sang chế độ chạy Offline dự phòng với file nhị phân: " + DATA_FILE);

            File dir = new File(DATA_DIR);
            if (!dir.exists()) {
                dir.mkdirs();
            }

            File file = new File(DATA_FILE);
            if (file.exists()) {
                loadFromFile();
            } else {
                System.out.println("[DataStorage] Khởi tạo dữ liệu mẫu ban đầu ra file...");
                seedSampleData();
                saveToFile();
            }
        }
    }

    /**
     * Đồng bộ nạp dữ liệu từ MySQL Database vào bộ nhớ cache.
     */
    public synchronized void syncFromDatabase() {
        try (Connection conn = DatabaseConnection.getConnection()) {
            // Nạp Sách
            booksCache.clear();
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT * FROM Sach")) {
                while (rs.next()) {
                    Book b = new Book(
                            rs.getString("MaSach"),
                            rs.getString("ISBN"),
                            rs.getString("TenSach"),
                            rs.getString("TacGia"),
                            rs.getString("TheLoai"),
                            rs.getInt("NamXuatBan"),
                            rs.getInt("SoLuongTong"),
                            rs.getInt("SoLuongCoSan")
                    );
                    booksCache.put(b.getId(), b);
                }
            }

            // Nạp Sinh viên
            studentsCache.clear();
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT * FROM SinhVien")) {
                while (rs.next()) {
                    Student s = new Student(
                            rs.getString("MaSinhVien"),
                            rs.getString("HoTen"),
                            rs.getString("Email"),
                            rs.getString("SoDienThoai"),
                            rs.getString("Lop"),
                            rs.getString("TrangThai")
                    );
                    studentsCache.put(s.getId(), s);
                }
            }

            // Nạp Phiếu mượn
            borrowRecordsCache.clear();
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT * FROM PhieuMuon ORDER BY NgayMuon DESC")) {
                while (rs.next()) {
                    Timestamp tsBorrow = rs.getTimestamp("NgayMuon");
                    Timestamp tsDue = rs.getTimestamp("HanTra");
                    Timestamp tsReturn = rs.getTimestamp("NgayTra");

                    BorrowRecord r = new BorrowRecord(
                            rs.getString("MaPhieu"),
                            rs.getString("MaSach"),
                            rs.getString("TenSach"),
                            rs.getString("MaSinhVien"),
                            rs.getString("TenSinhVien"),
                            tsBorrow != null ? new Date(tsBorrow.getTime()) : new Date(),
                            tsDue != null ? new Date(tsDue.getTime()) : new Date()
                    );
                    if (tsReturn != null) {
                        r.setReturnDate(new Date(tsReturn.getTime()));
                    }
                    r.setStatus(rs.getString("TrangThai"));
                    borrowRecordsCache.put(r.getId(), r);
                }
            }

            if (!initialSyncDone) {
                System.out.println(String.format("[DataStorage] Đã đồng bộ từ MySQL: %d đầu sách, %d sinh viên, %d phiếu mượn.",
                        booksCache.size(), studentsCache.size(), borrowRecordsCache.size()));
                initialSyncDone = true;
            }

        } catch (SQLException e) {
            System.err.println("[DataStorage] Lỗi khi đồng bộ từ MySQL: " + e.getMessage());
        }
    }

    // ============================================================
    // CÁC THAO TÁC VỚI SÁCH (Books)
    // ============================================================

    public List<Book> getAllBooks() {
        if (isDatabaseAvailable) {
            syncFromDatabase();
        }
        return new ArrayList<>(booksCache.values());
    }

    public Book getBookById(String bookId) {
        if (bookId == null) return null;
        if (isDatabaseAvailable) {
            String sql = "SELECT * FROM Sach WHERE MaSach = ?";
            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, bookId.trim());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        Book b = new Book(
                                rs.getString("MaSach"),
                                rs.getString("ISBN"),
                                rs.getString("TenSach"),
                                rs.getString("TacGia"),
                                rs.getString("TheLoai"),
                                rs.getInt("NamXuatBan"),
                                rs.getInt("SoLuongTong"),
                                rs.getInt("SoLuongCoSan")
                        );
                        booksCache.put(b.getId(), b);
                        return b;
                    }
                }
            } catch (SQLException e) {
                System.err.println("[DataStorage] Lỗi getBookById từ MySQL: " + e.getMessage());
            }
        }
        return booksCache.get(bookId.trim());
    }

    public void putBook(Book book) {
        if (book == null || book.getId() == null) return;
        booksCache.put(book.getId(), book);

        if (isDatabaseAvailable) {
            String sql = "INSERT INTO Sach (MaSach, ISBN, TenSach, TacGia, TheLoai, NamXuatBan, SoLuongTong, SoLuongCoSan) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?) "
                    + "ON DUPLICATE KEY UPDATE ISBN=VALUES(ISBN), TenSach=VALUES(TenSach), TacGia=VALUES(TacGia), "
                    + "TheLoai=VALUES(TheLoai), NamXuatBan=VALUES(NamXuatBan), SoLuongTong=VALUES(SoLuongTong), SoLuongCoSan=VALUES(SoLuongCoSan)";
            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, book.getId());
                ps.setString(2, book.getIsbn());
                ps.setString(3, book.getTitle());
                ps.setString(4, book.getAuthor());
                ps.setString(5, book.getCategory());
                ps.setInt(6, book.getPublishYear());
                ps.setInt(7, book.getTotalQuantity());
                ps.setInt(8, book.getAvailableQuantity());
                ps.executeUpdate();
            } catch (SQLException e) {
                System.err.println("[DataStorage] Lỗi putBook vào MySQL: " + e.getMessage());
            }
        }
        saveToFile();
    }

    public void removeBook(String bookId) {
        if (bookId == null) return;
        booksCache.remove(bookId);

        if (isDatabaseAvailable) {
            String sql = "DELETE FROM Sach WHERE MaSach = ?";
            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, bookId);
                ps.executeUpdate();
            } catch (SQLException e) {
                System.err.println("[DataStorage] Lỗi removeBook khỏi MySQL: " + e.getMessage());
            }
        }
        saveToFile();
    }

    // ============================================================
    // CÁC THAO TÁC VỚI PHIẾU MƯỢN (Borrow Records)
    // ============================================================

    public List<BorrowRecord> getAllBorrowRecords() {
        if (isDatabaseAvailable) {
            syncFromDatabase();
        }
        return new ArrayList<>(borrowRecordsCache.values());
    }

    public BorrowRecord getBorrowRecordById(String recordId) {
        if (recordId == null) return null;
        if (isDatabaseAvailable) {
            String sql = "SELECT * FROM PhieuMuon WHERE MaPhieu = ?";
            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, recordId.trim());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        Timestamp tsBorrow = rs.getTimestamp("NgayMuon");
                        Timestamp tsDue = rs.getTimestamp("HanTra");
                        Timestamp tsReturn = rs.getTimestamp("NgayTra");

                        BorrowRecord r = new BorrowRecord(
                                rs.getString("MaPhieu"),
                                rs.getString("MaSach"),
                                rs.getString("TenSach"),
                                rs.getString("MaSinhVien"),
                                rs.getString("TenSinhVien"),
                                tsBorrow != null ? new Date(tsBorrow.getTime()) : new Date(),
                                tsDue != null ? new Date(tsDue.getTime()) : new Date()
                        );
                        if (tsReturn != null) {
                            r.setReturnDate(new Date(tsReturn.getTime()));
                        }
                        r.setStatus(rs.getString("TrangThai"));
                        borrowRecordsCache.put(r.getId(), r);
                        return r;
                    }
                }
            } catch (SQLException e) {
                System.err.println("[DataStorage] Lỗi getBorrowRecordById từ MySQL: " + e.getMessage());
            }
        }
        return borrowRecordsCache.get(recordId.trim());
    }

    public void putBorrowRecord(BorrowRecord record) {
        if (record == null || record.getId() == null) return;
        borrowRecordsCache.put(record.getId(), record);

        if (isDatabaseAvailable) {
            String sql = "INSERT INTO PhieuMuon (MaPhieu, MaSinhVien, MaSach, TenSach, TenSinhVien, NgayMuon, HanTra, NgayTra, TrangThai) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) "
                    + "ON DUPLICATE KEY UPDATE MaSinhVien=VALUES(MaSinhVien), MaSach=VALUES(MaSach), "
                    + "TenSach=VALUES(TenSach), TenSinhVien=VALUES(TenSinhVien), NgayMuon=VALUES(NgayMuon), "
                    + "HanTra=VALUES(HanTra), NgayTra=VALUES(NgayTra), TrangThai=VALUES(TrangThai)";
            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, record.getId());
                ps.setString(2, record.getStudentId());
                ps.setString(3, record.getBookId());
                ps.setString(4, record.getBookTitle());
                ps.setString(5, record.getStudentName());
                ps.setTimestamp(6, record.getBorrowDate() != null ? new Timestamp(record.getBorrowDate().getTime()) : new Timestamp(System.currentTimeMillis()));
                ps.setTimestamp(7, record.getDueDate() != null ? new Timestamp(record.getDueDate().getTime()) : new Timestamp(System.currentTimeMillis()));
                ps.setTimestamp(8, record.getReturnDate() != null ? new Timestamp(record.getReturnDate().getTime()) : null);
                ps.setString(9, record.getStatus());
                ps.executeUpdate();
            } catch (SQLException e) {
                System.err.println("[DataStorage] Lỗi putBorrowRecord vào MySQL: " + e.getMessage());
            }
        }
        saveToFile();
    }

    public int getActiveBorrowCountForBook(String bookId) {
        int count = 0;
        for (BorrowRecord r : getAllBorrowRecords()) {
            if (bookId.equals(r.getBookId()) && !BorrowRecord.STATUS_RETURNED.equals(r.getStatus())) {
                count++;
            }
        }
        return count;
    }

    // ============================================================
    // CÁC THAO TÁC VỚI SINH VIÊN (Students)
    // ============================================================

    public Student getStudentById(String studentId) {
        if (studentId == null) return null;
        String key = studentId.trim();

        if (isDatabaseAvailable) {
            String sql = "SELECT * FROM SinhVien WHERE MaSinhVien = ? OR LOWER(MaSinhVien) = LOWER(?)";
            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, key);
                ps.setString(2, key);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        Student s = new Student(
                                rs.getString("MaSinhVien"),
                                rs.getString("HoTen"),
                                rs.getString("Email"),
                                rs.getString("SoDienThoai"),
                                rs.getString("Lop"),
                                rs.getString("TrangThai")
                        );
                        studentsCache.put(s.getId(), s);
                        return s;
                    }
                }
            } catch (SQLException e) {
                System.err.println("[DataStorage] Lỗi getStudentById từ MySQL: " + e.getMessage());
            }
        }

        Student s = studentsCache.get(key);
        if (s != null) return s;

        for (Student item : studentsCache.values()) {
            if (item.getId().equalsIgnoreCase(key)) {
                return item;
            }
        }
        return null;
    }

    public List<Student> getAllStudents() {
        if (isDatabaseAvailable) {
            syncFromDatabase();
        }
        return new ArrayList<>(studentsCache.values());
    }

    public void putStudent(Student s) {
        if (s == null || s.getId() == null) return;
        studentsCache.put(s.getId(), s);

        if (isDatabaseAvailable) {
            String sql = "INSERT INTO SinhVien (MaSinhVien, HoTen, Email, SoDienThoai, Lop, TrangThai) "
                    + "VALUES (?, ?, ?, ?, ?, ?) "
                    + "ON DUPLICATE KEY UPDATE HoTen=VALUES(HoTen), Email=VALUES(Email), "
                    + "SoDienThoai=VALUES(SoDienThoai), Lop=VALUES(Lop), TrangThai=VALUES(TrangThai)";
            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, s.getId());
                ps.setString(2, s.getFullName());
                ps.setString(3, s.getEmail());
                ps.setString(4, s.getPhone());
                ps.setString(5, s.getClassName());
                ps.setString(6, s.getStatus());
                ps.executeUpdate();
            } catch (SQLException e) {
                System.err.println("[DataStorage] Lỗi putStudent vào MySQL: " + e.getMessage());
            }
        }
        saveToFile();
    }

    // ============================================================
    // BÀI 6: TUẦN TỰ HÓA ĐỐI TƯỢNG (Serialization / Deserialization)
    // ============================================================

    public void loadFromFile() {
        synchronized (fileLock) {
            File file = new File(DATA_FILE);
            if (!file.exists()) return;

            try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file))) {
                LibraryData data = (LibraryData) ois.readObject();
                booksCache.clear();
                borrowRecordsCache.clear();
                studentsCache.clear();

                if (data.getBooks() != null) {
                    booksCache.putAll(data.getBooks());
                }
                if (data.getBorrowRecords() != null) {
                    borrowRecordsCache.putAll(data.getBorrowRecords());
                }
                if (data.getStudents() != null && !data.getStudents().isEmpty()) {
                    studentsCache.putAll(data.getStudents());
                } else {
                    seedStudents();
                }

                if (borrowRecordsCache.isEmpty()) {
                    seedBorrowRecords();
                }

                System.out.println("[DataStorage] Đã nạp từ file tuần tự hóa " + DATA_FILE + ": "
                        + booksCache.size() + " sách, " + studentsCache.size() + " sinh viên, "
                        + borrowRecordsCache.size() + " phiếu mượn.");
            } catch (Exception e) {
                System.err.println("[DataStorage] Lỗi khi nạp file serialization: " + e.getMessage());
            }
        }
    }

    public void saveToFile() {
        synchronized (fileLock) {
            try {
                File dir = new File(DATA_DIR);
                if (!dir.exists()) {
                    dir.mkdirs();
                }

                LibraryData data = new LibraryData(new HashMap<>(booksCache), new HashMap<>(borrowRecordsCache), new HashMap<>(studentsCache));
                try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(DATA_FILE))) {
                    oos.writeObject(data);
                    oos.flush();
                }
            } catch (IOException e) {
                System.err.println("[DataStorage] Lỗi ghi file serialization: " + e.getMessage());
            }
        }
    }

    public synchronized void seedSampleData() {
        booksCache.clear();
        borrowRecordsCache.clear();
        studentsCache.clear();

        addSeedBook(new Book("B001", "978-604-0-12345-1", "Lập trình mạng với Java", "PGS.TS. Nguyễn Văn Ba", "Mạng máy tính", 2023, 5, 4));
        addSeedBook(new Book("B002", "978-604-0-12345-2", "Giáo trình Mạng Máy Tính (Tanenbaum)", "Andrew S. Tanenbaum", "Mạng máy tính", 2022, 3, 2));
        addSeedBook(new Book("B003", "978-604-0-12345-3", "Hệ Điều Hành Hiện Đại", "Abraham Silberschatz", "Hệ điều hành", 2021, 4, 4));
        addSeedBook(new Book("B004", "978-604-0-12345-4", "Cấu Trúc Dữ Liệu & Giải Thuật Java", "Robert Lafore", "Khoa học máy tính", 2020, 5, 5));
        addSeedBook(new Book("B005", "978-604-0-12345-5", "An Toàn & Bảo Mật Hệ Thống Mạng", "William Stallings", "An toàn thông tin", 2023, 3, 2));
        addSeedBook(new Book("B006", "978-604-0-12345-6", "Thiết Kế Cơ Sở Dữ Liệu", "Ramez Elmasri", "Cơ sở dữ liệu", 2022, 4, 4));
        addSeedBook(new Book("B007", "978-604-0-12345-7", "Trí Tuệ Nhân Tạo: Cách Tiếp Cận Hiện Đại", "Stuart Russell & Peter Norvig", "Trí tuệ nhân tạo", 2024, 2, 2));
        addSeedBook(new Book("B008", "978-604-0-99999-9", "Chuyên đề Lập trình phân tán & RMI", "Bộ Môn Mạng Máy Tính", "Mạng máy tính", 2024, 1, 1));

        seedStudents();
        seedBorrowRecords();
    }

    private void addSeedBook(Book book) {
        booksCache.put(book.getId(), book);
    }

    public void seedStudents() {
        studentsCache.clear();
        addSeedStudent(new Student("2380602628", "Nguyễn Văn An", "an.nv@student.edu.vn", "0901234567", "CNTT-K22"));
        addSeedStudent(new Student("2380602629", "Trần Thị Bình", "binh.tt@student.edu.vn", "0912345678", "CNTT-K22"));
        addSeedStudent(new Student("2380602630", "Lê Hoàng Long", "long.lh@student.edu.vn", "0923456789", "KTPM-K21"));
        addSeedStudent(new Student("23806030", "Lê Hoàng Long", "long.lh@student.edu.vn", "0923456789", "KTPM-K21"));
        addSeedStudent(new Student("2380602621", "Phạm Quốc Dũng", "dung.pq@student.edu.vn", "0934567890", "CNTT-K23"));
        addSeedStudent(new Student("2380602622", "Hoàng Thị Em", "em.ht@student.edu.vn", "0945678901", "CNTT-K23"));
        addSeedStudent(new Student("2380602623", "Vũ Thị Phương", "phuong.vt@student.edu.vn", "0956789012", "CNTT-K23"));
        addSeedStudent(new Student("2380602624", "Đỗ Văn Quân", "quan.dv@student.edu.vn", "0967890123", "CNTT-K23"));
        addSeedStudent(new Student("2380602625", "Bùi Thị Lan", "lan.bt@student.edu.vn", "0978901234", "HTTT-K23"));
        addSeedStudent(new Student("2380602626", "Ngô Minh Tú", "tu.nm@student.edu.vn", "0989012345", "HTTT-K23"));
        addSeedStudent(new Student("2380602627", "Đinh Thị Xuân", "xuan.dt@student.edu.vn", "0990123456", "KTPM-K22"));

        addSeedStudent(new Student("SV001", "Nguyễn Văn An", "an.nv@student.edu.vn", "0901234567", "CNTT-K22"));
        addSeedStudent(new Student("SV002", "Trần Thị Bình", "binh.tt@student.edu.vn", "0912345678", "CNTT-K22"));
        addSeedStudent(new Student("SV003", "Lê Hoàng Long", "long.lh@student.edu.vn", "0923456789", "KTPM-K21"));
        addSeedStudent(new Student("SV004", "Phạm Minh Đức", "duc.pm@student.edu.vn", "0934567890", "CNTT-K22"));
        addSeedStudent(new Student("SV005", "Hoàng Thị Mai", "mai.ht@student.edu.vn", "0945678901", "CNTT-K22"));
        addSeedStudent(new Student("SV006", "Đỗ Tuấn Anh", "anh.dt@student.edu.vn", "0956789012", "CNTT-K22"));
        addSeedStudent(new Student("SV007", "Bùi Quỳnh Nga", "nga.bq@student.edu.vn", "0967890123", "CNTT-K22"));
        addSeedStudent(new Student("SV008", "Vũ Hải Đăng", "dang.vh@student.edu.vn", "0978901234", "CNTT-K22"));
        addSeedStudent(new Student("SV009", "Ngô Thảo Vy", "vy.nt@student.edu.vn", "0989012345", "CNTT-K22"));
        addSeedStudent(new Student("SV010", "Đặng Gia Huy", "huy.dg@student.edu.vn", "0990123456", "CNTT-K22"));
    }

    private void addSeedStudent(Student student) {
        studentsCache.put(student.getId(), student);
    }

    public void seedBorrowRecords() {
        long dayMs = 86400000L;
        Date now = new Date();

        BorrowRecord r1 = new BorrowRecord(
                "PM00001", "B001", "Lập trình mạng với Java",
                "2380602628", "Nguyễn Văn An",
                new Date(now.getTime() - 5L * dayMs),
                new Date(now.getTime() + 9L * dayMs)
        );
        borrowRecordsCache.put(r1.getId(), r1);

        BorrowRecord r2 = new BorrowRecord(
                "PM00002", "B002", "Giáo trình Mạng Máy Tính (Tanenbaum)",
                "2380602630", "Lê Hoàng Long",
                new Date(now.getTime() - 17L * dayMs),
                new Date(now.getTime() - 3L * dayMs)
        );
        borrowRecordsCache.put(r2.getId(), r2);

        BorrowRecord r3 = new BorrowRecord(
                "PM00003", "B005", "An Toàn & Bảo Mật Hệ Thống Mạng",
                "2380602629", "Trần Thị Bình",
                new Date(now.getTime() - 2L * dayMs),
                new Date(now.getTime() + 12L * dayMs)
        );
        borrowRecordsCache.put(r3.getId(), r3);
    }
}
