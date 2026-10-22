package com.library.server.gui;

import com.library.common.model.Book;
import com.library.common.model.BorrowRecord;
import com.library.server.service.LibraryServiceImpl;
import com.library.server.storage.DataStorage;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

/**
 * Giao diện giám sát máy chủ RMI hiện đại (Modern Server Monitor Dashboard).
 * Tích hợp Animation nhịp tim (Pulsing Heartbeat), đồng hồ thời gian thực (Uptime),
 * thanh giám sát RAM JVM, thẻ thống kê KPI động, và phân tách 3 Tab chuyên sâu:
 * 1. Giám sát thời gian thực & Nhật ký cuộc gọi RMI
 * 2. Kho dữ liệu máy chủ (Live Data Storage Viewer)
 * 3. Kiểm soát Khóa phân đoạn đồng bộ (Concurrency Lock Monitor)
 *
 * Tương thích 100% Java 8 Swing và mọi phiên bản NetBeans.
 */
public class ServerMonitorFrame extends JFrame implements LibraryServiceImpl.ServerLogListener {
    private final LibraryServiceImpl service;
    private final DataStorage storage;
    private final int port;
    private final String serviceName;
    private final long serverStartTime;

    // Animation nhịp tim cho trạng thái Server
    private float pulseAlpha = 0.5f;
    private boolean pulseGrowing = true;
    private Timer pulseTimer;

    // Header Components
    private JLabel lblUptime;
    private JProgressBar ramProgressBar;
    private JLabel lblRamText;

    // KPI Cards
    private JLabel lblBookCountVal;
    private JLabel lblActiveLoansVal;
    private JLabel lblTotalRequestsVal;
    private JLabel lblLockCountVal;
    private int totalRequestsCount = 0;

    // Tab 1: Logs
    private DefaultTableModel logTableModel;
    private JTable logTable;
    private TableRowSorter<DefaultTableModel> logSorter;
    private JTextField txtSearchLog;
    private JCheckBox chkAutoScroll;
    private int highlightedRow = -1;

    // Tab 2: Storage Viewer
    private DefaultTableModel serverBooksTableModel;
    private JTable tblServerBooks;
    private DefaultTableModel serverBorrowsTableModel;
    private JTable tblServerBorrows;
    private TableRowSorter<DefaultTableModel> serverBooksSorter;
    private JTextField txtSearchServerBooks;

    // Tab 3: Lock Monitor
    private DefaultTableModel lockTableModel;
    private JTable tblLocks;

    public ServerMonitorFrame(LibraryServiceImpl service, DataStorage storage, int port, String serviceName) {
        this.service = service;
        this.storage = storage;
        this.port = port;
        this.serviceName = serviceName;
        this.serverStartTime = System.currentTimeMillis();

        setTitle("MÁY CHỦ QUẢN LÝ THƯ VIỆN - RMI SERVER DASHBOARD PRO");
        setSize(1100, 720);
        setMinimumSize(new Dimension(950, 600));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        initUI();
        initTimers();

        service.addLogListener(this);
        updateStatistics();
        refreshStorageTab();
        refreshLockTab();
    }

    private void initUI() {
        setLayout(new BorderLayout(0, 0));

        // ================= 1. HEADER PANEL (Gradient Navy + Pulsing Dot) =================
        JPanel topHeader = new JPanel(new BorderLayout(15, 10)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                GradientPaint gp = new GradientPaint(0, 0, new Color(15, 23, 42), getWidth(), 0, new Color(30, 58, 138));
                g2.setPaint(gp);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        topHeader.setBorder(new EmptyBorder(14, 20, 14, 20));

        // Header Left: Tiêu đề & URL RMI
        JPanel headerLeft = new JPanel(new GridLayout(2, 1, 3, 3));
        headerLeft.setOpaque(false);

        JLabel lblTitle = new JLabel("HỆ THỐNG MÁY CHỦ QUẢN LÝ THƯ VIỆN - JAVA RMI");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 19));
        lblTitle.setForeground(Color.WHITE);

        JLabel lblEndpoint = new JLabel("Dịch vụ RMI: rmi://localhost:" + port + "/" + serviceName + " | Tuần tự hóa: data/library_data.dat");
        lblEndpoint.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblEndpoint.setForeground(new Color(191, 219, 254));

        headerLeft.add(lblTitle);
        headerLeft.add(lblEndpoint);
        topHeader.add(headerLeft, BorderLayout.WEST);

        // Header Right: Pulsing Status + Uptime & RAM
        JPanel headerRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 2));
        headerRight.setOpaque(false);

        // Uptime & RAM Widget
        JPanel systemWidget = new JPanel(new GridLayout(2, 1, 2, 2));
        systemWidget.setOpaque(false);

        lblUptime = new JLabel("Thời gian chạy: 00:00:00");
        lblUptime.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblUptime.setForeground(new Color(226, 232, 240));

        JPanel ramPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        ramPanel.setOpaque(false);
        lblRamText = new JLabel("JVM RAM: -- MB");
        lblRamText.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblRamText.setForeground(new Color(148, 163, 184));

        ramProgressBar = new JProgressBar(0, 100);
        ramProgressBar.setPreferredSize(new Dimension(80, 10));
        ramProgressBar.setForeground(new Color(34, 197, 94));
        ramProgressBar.setBackground(new Color(51, 65, 85));
        ramProgressBar.setBorderPainted(false);

        ramPanel.add(lblRamText);
        ramPanel.add(ramProgressBar);

        systemWidget.add(lblUptime);
        systemWidget.add(ramPanel);
        headerRight.add(systemWidget);

        // Pulsing Status Dot Component
        JPanel pulsingBadge = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 4)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();

                // Nền viên thuốc
                g2.setColor(new Color(6, 78, 59, 180));
                g2.fillRoundRect(0, 0, w, h, h, h);
                g2.setColor(new Color(52, 211, 153));
                g2.drawRoundRect(0, 0, w - 1, h - 1, h, h);

                // Vòng sáng breathing halo
                int dotX = 14;
                int dotY = h / 2;
                int haloR = 10;
                int alpha = (int) (pulseAlpha * 255);
                g2.setColor(new Color(52, 211, 153, Math.max(0, Math.min(255, alpha))));
                g2.fillOval(dotX - haloR, dotY - haloR, haloR * 2, haloR * 2);

                // Chấm tròn trung tâm
                g2.setColor(Color.WHITE);
                g2.fillOval(dotX - 4, dotY - 4, 8, 8);

                g2.dispose();
            }
        };
        pulsingBadge.setOpaque(false);
        pulsingBadge.setPreferredSize(new Dimension(160, 32));

        JLabel lblOnline = new JLabel("       ONLINE (P: " + port + ")");
        lblOnline.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblOnline.setForeground(new Color(209, 250, 229));
        pulsingBadge.add(lblOnline);
        headerRight.add(pulsingBadge);

        topHeader.add(headerRight, BorderLayout.EAST);
        add(topHeader, BorderLayout.NORTH);

        // ================= 2. MAIN CENTER: STATS CARDS + TABBED PANE =================
        JPanel mainContainer = new JPanel(new BorderLayout(10, 10));
        mainContainer.setBackground(new Color(248, 250, 252));
        mainContainer.setBorder(new EmptyBorder(12, 16, 12, 16));

        // KPI Stats Bar (4 thẻ hiện đại)
        JPanel statsBar = new JPanel(new GridLayout(1, 4, 14, 0));
        statsBar.setOpaque(false);
        statsBar.setBorder(new EmptyBorder(0, 0, 8, 0));

        lblBookCountVal = createStatCard(statsBar, "TỔNG SỐ ĐẦU SÁCH", "0 cuốn", "Trong kho dữ liệu", new Color(37, 99, 235));
        lblActiveLoansVal = createStatCard(statsBar, "ĐANG CHO MƯỢN", "0 cuốn", "Đang được sinh viên giữ", new Color(234, 88, 12));
        lblTotalRequestsVal = createStatCard(statsBar, "TỔNG LƯỢT GỌI RMI", "0", "Yêu cầu từ các máy trạm", new Color(16, 185, 129));
        lblLockCountVal = createStatCard(statsBar, "KHÓA ĐỒNG BỘ", "8 khóa", "Khóa phân đoạn bảo vệ", new Color(139, 92, 246));

        mainContainer.add(statsBar, BorderLayout.NORTH);

        // Tabbed Pane trung tâm
        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new Font("Segoe UI", Font.BOLD, 13));

        tabbedPane.addTab("  Nhật Ký Yêu Cầu RMI Thời Gian Thực  ", createLogTab());
        tabbedPane.addTab("  Kho Sách & Phiếu Mượn Máy Chủ  ", createStorageTab());
        tabbedPane.addTab("  Kiểm Soát Khóa Phân Đoạn (Concurrency Lock)  ", createLockTab());

        mainContainer.add(tabbedPane, BorderLayout.CENTER);
        add(mainContainer, BorderLayout.CENTER);

        // ================= 3. BOTTOM BAR: Server Controls =================
        JPanel bottomBar = new JPanel(new BorderLayout());
        bottomBar.setBackground(Color.WHITE);
        bottomBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(226, 232, 240)),
                new EmptyBorder(8, 16, 8, 16)
        ));

        JLabel lblHint = new JLabel("Trạng thái máy chủ: Đang lắng nghe yêu cầu từ xa. Tất cả giao dịch đều được ghi chép tự động.");
        lblHint.setFont(new Font("Segoe UI", Font.ITALIC, 12));
        lblHint.setForeground(new Color(100, 116, 139));
        bottomBar.add(lblHint, BorderLayout.WEST);

        JPanel btnGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnGroup.setOpaque(false);

        JButton btnSaveStorage = new JButton("Lưu Dữ Liệu Ra Đĩa (Save to Disk)");
        btnSaveStorage.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        btnSaveStorage.setFocusPainted(false);
        btnSaveStorage.addActionListener(e -> {
            try {
                storage.saveToFile();
                JOptionPane.showMessageDialog(this, "Đã lưu toàn bộ dữ liệu tuần tự hóa ra file nhị phân thành công!", "Thông Báo", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Lỗi khi lưu: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
            }
        });

        JButton btnResetData = new JButton("Khôi Phục Dữ Liệu Mẫu (Reset Sample)");
        btnResetData.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        btnResetData.setFocusPainted(false);
        btnResetData.addActionListener(e -> {
            int confirm = JOptionPane.showConfirmDialog(this,
                    "Bạn có chắc muốn đặt lại toàn bộ danh mục sách và phiếu mượn về dữ liệu ban đầu không?",
                    "Xác Nhận Đặt Lại Dữ Liệu", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                try {
                    service.resetSampleData();
                    updateStatistics();
                    refreshStorageTab();
                    refreshLockTab();
                    JOptionPane.showMessageDialog(this, "Đã khôi phục dữ liệu mẫu thành công!");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "Lỗi: " + ex.getMessage());
                }
            }
        });

        JButton btnClearLog = new JButton("Xóa Màn Hình Log");
        btnClearLog.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        btnClearLog.setFocusPainted(false);
        btnClearLog.addActionListener(e -> {
            logTableModel.setRowCount(0);
            highlightedRow = -1;
        });

        btnGroup.add(btnSaveStorage);
        btnGroup.add(btnResetData);
        btnGroup.add(btnClearLog);
        bottomBar.add(btnGroup, BorderLayout.EAST);

        add(bottomBar, BorderLayout.SOUTH);
    }

    // --- Tab 1: Nhật ký gọi hàm từ xa ---
    private JPanel createLogTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBackground(Color.WHITE);
        panel.setBorder(new EmptyBorder(10, 10, 10, 10));

        // Thanh công cụ lọc log
        JPanel filterBar = new JPanel(new BorderLayout(10, 0));
        filterBar.setOpaque(false);
        filterBar.setBorder(new EmptyBorder(0, 0, 8, 0));

        JPanel searchBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchBox.setOpaque(false);
        JLabel lblSearch = new JLabel("Tìm trong Log:");
        lblSearch.setFont(new Font("Segoe UI", Font.BOLD, 12));

        txtSearchLog = new JTextField(22);
        txtSearchLog.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        txtSearchLog.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filterLogs(); }
            @Override public void removeUpdate(DocumentEvent e) { filterLogs(); }
            @Override public void changedUpdate(DocumentEvent e) { filterLogs(); }
        });

        chkAutoScroll = new JCheckBox("Tự động cuộn theo log mới", true);
        chkAutoScroll.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        chkAutoScroll.setOpaque(false);

        searchBox.add(lblSearch);
        searchBox.add(txtSearchLog);
        searchBox.add(chkAutoScroll);
        filterBar.add(searchBox, BorderLayout.WEST);

        JLabel lblCount = new JLabel("Lưu trữ tối đa 200 sự kiện gần nhất");
        lblCount.setFont(new Font("Segoe UI", Font.ITALIC, 11));
        lblCount.setForeground(new Color(148, 163, 184));
        filterBar.add(lblCount, BorderLayout.EAST);

        panel.add(filterBar, BorderLayout.NORTH);

        // Bảng log
        String[] columns = {"Thời gian", "Hành động", "Chi tiết yêu cầu từ xa (Remote Method)", "Trạng thái"};
        logTableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        logSorter = new TableRowSorter<>(logTableModel);
        logTable = new JTable(logTableModel);
        logTable.setRowSorter(logSorter);
        logTable.setRowHeight(28);
        logTable.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        logTable.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        logTable.getTableHeader().setBackground(new Color(241, 245, 249));
        logTable.setSelectionBackground(new Color(224, 231, 255));
        logTable.setSelectionForeground(new Color(30, 41, 59));

        logTable.getColumnModel().getColumn(0).setPreferredWidth(90);
        logTable.getColumnModel().getColumn(1).setPreferredWidth(160);
        logTable.getColumnModel().getColumn(2).setPreferredWidth(560);
        logTable.getColumnModel().getColumn(3).setPreferredWidth(110);

        // Renderer cho trạng thái dạng badge bo tròn
        logTable.getColumnModel().getColumn(3).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setHorizontalAlignment(SwingConstants.CENTER);
                String val = (value != null) ? value.toString() : "";
                if ("THÀNH CÔNG".equals(val)) {
                    setForeground(new Color(22, 163, 74));
                    setFont(getFont().deriveFont(Font.BOLD));
                } else {
                    setForeground(new Color(220, 38, 38));
                    setFont(getFont().deriveFont(Font.BOLD));
                }
                return c;
            }
        });

        // Renderer cột Hành động với màu nhấn nổi bật
        logTable.getColumnModel().getColumn(1).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setFont(getFont().deriveFont(Font.BOLD));
                String action = (value != null) ? value.toString() : "";
                if (action.contains("MƯỢN")) {
                    setForeground(new Color(37, 99, 235));
                } else if (action.contains("TRẢ")) {
                    setForeground(new Color(13, 148, 136));
                } else if (action.contains("TRA CỨU") || action.contains("TÌM")) {
                    setForeground(new Color(100, 116, 139));
                } else if (action.contains("THÊM")) {
                    setForeground(new Color(22, 163, 74));
                } else if (action.contains("XÓA")) {
                    setForeground(new Color(220, 38, 38));
                } else {
                    setForeground(new Color(30, 41, 59));
                }
                return c;
            }
        });

        JScrollPane scrollPane = new JScrollPane(logTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(new Color(226, 232, 240)));
        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
    }

    // --- Tab 2: Kho sách & Phiếu mượn trên server ---
    private JPanel createStorageTab() {
        JPanel panel = new JPanel(new GridLayout(2, 1, 0, 10));
        panel.setBackground(Color.WHITE);
        panel.setBorder(new EmptyBorder(10, 10, 10, 10));

        // Bảng Sách phía trên
        JPanel bookSection = new JPanel(new BorderLayout(6, 6));
        bookSection.setOpaque(false);

        JPanel bookHeader = new JPanel(new BorderLayout());
        bookHeader.setOpaque(false);
        JLabel lblBookTitle = new JLabel("DANH MỤC SÁCH TRONG KHO DỮ LIỆU BỀN VỮNG (DATA STORAGE)");
        lblBookTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblBookTitle.setForeground(new Color(30, 41, 59));

        JPanel searchBookBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        searchBookBox.setOpaque(false);
        txtSearchServerBooks = new JTextField(18);
        txtSearchServerBooks.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        txtSearchServerBooks.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filterServerBooks(); }
            @Override public void removeUpdate(DocumentEvent e) { filterServerBooks(); }
            @Override public void changedUpdate(DocumentEvent e) { filterServerBooks(); }
        });
        searchBookBox.add(new JLabel("Lọc nhanh sách:"));
        searchBookBox.add(txtSearchServerBooks);

        bookHeader.add(lblBookTitle, BorderLayout.WEST);
        bookHeader.add(searchBookBox, BorderLayout.EAST);
        bookSection.add(bookHeader, BorderLayout.NORTH);

        String[] bookCols = {"Mã Sách", "ISBN", "Tên Sách", "Tác Giả", "Thể Loại", "Tổng Số", "Còn Lại"};
        serverBooksTableModel = new DefaultTableModel(bookCols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        serverBooksSorter = new TableRowSorter<>(serverBooksTableModel);
        tblServerBooks = new JTable(serverBooksTableModel);
        tblServerBooks.setRowSorter(serverBooksSorter);
        tblServerBooks.setRowHeight(25);
        tblServerBooks.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        tblServerBooks.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        tblServerBooks.getTableHeader().setBackground(new Color(241, 245, 249));

        bookSection.add(new JScrollPane(tblServerBooks), BorderLayout.CENTER);
        panel.add(bookSection);

        // Bảng Phiếu mượn phía dưới
        JPanel borrowSection = new JPanel(new BorderLayout(6, 6));
        borrowSection.setOpaque(false);

        JLabel lblBorrowTitle = new JLabel("DANH SÁCH TOÀN BỘ PHIẾU MƯỢN ĐANG LƯU TRỮ");
        lblBorrowTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblBorrowTitle.setForeground(new Color(30, 41, 59));
        borrowSection.add(lblBorrowTitle, BorderLayout.NORTH);

        String[] borrowCols = {"Mã Phiếu", "Mã SV", "Họ Tên Sinh Viên", "Mã Sách", "Tên Sách", "Ngày Mượn", "Hạn Trả", "Trạng Thái"};
        serverBorrowsTableModel = new DefaultTableModel(borrowCols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tblServerBorrows = new JTable(serverBorrowsTableModel);
        tblServerBorrows.setRowHeight(25);
        tblServerBorrows.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        tblServerBorrows.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        tblServerBorrows.getTableHeader().setBackground(new Color(241, 245, 249));

        borrowSection.add(new JScrollPane(tblServerBorrows), BorderLayout.CENTER);
        panel.add(borrowSection);

        return panel;
    }

    // --- Tab 3: Giám sát khóa phân đoạn ---
    private JPanel createLockTab() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBackground(Color.WHITE);
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        // Header giải thích
        JPanel explainBox = new JPanel(new GridLayout(2, 1, 3, 3));
        explainBox.setBackground(new Color(241, 245, 249));
        explainBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(203, 213, 225), 1),
                new EmptyBorder(10, 14, 10, 14)
        ));

        JLabel lblExp1 = new JLabel("CƠ CHẾ KHÓA PHÂN ĐOẠN THEO MÃ SÁCH (PER-BOOK LOCK PATTERN):");
        lblExp1.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblExp1.setForeground(new Color(30, 41, 59));

        JLabel lblExp2 = new JLabel("Server khởi tạo một đối tượng khóa riêng biệt trong ConcurrentHashMap cho mỗi cuốn sách. Khi có nhiều Client mượn cùng lúc, chỉ các yêu cầu vào CÙNG một quyển sách mới phải chờ nhau, không gây nghẽn toàn bộ server.");
        lblExp2.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblExp2.setForeground(new Color(71, 85, 105));

        explainBox.add(lblExp1);
        explainBox.add(lblExp2);
        panel.add(explainBox, BorderLayout.NORTH);

        // Bảng trạng thái khóa
        String[] cols = {"Mã Sách (Lock Key)", "Tên Cuốn Sách", "Tồn Kho Hiện Tại", "Đối Tượng Khóa Trong Bộ Nhớ (Lock Object ID)", "Tình Trạng"};
        lockTableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        tblLocks = new JTable(lockTableModel);
        tblLocks.setRowHeight(28);
        tblLocks.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        tblLocks.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        tblLocks.getTableHeader().setBackground(new Color(241, 245, 249));

        panel.add(new JScrollPane(tblLocks), BorderLayout.CENTER);

        return panel;
    }

    private JLabel createStatCard(JPanel parent, String title, String initialVal, String subtitle, Color accentColor) {
        JPanel card = new JPanel(new BorderLayout(5, 5));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(226, 232, 240), 1),
                new EmptyBorder(10, 14, 10, 14)
        ));

        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblTitle.setForeground(new Color(100, 116, 139));

        JLabel lblVal = new JLabel(initialVal);
        lblVal.setFont(new Font("Segoe UI", Font.BOLD, 22));
        lblVal.setForeground(accentColor);

        JLabel lblSub = new JLabel(subtitle);
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblSub.setForeground(new Color(148, 163, 184));

        card.add(lblTitle, BorderLayout.NORTH);
        card.add(lblVal, BorderLayout.CENTER);
        card.add(lblSub, BorderLayout.SOUTH);

        parent.add(card);
        return lblVal;
    }

    private void initTimers() {
        // Timer 1: Animation nhịp tim cho status dot (50ms)
        pulseTimer = new Timer(50, e -> {
            if (pulseGrowing) {
                pulseAlpha += 0.04f;
                if (pulseAlpha >= 0.85f) {
                    pulseAlpha = 0.85f;
                    pulseGrowing = false;
                }
            } else {
                pulseAlpha -= 0.04f;
                if (pulseAlpha <= 0.20f) {
                    pulseAlpha = 0.20f;
                    pulseGrowing = true;
                }
            }
            repaint();
        });
        pulseTimer.start();

        // Timer 2: Uptime & JVM RAM (1000ms)
        Timer sysTimer = new Timer(1000, e -> {
            // Uptime
            long elapsedSec = (System.currentTimeMillis() - serverStartTime) / 1000;
            long h = elapsedSec / 3600;
            long m = (elapsedSec % 3600) / 60;
            long s = elapsedSec % 60;
            lblUptime.setText(String.format("Thời gian chạy: %02d:%02d:%02d", h, m, s));

            // RAM
            Runtime rt = Runtime.getRuntime();
            long totalMem = rt.totalMemory();
            long freeMem = rt.freeMemory();
            long usedMem = totalMem - freeMem;
            int usedMb = (int) (usedMem / (1024 * 1024));
            int totalMb = (int) (totalMem / (1024 * 1024));
            lblRamText.setText("JVM RAM: " + usedMb + " / " + totalMb + " MB");
            int percent = totalMb > 0 ? (int) ((usedMem * 100) / totalMem) : 0;
            ramProgressBar.setValue(percent);
        });
        sysTimer.start();
    }

    private void filterLogs() {
        String text = txtSearchLog.getText().trim();
        if (text.isEmpty()) {
            logSorter.setRowFilter(null);
        } else {
            logSorter.setRowFilter(RowFilter.regexFilter("(?i)" + text));
        }
    }

    private void filterServerBooks() {
        String text = txtSearchServerBooks.getText().trim();
        if (text.isEmpty()) {
            serverBooksSorter.setRowFilter(null);
        } else {
            serverBooksSorter.setRowFilter(RowFilter.regexFilter("(?i)" + text));
        }
    }

    public void updateStatistics() {
        SwingUtilities.invokeLater(() -> {
            try {
                List<Book> books = storage.getAllBooks();
                List<BorrowRecord> borrows = storage.getAllBorrowRecords();

                lblBookCountVal.setText(books.size() + " đầu sách");

                int active = 0;
                for (BorrowRecord r : borrows) {
                    if (!BorrowRecord.STATUS_RETURNED.equals(r.getStatus())) {
                        active++;
                    }
                }
                lblActiveLoansVal.setText(active + " cuốn");
                lblTotalRequestsVal.setText(String.valueOf(totalRequestsCount));
                lblLockCountVal.setText(books.size() + " khóa");
            } catch (Exception ignored) {
            }
        });
    }

    public void refreshStorageTab() {
        SwingUtilities.invokeLater(() -> {
            try {
                serverBooksTableModel.setRowCount(0);
                for (Book b : storage.getAllBooks()) {
                    serverBooksTableModel.addRow(new Object[]{
                            b.getId(), b.getIsbn(), b.getTitle(), b.getAuthor(), b.getCategory(),
                            b.getTotalQuantity(), b.getAvailableQuantity()
                    });
                }

                serverBorrowsTableModel.setRowCount(0);
                SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm");
                for (BorrowRecord r : storage.getAllBorrowRecords()) {
                    String bDate = (r.getBorrowDate() != null) ? sdf.format(r.getBorrowDate()) : "";
                    String dDate = (r.getDueDate() != null) ? sdf.format(r.getDueDate()) : "";
                    serverBorrowsTableModel.addRow(new Object[]{
                            r.getId(), r.getStudentId(), r.getStudentName(), r.getBookId(), r.getBookTitle(),
                            bDate, dDate, r.getStatus()
                    });
                }
            } catch (Exception ignored) {
            }
        });
    }

    public void refreshLockTab() {
        SwingUtilities.invokeLater(() -> {
            try {
                lockTableModel.setRowCount(0);
                for (Book b : storage.getAllBooks()) {
                    lockTableModel.addRow(new Object[]{
                            b.getId(),
                            b.getTitle(),
                            b.getAvailableQuantity() + " / " + b.getTotalQuantity(),
                            "Lock@" + Integer.toHexString(System.identityHashCode(b.getId())),
                            "Hoạt động (IDLE)"
                    });
                }
            } catch (Exception ignored) {
            }
        });
    }

    @Override
    public void onLog(String action, String clientInfo, String message, boolean success) {
        SwingUtilities.invokeLater(() -> {
            totalRequestsCount++;
            String time = new SimpleDateFormat("HH:mm:ss").format(new Date());

            logTableModel.insertRow(0, new Object[]{
                    time,
                    action,
                    message,
                    success ? "THÀNH CÔNG" : "THẤT BẠI"
            });

            if (logTableModel.getRowCount() > 200) {
                logTableModel.removeRow(logTableModel.getRowCount() - 1);
            }

            if (chkAutoScroll.isSelected() && logTable.getRowCount() > 0) {
                logTable.scrollRectToVisible(logTable.getCellRect(0, 0, true));
            }

            updateStatistics();
            refreshStorageTab();
        });
    }
}
