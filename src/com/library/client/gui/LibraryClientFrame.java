package com.library.client.gui;

import com.library.common.model.Book;
import com.library.common.model.BorrowRecord;
import com.library.common.model.ServiceResponse;
import com.library.common.model.Student;
import com.library.common.service.ILibraryService;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.List;

/**
 * Giao diện người dùng đồ họa (Swing GUI) cho Client Thư viện hiện đại.
 * 
 * Các nâng cấp và tính năng nổi bật:
 * 1. Thiết kế Master-Detail hiện đại: Bảng danh mục bên trái, Thẻ thông tin chi tiết & Mượn nhanh bên phải.
 * 2. Bộ lọc danh mục dạng thẻ chip động (QuickFilterChip) với hiệu ứng chuyển màu sinh động.
 * 3. Tìm kiếm tức thì toàn diện (Live Instant Search) theo mọi thông tin: Mã sách, ISBN, Tên, Tác giả, Năm XB...
 * 4. Thước đo số lượng khả dụng (Visual Availability Gauge) đổi màu theo tỷ lệ tồn kho.
 * 5. Animation nhịp tim (Pulsing Heartbeat) hiển thị trạng thái kết nối RMI sống động.
 * 6. Quản lý Mượn/Trả sách: Hỗ trợ tìm kiếm không giới hạn số lượng Mã sinh viên cùng lúc.
 * 7. Bàn làm việc Thủ thư 2 cột: Biểu mẫu thông minh tự động điền khi chọn sách trong bảng.
 * 8. Tích hợp Tab Mô phỏng Race Condition (Concurrency Visualizer) trực quan hóa giải thuật đồng bộ.
 * 9. Tương thích 100% Java 8 (1.8) và mọi phiên bản NetBeans (8.2 đến 25+).
 */
public class LibraryClientFrame extends JFrame {
    private final ILibraryService libraryService;
    private final String serverUrl;

    // Animation & Toast
    private AnimatedToastBanner toastBanner;
    private float pulseAlpha = 0.6f;
    private boolean pulseGrowing = true;
    private Timer pulseTimer;
    private JLabel lblPulseDot;
    private JLabel lblTotalBooksBadge;
    private JLabel lblAvailableCopiesBadge;

    // Tab 1: Tra cứu & Mượn sách
    private JTextField txtSearchKeyword;
    private JPanel categoryChipsContainer;
    private final List<QuickFilterChip> categoryChips = new ArrayList<>();
    private String selectedCategory = "Tất cả";
    private String selectedStockFilter = "ALL"; // ALL, AVAILABLE, OUT_OF_STOCK
    private QuickFilterChip chipStockAll;
    private QuickFilterChip chipStockAvail;
    private QuickFilterChip chipStockOut;

    private JTable tblBooks;
    private BookTableModel bookTableModel;
    private int hoveredBookRow = -1;

    // Right Panel: Thẻ Mượn Nhanh & Chi Tiết Sách
    private JPanel cardDetailWrapper;
    private CardLayout detailCardLayout;
    private JLabel lblDetailBookId;
    private JLabel lblDetailCategoryBadge;
    private JLabel lblDetailTitle;
    private JLabel lblDetailAuthor;
    private JLabel lblDetailIsbn;
    private JLabel lblDetailYear;
    private JLabel lblDetailStockText;
    private JProgressBar progressDetailStock;
    private JTextField txtBorrowStudentId;
    private ModernButton btnCheckStudent;
    private CardLayout studentResultCardLayout;
    private JPanel cardStudentResultWrapper;
    private JLabel lblStudentFullName;
    private JLabel lblStudentMeta;
    private JLabel lblStudentBorrowSummary;
    private JPanel pnlStudentActiveBorrowsContainer;
    private JPanel pnlEligibilityBanner;
    private JLabel lblEligibilityStatus;
    private JPanel pnlBorrowDurationContainer;
    private JSpinner spBorrowDays;
    private ModernButton btnConfirmBorrow;
    private Book currentSelectedBook = null;
    private Student currentVerifiedStudent = null;
    private List<BorrowRecord> currentVerifiedBorrows = new ArrayList<>();
    private boolean isCurrentStudentEligible = false;

    // Tab 2: Quản lý Mượn / Trả sách
    private JTextField txtFilterStudentId;
    private JTable tblBorrows;
    private DefaultTableModel borrowTableModel;
    private int hoveredBorrowRow = -1;
    private String currentBorrowFilterMode = "ALL";
    private QuickFilterChip chipBorrowAll;
    private QuickFilterChip chipBorrowActive;
    private QuickFilterChip chipBorrowOverdue;

    // Tab 3: Quản lý Danh mục Sách (Thủ thư)
    private JTextField txtBookId, txtBookIsbn, txtBookTitle, txtBookAuthor, txtBookCategory, txtBookYear, txtBookQty;
    private JTable tblLibrarianBooks;
    private BookTableModel librarianTableModel;
    private int hoveredLibrarianRow = -1;

    // Tab 4: Concurrency Visualizer
    private ConcurrencyVisualizerPanel concurrencyPanel;

    // Status bar
    private JLabel lblConnectionStatus;
    private JLabel lblClockStatus;

    public LibraryClientFrame(ILibraryService libraryService, String serverUrl) {
        this.libraryService = libraryService;
        this.serverUrl = serverUrl;

        setTitle("HỆ THỐNG QUẢN LÝ THƯ VIỆN - CLIENT (JAVA RMI)");
        setSize(1200, 780);
        setMinimumSize(new Dimension(1040, 680));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        initUI();
        initAnimationTimer();
        loadCategories();
        refreshBookList();
        loadBorrowRecords(null, "ALL");
    }

    private void initUI() {
        setLayout(new BorderLayout(0, 0));

        // 1. Top Container (Header + Animated Toast Banner)
        JPanel topContainer = new JPanel(new BorderLayout());

        JPanel headerPanel = new JPanel() {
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
        headerPanel.setLayout(new BorderLayout(15, 10));
        headerPanel.setBorder(new EmptyBorder(12, 20, 12, 20));

        // Left Header: Title & Subtitle
        JPanel headerText = new JPanel(new GridLayout(2, 1, 2, 2));
        headerText.setOpaque(false);

        JLabel lblTitle = new JLabel("HỆ THỐNG QUẢN LÝ MƯỢN / TRẢ SÁCH THƯ VIỆN");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 19));
        lblTitle.setForeground(Color.WHITE);

        JLabel lblSub = new JLabel("Khoa Công Nghệ Thông Tin - Đồ án Lập trình Mạng máy tính (Java RMI • Multithreading & Synchronization)");
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblSub.setForeground(new Color(191, 219, 254));

        headerText.add(lblTitle);
        headerText.add(lblSub);
        headerPanel.add(headerText, BorderLayout.WEST);

        // Right Header: Pulsing Connection Status + Quick Stats Pill
        JPanel headerRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        headerRight.setOpaque(false);

        // Pulsing Status Dot
        lblPulseDot = new JLabel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int d = 10;
                int x = (getWidth() - d) / 2;
                int y = (getHeight() - d) / 2;

                // Breathing glow halo
                g2.setColor(new Color(34, 197, 94, (int) (120 * pulseAlpha)));
                g2.fillOval(x - 3, y - 3, d + 6, d + 6);

                // Core dot
                g2.setColor(new Color(34, 197, 94));
                g2.fillOval(x, y, d, d);
                g2.dispose();
            }

            @Override
            public Dimension getPreferredSize() {
                return new Dimension(20, 20);
            }
        };

        JLabel lblRmiServer = new JLabel("Đã kết nối RMI: " + serverUrl);
        lblRmiServer.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblRmiServer.setForeground(new Color(187, 247, 208));

        JPanel pnlConnectionBadge = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 2));
        pnlConnectionBadge.setOpaque(false);
        pnlConnectionBadge.add(lblPulseDot);
        pnlConnectionBadge.add(lblRmiServer);
        pnlConnectionBadge.setBorder(new CompoundBorder(
                new LineBorder(new Color(52, 211, 153, 160), 1, true),
                new EmptyBorder(3, 8, 3, 10)
        ));

        // Mini KPI Badges
        lblTotalBooksBadge = createHeaderPill("Tổng đầu sách: 0", new Color(224, 231, 255), new Color(67, 56, 202));
        lblAvailableCopiesBadge = createHeaderPill("Bản sẵn sàng: 0", new Color(220, 252, 231), new Color(22, 101, 52));

        headerRight.add(pnlConnectionBadge);
        headerRight.add(lblTotalBooksBadge);
        headerRight.add(lblAvailableCopiesBadge);

        headerPanel.add(headerRight, BorderLayout.EAST);
        topContainer.add(headerPanel, BorderLayout.NORTH);

        // Animated Toast Banner (Slide Notification)
        toastBanner = new AnimatedToastBanner();
        topContainer.add(toastBanner, BorderLayout.SOUTH);

        add(topContainer, BorderLayout.NORTH);

        // 2. Main Tabs
        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new Font("Segoe UI", Font.BOLD, 13));

        tabbedPane.addTab("Tra cứu & Mượn sách", createBookCatalogTab());
        tabbedPane.addTab("Quản lý Mượn - Trả sách", createBorrowManagementTab());
        tabbedPane.addTab("Quản lý Danh mục Sách (Thủ thư)", createLibrarianTab());

        // Tab 4: Concurrency Visualizer Panel
        concurrencyPanel = new ConcurrencyVisualizerPanel(libraryService, () -> {
            refreshBookList();
            loadBorrowRecords(txtFilterStudentId.getText().trim(), currentBorrowFilterMode);
        });
        tabbedPane.addTab("Mô phỏng Race Condition (Thực nghiệm)", concurrencyPanel);

        add(tabbedPane, BorderLayout.CENTER);

        // 3. Status Bar
        JPanel statusPanel = new JPanel(new BorderLayout(10, 0));
        statusPanel.setBackground(new Color(248, 250, 252));
        statusPanel.setBorder(new CompoundBorder(
                new LineBorder(new Color(226, 232, 240), 1),
                new EmptyBorder(6, 16, 6, 16)
        ));

        lblConnectionStatus = new JLabel("Trạng thái RMI: Sẵn sàng kết nối | Giao thức: rmi://" + serverUrl);
        lblConnectionStatus.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblConnectionStatus.setForeground(new Color(71, 85, 105));

        JPanel statusRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        statusRight.setOpaque(false);

        lblClockStatus = new JLabel("Nhấp đúp vào dòng sách để xem nhanh hoặc điền mượn");
        lblClockStatus.setFont(new Font("Segoe UI", Font.ITALIC, 11));
        lblClockStatus.setForeground(new Color(148, 163, 184));

        ModernButton btnGlobalRefresh = new ModernButton("Tải lại toàn bộ (F5)", new Color(71, 85, 105), ModernButton.IconType.REFRESH);
        btnGlobalRefresh.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        btnGlobalRefresh.setPreferredSize(new Dimension(145, 26));
        btnGlobalRefresh.setBorderRadius(5);
        btnGlobalRefresh.addActionListener(e -> {
            refreshBookList();
            loadBorrowRecords(txtFilterStudentId.getText().trim(), currentBorrowFilterMode);
            loadCategories();
            concurrencyPanel.refreshBookStatus();
            toastBanner.showNotification("Đã làm mới toàn bộ dữ liệu từ máy chủ RMI.", true);
        });

        statusRight.add(lblClockStatus);
        statusRight.add(btnGlobalRefresh);

        statusPanel.add(lblConnectionStatus, BorderLayout.WEST);
        statusPanel.add(statusRight, BorderLayout.EAST);
        add(statusPanel, BorderLayout.SOUTH);
    }

    private JLabel createHeaderPill(String text, Color bg, Color fg) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lbl.setForeground(fg);
        lbl.setBackground(bg);
        lbl.setOpaque(true);
        lbl.setBorder(new CompoundBorder(
                new LineBorder(bg.darker(), 1, true),
                new EmptyBorder(4, 10, 4, 10)
        ));
        return lbl;
    }

    private void initAnimationTimer() {
        pulseTimer = new Timer(60, e -> {
            if (pulseGrowing) {
                pulseAlpha += 0.05f;
                if (pulseAlpha >= 1.0f) {
                    pulseAlpha = 1.0f;
                    pulseGrowing = false;
                }
            } else {
                pulseAlpha -= 0.05f;
                if (pulseAlpha <= 0.35f) {
                    pulseAlpha = 0.35f;
                    pulseGrowing = true;
                }
            }
            if (lblPulseDot != null) {
                lblPulseDot.repaint();
            }
        });
        pulseTimer.start();
    }

    // =========================================================================
    // TAB 1: TRA CỨU & MƯỢN SÁCH (MASTER - DETAIL LAYOUT)
    // =========================================================================
    private JPanel createBookCatalogTab() {
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBackground(new Color(248, 250, 252));
        mainPanel.setBorder(new EmptyBorder(10, 12, 10, 12));

        // --- Top Filter & Search Toolbar ---
        JPanel topFilterContainer = new JPanel(new BorderLayout(8, 8));
        topFilterContainer.setOpaque(false);

        // Row 1: Instant Search Bar + Stock Status Chips
        JPanel searchRow = new JPanel(new BorderLayout(10, 0));
        searchRow.setBackground(Color.WHITE);
        searchRow.setBorder(new CompoundBorder(
                new LineBorder(new Color(226, 232, 240), 1, true),
                new EmptyBorder(7, 12, 7, 12)
        ));

        JPanel searchInputBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchInputBox.setOpaque(false);

        JLabel lblSearchIcon = new JLabel("Tìm kiếm:");
        lblSearchIcon.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblSearchIcon.setForeground(new Color(30, 41, 59));
        searchInputBox.add(lblSearchIcon);

        txtSearchKeyword = new JTextField(22);
        txtSearchKeyword.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtSearchKeyword.setToolTipText("Tìm kiếm tức thì theo: Mã sách, ISBN, Tên sách, Tác giả, Thể loại, Năm XB...");
        txtSearchKeyword.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) { searchBooksAction(); }
            @Override
            public void removeUpdate(DocumentEvent e) { searchBooksAction(); }
            @Override
            public void changedUpdate(DocumentEvent e) { searchBooksAction(); }
        });
        searchInputBox.add(txtSearchKeyword);

        searchRow.add(searchInputBox, BorderLayout.WEST);

        // Stock Status Toggle Chips
        JPanel stockChipsBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        stockChipsBox.setOpaque(false);

        JLabel lblStockFilter = new JLabel("Kho:");
        lblStockFilter.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblStockFilter.setForeground(new Color(100, 116, 139));
        stockChipsBox.add(lblStockFilter);

        chipStockAll = new QuickFilterChip("Tất cả sách", true);
        chipStockAvail = new QuickFilterChip("Chỉ sách còn", false);
        chipStockOut = new QuickFilterChip("Đã hết sách", false);

        chipStockAll.setOnSelectListener(() -> selectStockFilter("ALL"));
        chipStockAvail.setOnSelectListener(() -> selectStockFilter("AVAILABLE"));
        chipStockOut.setOnSelectListener(() -> selectStockFilter("OUT_OF_STOCK"));

        stockChipsBox.add(chipStockAll);
        stockChipsBox.add(chipStockAvail);
        stockChipsBox.add(chipStockOut);

        ModernButton btnClearSearch = new ModernButton("Xóa bộ lọc", new Color(148, 163, 184), ModernButton.IconType.REFRESH);
        btnClearSearch.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        btnClearSearch.setPreferredSize(new Dimension(105, 30));
        btnClearSearch.setBorderRadius(6);
        btnClearSearch.addActionListener(e -> {
            txtSearchKeyword.setText("");
            selectCategory("Tất cả");
            selectStockFilter("ALL");
            refreshBookList();
            toastBanner.showNotification("Đã đặt lại toàn bộ bộ lọc tìm kiếm.", true);
        });
        stockChipsBox.add(btnClearSearch);

        searchRow.add(stockChipsBox, BorderLayout.EAST);
        topFilterContainer.add(searchRow, BorderLayout.NORTH);

        // Row 2: Category Quick Filter Chips
        categoryChipsContainer = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        categoryChipsContainer.setOpaque(false);
        topFilterContainer.add(categoryChipsContainer, BorderLayout.SOUTH);

        mainPanel.add(topFilterContainer, BorderLayout.NORTH);

        // --- Center: Master-Detail Split Pane ---
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splitPane.setResizeWeight(0.68);
        splitPane.setDividerSize(6);
        splitPane.setBorder(null);
        splitPane.setBackground(new Color(248, 250, 252));

        // LEFT (Master): Books Table
        bookTableModel = new BookTableModel();
        tblBooks = new JTable(bookTableModel);
        tblBooks.setRowHeight(34);
        tblBooks.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        tblBooks.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 13));
        tblBooks.getTableHeader().setBackground(new Color(241, 245, 249));
        tblBooks.getTableHeader().setPreferredSize(new Dimension(0, 36));
        tblBooks.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblBooks.setGridColor(new Color(241, 245, 249));
        tblBooks.setSelectionBackground(new Color(37, 99, 235));
        tblBooks.setSelectionForeground(Color.WHITE);

        ModernTableCellRenderer centerBookRenderer = new ModernTableCellRenderer(SwingConstants.CENTER);
        ModernTableCellRenderer leftBookRenderer = new ModernTableCellRenderer(SwingConstants.LEFT);

        tblBooks.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int row = tblBooks.rowAtPoint(e.getPoint());
                if (row != hoveredBookRow) {
                    hoveredBookRow = row;
                    centerBookRenderer.setHoveredRow(row);
                    leftBookRenderer.setHoveredRow(row);
                    tblBooks.repaint();
                }
            }
        });
        tblBooks.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseExited(MouseEvent e) {
                hoveredBookRow = -1;
                centerBookRenderer.setHoveredRow(-1);
                leftBookRenderer.setHoveredRow(-1);
                tblBooks.repaint();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                int row = tblBooks.getSelectedRow();
                if (row >= 0) {
                    Book b = bookTableModel.getBookAt(row);
                    displayBookDetail(b);
                    if (e.getClickCount() == 2) {
                        txtBorrowStudentId.requestFocusInWindow();
                    }
                }
            }
        });

        tblBooks.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int row = tblBooks.getSelectedRow();
                if (row >= 0) {
                    Book b = bookTableModel.getBookAt(row);
                    displayBookDetail(b);
                }
            }
        });

        // Column Renderers
        tblBooks.getColumnModel().getColumn(0).setCellRenderer(centerBookRenderer); // Mã sách
        tblBooks.getColumnModel().getColumn(1).setCellRenderer(leftBookRenderer);   // ISBN
        tblBooks.getColumnModel().getColumn(2).setCellRenderer(leftBookRenderer);   // Tên sách
        tblBooks.getColumnModel().getColumn(3).setCellRenderer(leftBookRenderer);   // Tác giả
        tblBooks.getColumnModel().getColumn(4).setCellRenderer(leftBookRenderer);   // Thể loại
        tblBooks.getColumnModel().getColumn(5).setCellRenderer(centerBookRenderer); // Năm XB
        tblBooks.getColumnModel().getColumn(6).setCellRenderer(centerBookRenderer); // Tổng
        tblBooks.getColumnModel().getColumn(7).setCellRenderer(centerBookRenderer); // Còn
        tblBooks.getColumnModel().getColumn(8).setCellRenderer(new BadgeTableCellRenderer()); // Tình trạng

        tblBooks.getColumnModel().getColumn(0).setPreferredWidth(75);
        tblBooks.getColumnModel().getColumn(1).setPreferredWidth(120);
        tblBooks.getColumnModel().getColumn(2).setPreferredWidth(230);
        tblBooks.getColumnModel().getColumn(3).setPreferredWidth(150);
        tblBooks.getColumnModel().getColumn(4).setPreferredWidth(120);
        tblBooks.getColumnModel().getColumn(5).setPreferredWidth(75);
        tblBooks.getColumnModel().getColumn(6).setPreferredWidth(65);
        tblBooks.getColumnModel().getColumn(7).setPreferredWidth(65);
        tblBooks.getColumnModel().getColumn(8).setPreferredWidth(125);

        JScrollPane scrollCatalog = new JScrollPane(tblBooks);
        scrollCatalog.setBorder(new LineBorder(new Color(226, 232, 240), 1));
        splitPane.setLeftComponent(scrollCatalog);

        // RIGHT (Detail): Detail & Instant Borrow Card
        splitPane.setRightComponent(createDetailAndBorrowCard());

        mainPanel.add(splitPane, BorderLayout.CENTER);
        return mainPanel;
    }

    private void selectCategory(String cat) {
        selectedCategory = cat;
        for (QuickFilterChip chip : categoryChips) {
            chip.setActive(chip.getLabel().equalsIgnoreCase(cat));
        }
        searchBooksAction();
    }

    private void selectStockFilter(String mode) {
        selectedStockFilter = mode;
        chipStockAll.setActive("ALL".equals(mode));
        chipStockAvail.setActive("AVAILABLE".equals(mode));
        chipStockOut.setActive("OUT_OF_STOCK".equals(mode));
        searchBooksAction();
    }

    /**
     * Card hiển thị chi tiết sách đã chọn và form đăng ký mượn ngay không cần mở dialog.
     */
    private JPanel createDetailAndBorrowCard() {
        cardDetailWrapper = new JPanel();
        detailCardLayout = new CardLayout();
        cardDetailWrapper.setLayout(detailCardLayout);
        cardDetailWrapper.setBackground(Color.WHITE);
        cardDetailWrapper.setBorder(new CompoundBorder(
                new LineBorder(new Color(226, 232, 240), 1, true),
                new EmptyBorder(14, 16, 14, 16)
        ));

        // State 1: Placeholder khi chưa chọn sách nào
        JPanel pnlPlaceholder = new JPanel(new GridBagLayout());
        pnlPlaceholder.setOpaque(false);

        JPanel placeholderContent = new JPanel(new GridLayout(3, 1, 6, 6));
        placeholderContent.setOpaque(false);

        JLabel lblPlaceholderIcon = new JLabel("CHƯA CHỌN SÁCH", SwingConstants.CENTER);
        lblPlaceholderIcon.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblPlaceholderIcon.setForeground(new Color(148, 163, 184));

        JLabel lblPlaceholderDesc = new JLabel("<html><center>Nhấp chuột vào một cuốn sách bất kỳ ở bảng bên trái<br>để xem thông tin chi tiết và mượn nhanh tức thì.</center></html>", SwingConstants.CENTER);
        lblPlaceholderDesc.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblPlaceholderDesc.setForeground(new Color(148, 163, 184));

        placeholderContent.add(lblPlaceholderIcon);
        placeholderContent.add(lblPlaceholderDesc);
        pnlPlaceholder.add(placeholderContent);

        // State 2: Active Book Detail & Quick Borrow Form
        JPanel pnlDetail = new JPanel(new BorderLayout(10, 12));
        pnlDetail.setOpaque(false);

        // Top of detail card: Category + ID badge
        JPanel headerDetail = new JPanel(new BorderLayout(6, 4));
        headerDetail.setOpaque(false);

        JPanel badgesRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        badgesRow.setOpaque(false);

        lblDetailBookId = new JLabel("B001");
        lblDetailBookId.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblDetailBookId.setForeground(new Color(30, 58, 138));
        lblDetailBookId.setBackground(new Color(219, 234, 254));
        lblDetailBookId.setOpaque(true);
        lblDetailBookId.setBorder(new EmptyBorder(2, 6, 2, 6));

        lblDetailCategoryBadge = new JLabel("Lập trình");
        lblDetailCategoryBadge.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblDetailCategoryBadge.setForeground(new Color(67, 56, 202));
        lblDetailCategoryBadge.setBackground(new Color(224, 231, 255));
        lblDetailCategoryBadge.setOpaque(true);
        lblDetailCategoryBadge.setBorder(new EmptyBorder(2, 6, 2, 6));

        badgesRow.add(lblDetailBookId);
        badgesRow.add(lblDetailCategoryBadge);
        headerDetail.add(badgesRow, BorderLayout.NORTH);

        lblDetailTitle = new JLabel("Tên sách hiển thị ở đây");
        lblDetailTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblDetailTitle.setForeground(new Color(15, 23, 42));
        headerDetail.add(lblDetailTitle, BorderLayout.CENTER);

        JPanel metaRow = new JPanel(new GridLayout(3, 1, 2, 2));
        metaRow.setOpaque(false);

        lblDetailAuthor = new JLabel("Tác giả: GS. Nguyễn Văn A");
        lblDetailAuthor.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblDetailAuthor.setForeground(new Color(71, 85, 105));

        lblDetailYear = new JLabel("Năm xuất bản: 2024");
        lblDetailYear.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblDetailYear.setForeground(new Color(71, 85, 105));

        lblDetailIsbn = new JLabel("Mã ISBN: 978-0134685991");
        lblDetailIsbn.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblDetailIsbn.setForeground(new Color(71, 85, 105));

        metaRow.add(lblDetailAuthor);
        metaRow.add(lblDetailYear);
        metaRow.add(lblDetailIsbn);
        headerDetail.add(metaRow, BorderLayout.SOUTH);

        pnlDetail.add(headerDetail, BorderLayout.NORTH);

        // Visual Stock Gauge
        JPanel stockGaugePanel = new JPanel(new BorderLayout(4, 4));
        stockGaugePanel.setOpaque(false);
        stockGaugePanel.setBorder(new CompoundBorder(
                new LineBorder(new Color(241, 245, 249), 1, true),
                new EmptyBorder(8, 10, 8, 10)
        ));

        lblDetailStockText = new JLabel("Tình trạng kho: Còn 4 / 5 bản khả dụng");
        lblDetailStockText.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblDetailStockText.setForeground(new Color(22, 101, 52));

        progressDetailStock = new JProgressBar(0, 100);
        progressDetailStock.setValue(80);
        progressDetailStock.setPreferredSize(new Dimension(0, 10));
        progressDetailStock.setForeground(new Color(34, 197, 94));
        progressDetailStock.setBackground(new Color(226, 232, 240));
        progressDetailStock.setBorder(null);

        stockGaugePanel.add(lblDetailStockText, BorderLayout.NORTH);
        stockGaugePanel.add(progressDetailStock, BorderLayout.SOUTH);

        // --- Form Container: Quy trình kiểm tra sinh viên & mượn sách ---
        JPanel formContainer = new JPanel();
        formContainer.setLayout(new BoxLayout(formContainer, BoxLayout.Y_AXIS));
        formContainer.setOpaque(false);

        // 1. Visual Stock Gauge
        formContainer.add(stockGaugePanel);
        formContainer.add(Box.createVerticalStrut(10));

        // 2. Khung nhập MSSV và nút Kiểm tra
        JPanel pnlStudentInputBox = new JPanel(new BorderLayout(8, 0));
        pnlStudentInputBox.setOpaque(false);
        pnlStudentInputBox.setBorder(new CompoundBorder(
                new LineBorder(new Color(226, 232, 240), 1, true),
                new EmptyBorder(8, 10, 8, 10)
        ));

        JLabel lblInputPrompt = new JLabel("Mã SV (*):");
        lblInputPrompt.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblInputPrompt.setForeground(new Color(30, 41, 59));

        txtBorrowStudentId = new JTextField();
        txtBorrowStudentId.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtBorrowStudentId.setToolTipText("Nhập Mã số sinh viên (VD: 2380602628) rồi nhấn Enter hoặc bấm 'Kiểm tra'");
        txtBorrowStudentId.addActionListener(e -> checkStudentAction());
        txtBorrowStudentId.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) { onStudentIdInputChanged(); }
            @Override
            public void removeUpdate(DocumentEvent e) { onStudentIdInputChanged(); }
            @Override
            public void changedUpdate(DocumentEvent e) { onStudentIdInputChanged(); }
        });

        btnCheckStudent = new ModernButton("Kiểm tra", new Color(37, 99, 235), ModernButton.IconType.SEARCH);
        btnCheckStudent.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnCheckStudent.setPreferredSize(new Dimension(105, 32));
        btnCheckStudent.setBorderRadius(6);
        btnCheckStudent.addActionListener(e -> checkStudentAction());

        JPanel sidInputWrapper = new JPanel(new BorderLayout(6, 0));
        sidInputWrapper.setOpaque(false);
        sidInputWrapper.add(lblInputPrompt, BorderLayout.WEST);
        sidInputWrapper.add(txtBorrowStudentId, BorderLayout.CENTER);

        pnlStudentInputBox.add(sidInputWrapper, BorderLayout.CENTER);
        pnlStudentInputBox.add(btnCheckStudent, BorderLayout.EAST);

        formContainer.add(pnlStudentInputBox);
        formContainer.add(Box.createVerticalStrut(8));

        // 3. Card kết quả kiểm tra sinh viên (HINT / NOT_FOUND / FOUND)
        studentResultCardLayout = new CardLayout();
        cardStudentResultWrapper = new JPanel(studentResultCardLayout);
        cardStudentResultWrapper.setOpaque(false);

        // State A: HINT (hướng dẫn ban đầu)
        JPanel pnlHint = new JPanel(new BorderLayout());
        pnlHint.setBackground(new Color(248, 250, 252));
        pnlHint.setBorder(new CompoundBorder(
                new LineBorder(new Color(226, 232, 240), 1, true),
                new EmptyBorder(10, 12, 10, 12)
        ));
        JLabel lblHint = new JLabel("<html><font color='#475569'><b>💡 Quy trình xác thực mượn sách:</b><br>"
                + "• Nhập MSSV và bấm nút <b>'Kiểm tra'</b> để đối chiếu với CSDL.<br>"
                + "• Hệ thống sẽ kiểm tra sinh viên, sách đang mượn và cảnh báo quá hạn trước khi cho phép mượn.</font></html>");
        lblHint.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        pnlHint.add(lblHint, BorderLayout.CENTER);

        // State B: NOT_FOUND (không tìm thấy sinh viên)
        JPanel pnlNotFound = new JPanel(new BorderLayout());
        pnlNotFound.setBackground(new Color(254, 242, 242));
        pnlNotFound.setBorder(new CompoundBorder(
                new LineBorder(new Color(252, 165, 165), 1, true),
                new EmptyBorder(10, 12, 10, 12)
        ));
        JLabel lblNotFound = new JLabel("<html><font color='#b91c1c'><b>❌ KHÔNG TÌM THẤY SINH VIÊN!</b><br>"
                + "Mã số sinh viên vừa nhập không tồn tại trong cơ sở dữ liệu.<br>"
                + "Vui lòng kiểm tra lại MSSV hoặc tạo hồ sơ sinh viên mới.</font></html>");
        lblNotFound.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        pnlNotFound.add(lblNotFound, BorderLayout.CENTER);

        // State C: FOUND (tìm thấy sinh viên & hiển thị chi tiết)
        JPanel pnlFound = new JPanel(new BorderLayout(0, 6));
        pnlFound.setBackground(new Color(248, 250, 252));
        pnlFound.setBorder(new CompoundBorder(
                new LineBorder(new Color(203, 213, 225), 1, true),
                new EmptyBorder(8, 10, 8, 10)
        ));

        JPanel pnlFoundHeader = new JPanel(new GridLayout(3, 1, 2, 2));
        pnlFoundHeader.setOpaque(false);

        lblStudentFullName = new JLabel("👤 Họ và tên: ...");
        lblStudentFullName.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblStudentFullName.setForeground(new Color(15, 23, 42));

        lblStudentMeta = new JLabel("Mã SV: ...  |  Lớp: ...");
        lblStudentMeta.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblStudentMeta.setForeground(new Color(71, 85, 105));

        lblStudentBorrowSummary = new JLabel("Tình trạng: ...");
        lblStudentBorrowSummary.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblStudentBorrowSummary.setForeground(new Color(30, 41, 59));

        pnlFoundHeader.add(lblStudentFullName);
        pnlFoundHeader.add(lblStudentMeta);
        pnlFoundHeader.add(lblStudentBorrowSummary);

        // Danh sách các phiếu đang mượn/quá hạn
        pnlStudentActiveBorrowsContainer = new JPanel();
        pnlStudentActiveBorrowsContainer.setLayout(new BoxLayout(pnlStudentActiveBorrowsContainer, BoxLayout.Y_AXIS));
        pnlStudentActiveBorrowsContainer.setBackground(Color.WHITE);

        JScrollPane scrollBorrows = new JScrollPane(pnlStudentActiveBorrowsContainer);
        scrollBorrows.setBorder(new LineBorder(new Color(226, 232, 240), 1, true));
        scrollBorrows.setPreferredSize(new Dimension(0, 85));
        scrollBorrows.setMaximumSize(new Dimension(Integer.MAX_VALUE, 110));
        scrollBorrows.getViewport().setBackground(Color.WHITE);

        // Banner đánh giá điều kiện mượn
        pnlEligibilityBanner = new JPanel(new BorderLayout());
        pnlEligibilityBanner.setBorder(new CompoundBorder(
                new LineBorder(new Color(34, 197, 94), 1, true),
                new EmptyBorder(6, 8, 6, 8)
        ));
        pnlEligibilityBanner.setBackground(new Color(240, 253, 244));

        lblEligibilityStatus = new JLabel("✔ ĐỦ ĐIỀU KIỆN MƯỢN SÁCH");
        lblEligibilityStatus.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        pnlEligibilityBanner.add(lblEligibilityStatus, BorderLayout.CENTER);

        JPanel pnlFoundCenter = new JPanel(new BorderLayout(0, 6));
        pnlFoundCenter.setOpaque(false);
        pnlFoundCenter.add(scrollBorrows, BorderLayout.CENTER);
        pnlFoundCenter.add(pnlEligibilityBanner, BorderLayout.SOUTH);

        pnlFound.add(pnlFoundHeader, BorderLayout.NORTH);
        pnlFound.add(pnlFoundCenter, BorderLayout.CENTER);

        cardStudentResultWrapper.add(pnlHint, "HINT");
        cardStudentResultWrapper.add(pnlNotFound, "NOT_FOUND");
        cardStudentResultWrapper.add(pnlFound, "FOUND");
        studentResultCardLayout.show(cardStudentResultWrapper, "HINT");

        formContainer.add(cardStudentResultWrapper);
        formContainer.add(Box.createVerticalStrut(8));

        // 4. Khung chọn thời gian mượn và nút Xác nhận (chỉ hiện khi đủ điều kiện)
        pnlBorrowDurationContainer = new JPanel(new BorderLayout(6, 8));
        pnlBorrowDurationContainer.setOpaque(false);

        JPanel durationInputRow = new JPanel(new BorderLayout(8, 4));
        durationInputRow.setOpaque(false);

        JLabel lblDays = new JLabel("Số ngày mượn:");
        lblDays.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblDays.setForeground(new Color(30, 41, 59));

        spBorrowDays = new JSpinner(new SpinnerNumberModel(14, 1, 90, 1));
        spBorrowDays.setFont(new Font("Segoe UI", Font.BOLD, 12));
        spBorrowDays.setPreferredSize(new Dimension(75, 28));

        JPanel spBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        spBox.setOpaque(false);
        spBox.add(lblDays);
        spBox.add(spBorrowDays);

        // Preset chips row
        JPanel durationChips = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        durationChips.setOpaque(false);

        ModernButton btn7d = new ModernButton("7 ngày", new Color(100, 116, 139));
        btn7d.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        btn7d.setPreferredSize(new Dimension(65, 26));
        btn7d.setBorderRadius(5);
        btn7d.addActionListener(e -> spBorrowDays.setValue(7));

        ModernButton btn14d = new ModernButton("14 ngày", new Color(100, 116, 139));
        btn14d.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        btn14d.setPreferredSize(new Dimension(70, 26));
        btn14d.setBorderRadius(5);
        btn14d.addActionListener(e -> spBorrowDays.setValue(14));

        ModernButton btn30d = new ModernButton("30 ngày", new Color(100, 116, 139));
        btn30d.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        btn30d.setPreferredSize(new Dimension(70, 26));
        btn30d.setBorderRadius(5);
        btn30d.addActionListener(e -> spBorrowDays.setValue(30));

        durationChips.add(btn7d);
        durationChips.add(btn14d);
        durationChips.add(btn30d);

        durationInputRow.add(spBox, BorderLayout.NORTH);
        durationInputRow.add(durationChips, BorderLayout.SOUTH);

        btnConfirmBorrow = new ModernButton("XÁC NHẬN MƯỢN SÁCH", new Color(5, 150, 105), ModernButton.IconType.ARROW_RIGHT);
        btnConfirmBorrow.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnConfirmBorrow.setPreferredSize(new Dimension(0, 40));
        btnConfirmBorrow.setBorderRadius(8);
        btnConfirmBorrow.addActionListener(e -> executeBorrowCurrentBook());

        pnlBorrowDurationContainer.add(durationInputRow, BorderLayout.NORTH);
        pnlBorrowDurationContainer.add(btnConfirmBorrow, BorderLayout.SOUTH);
        pnlBorrowDurationContainer.setVisible(false); // Ẩn mặc định cho đến khi kiểm tra đủ điều kiện

        formContainer.add(pnlBorrowDurationContainer);

        pnlDetail.add(formContainer, BorderLayout.CENTER);

        JScrollPane scrollDetail = new JScrollPane(pnlDetail);
        scrollDetail.setBorder(null);
        scrollDetail.setOpaque(false);
        scrollDetail.getViewport().setOpaque(false);
        scrollDetail.getVerticalScrollBar().setUnitIncrement(14);

        cardDetailWrapper.add(pnlPlaceholder, "PLACEHOLDER");
        cardDetailWrapper.add(scrollDetail, "DETAIL");
        detailCardLayout.show(cardDetailWrapper, "PLACEHOLDER");

        return cardDetailWrapper;
    }

    private void onStudentIdInputChanged() {
        if (txtBorrowStudentId == null) return;
        String currentText = txtBorrowStudentId.getText().trim();
        if (currentVerifiedStudent != null && !currentText.equalsIgnoreCase(currentVerifiedStudent.getId())) {
            currentVerifiedStudent = null;
            currentVerifiedBorrows.clear();
            isCurrentStudentEligible = false;
            studentResultCardLayout.show(cardStudentResultWrapper, "HINT");
            pnlBorrowDurationContainer.setVisible(false);
        }
    }

    private void checkStudentAction() {
        if (currentSelectedBook == null) {
            toastBanner.showNotification("Vui lòng chọn 1 cuốn sách từ bảng trước khi kiểm tra!", false);
            return;
        }

        String sid = txtBorrowStudentId.getText().trim();
        if (sid.isEmpty()) {
            toastBanner.showNotification("Vui lòng nhập Mã số sinh viên để kiểm tra!", false);
            txtBorrowStudentId.requestFocusInWindow();
            return;
        }

        try {
            Student s = libraryService.getStudentById(sid);
            if (s == null) {
                currentVerifiedStudent = null;
                currentVerifiedBorrows.clear();
                isCurrentStudentEligible = false;
                studentResultCardLayout.show(cardStudentResultWrapper, "NOT_FOUND");
                pnlBorrowDurationContainer.setVisible(false);
                toastBanner.showNotification("Không tìm thấy sinh viên có MSSV: " + sid, false);
                return;
            }

            currentVerifiedStudent = s;
            currentVerifiedBorrows = libraryService.getBorrowRecordsByStudent(s.getId());

            displayStudentFound(s, currentVerifiedBorrows);
            updateBorrowEligibilityUI();

            toastBanner.showNotification("Đã tìm thấy sinh viên: " + s.getFullName(), true);

        } catch (RemoteException ex) {
            handleRemoteError("Lỗi kết nối khi kiểm tra sinh viên: ", ex);
        }
    }

    private void displayStudentFound(Student s, List<BorrowRecord> borrows) {
        lblStudentFullName.setText("👤 Họ và tên: " + s.getFullName());
        lblStudentMeta.setText("MSSV: " + s.getId() + "  |  Lớp: " + (s.getClassName() != null ? s.getClassName() : "N/A"));

        int activeCount = 0;
        int overdueCount = 0;
        List<BorrowRecord> activeRecords = new ArrayList<>();

        if (borrows != null) {
            for (BorrowRecord r : borrows) {
                if (!BorrowRecord.STATUS_RETURNED.equals(r.getStatus())) {
                    activeCount++;
                    activeRecords.add(r);
                    if (BorrowRecord.STATUS_OVERDUE.equals(r.getStatus())) {
                        overdueCount++;
                    }
                }
            }
        }

        if (activeCount == 0) {
            lblStudentBorrowSummary.setText("<html><font color='#16a34a'><b>✔ Hiện không giữ cuốn sách nào (Lịch sử tốt).</b></font></html>");
        } else {
            String summary = String.format("<html>Đang giữ: <b>%d</b> cuốn sách", activeCount);
            if (overdueCount > 0) {
                summary += String.format(" - <font color='#dc2626'><b>Trong đó: %d cuốn QUÁ HẠN ⚠️</b></font>", overdueCount);
            } else {
                summary += " - <font color='#2563eb'>Đều trong hạn mượn</font>";
            }
            summary += "</html>";
            lblStudentBorrowSummary.setText(summary);
        }

        // Render danh sách các phiếu đang mượn / quá hạn
        pnlStudentActiveBorrowsContainer.removeAll();
        if (activeRecords.isEmpty()) {
            JLabel lblNoBorrows = new JLabel("  (Không có sách nào đang mượn)");
            lblNoBorrows.setFont(new Font("Segoe UI", Font.ITALIC, 11));
            lblNoBorrows.setForeground(new Color(100, 116, 139));
            pnlStudentActiveBorrowsContainer.add(lblNoBorrows);
        } else {
            for (BorrowRecord r : activeRecords) {
                boolean isOverdue = BorrowRecord.STATUS_OVERDUE.equals(r.getStatus());
                JPanel itemRow = new JPanel(new BorderLayout(6, 2));
                itemRow.setOpaque(false);
                itemRow.setBorder(new EmptyBorder(3, 4, 3, 4));

                JLabel lblTitle = new JLabel("• " + r.getBookTitle());
                lblTitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
                lblTitle.setForeground(new Color(15, 23, 42));

                String badgeText = isOverdue ? "QUÁ HẠN (" + r.getFormattedDueDate() + ")" : "Hạn: " + r.getFormattedDueDate();
                JLabel lblStatus = new JLabel(badgeText);
                lblStatus.setFont(new Font("Segoe UI", Font.BOLD, 10));
                lblStatus.setForeground(isOverdue ? new Color(220, 38, 38) : new Color(37, 99, 235));

                itemRow.add(lblTitle, BorderLayout.CENTER);
                itemRow.add(lblStatus, BorderLayout.EAST);
                pnlStudentActiveBorrowsContainer.add(itemRow);
            }
        }
        pnlStudentActiveBorrowsContainer.revalidate();
        pnlStudentActiveBorrowsContainer.repaint();

        studentResultCardLayout.show(cardStudentResultWrapper, "FOUND");
    }

    private void updateBorrowEligibilityUI() {
        if (currentVerifiedStudent == null || currentSelectedBook == null) {
            pnlBorrowDurationContainer.setVisible(false);
            isCurrentStudentEligible = false;
            return;
        }

        // 1. Kiểm tra sách quá hạn: Nếu sinh viên có bất kỳ sách nào quá hạn -> KHÔNG cho mượn tiếp
        boolean hasOverdue = false;
        BorrowRecord overdueRecord = null;
        for (BorrowRecord r : currentVerifiedBorrows) {
            if (BorrowRecord.STATUS_OVERDUE.equals(r.getStatus())) {
                hasOverdue = true;
                overdueRecord = r;
                break;
            }
        }

        if (hasOverdue) {
            isCurrentStudentEligible = false;
            pnlEligibilityBanner.setBackground(new Color(254, 242, 242));
            pnlEligibilityBanner.setBorder(new LineBorder(new Color(239, 68, 68), 1, true));
            lblEligibilityStatus.setText("<html><font color='#b91c1c'><b>⛔ TỪ CHỐI MƯỢN:</b> Sinh viên đang có sách <b>QUÁ HẠN</b> chưa trả ('"
                    + (overdueRecord != null ? overdueRecord.getBookTitle() : "")
                    + "')!<br>Phải hoàn trả hết sách quá hạn trước khi được mượn tiếp.</font></html>");
            pnlBorrowDurationContainer.setVisible(false);
            btnConfirmBorrow.setEnabled(false);
            return;
        }

        // 2. Kiểm tra mượn trùng đầu sách: 1 sinh viên chỉ được phép mượn mỗi đầu sách 1 cuốn
        boolean alreadyBorrowingThisBook = false;
        for (BorrowRecord r : currentVerifiedBorrows) {
            if (currentSelectedBook.getId().equalsIgnoreCase(r.getBookId()) && !BorrowRecord.STATUS_RETURNED.equals(r.getStatus())) {
                alreadyBorrowingThisBook = true;
                break;
            }
        }

        if (alreadyBorrowingThisBook) {
            isCurrentStudentEligible = false;
            pnlEligibilityBanner.setBackground(new Color(255, 251, 235));
            pnlEligibilityBanner.setBorder(new LineBorder(new Color(245, 158, 11), 1, true));
            lblEligibilityStatus.setText("<html><font color='#b45309'><b>⛔ TỪ CHỐI MƯỢN:</b> Sinh viên hiện đang giữ 1 cuốn của đầu sách này rồi!<br>"
                    + "Quy định thư viện: 1 sinh viên chỉ được mượn 1 cuốn cho mỗi đầu sách.</font></html>");
            pnlBorrowDurationContainer.setVisible(false);
            btnConfirmBorrow.setEnabled(false);
            return;
        }

        // 3. Kiểm tra số lượng tồn kho khả dụng
        if (currentSelectedBook.getAvailableQuantity() <= 0) {
            isCurrentStudentEligible = false;
            pnlEligibilityBanner.setBackground(new Color(241, 245, 249));
            pnlEligibilityBanner.setBorder(new LineBorder(new Color(203, 213, 225), 1, true));
            lblEligibilityStatus.setText("<html><font color='#64748b'><b>⚠️ TẠM HẾT SÁCH:</b> Đầu sách này hiện không còn bản khả dụng trong kho (0 / "
                    + currentSelectedBook.getTotalQuantity() + ").</font></html>");
            pnlBorrowDurationContainer.setVisible(false);
            btnConfirmBorrow.setEnabled(false);
            return;
        }

        // 4. HỢP LỆ VÀ ĐỦ ĐIỀU KIỆN!
        isCurrentStudentEligible = true;
        pnlEligibilityBanner.setBackground(new Color(240, 253, 244));
        pnlEligibilityBanner.setBorder(new LineBorder(new Color(34, 197, 94), 1, true));
        lblEligibilityStatus.setText("<html><font color='#15803d'><b>✔ ĐỦ ĐIỀU KIỆN MƯỢN:</b> Sinh viên hợp lệ, không nợ sách quá hạn và chưa mượn đầu sách này.</font></html>");

        // Hiển thị khung chọn thời gian mượn và kích hoạt nút
        pnlBorrowDurationContainer.setVisible(true);
        btnConfirmBorrow.setEnabled(true);
        btnConfirmBorrow.setText("XÁC NHẬN MƯỢN SÁCH");
    }

    private void displayBookDetail(Book b) {
        if (b == null) {
            currentSelectedBook = null;
            currentVerifiedStudent = null;
            isCurrentStudentEligible = false;
            detailCardLayout.show(cardDetailWrapper, "PLACEHOLDER");
            return;
        }

        currentSelectedBook = b;
        lblDetailBookId.setText("Mã: " + b.getId());
        lblDetailCategoryBadge.setText(b.getCategory());
        lblDetailTitle.setText("<html>" + b.getTitle() + "</html>");
        lblDetailAuthor.setText("Tác giả: " + b.getAuthor());
        lblDetailYear.setText("Năm xuất bản: " + b.getPublishYear());
        lblDetailIsbn.setText("ISBN: " + (b.getIsbn() != null && !b.getIsbn().isEmpty() ? b.getIsbn() : "N/A"));

        int avail = b.getAvailableQuantity();
        int total = b.getTotalQuantity();
        int pct = (total > 0) ? (avail * 100 / total) : 0;

        progressDetailStock.setValue(pct);
        if (avail > 0) {
            lblDetailStockText.setText("Tình trạng kho: Còn " + avail + " / " + total + " bản sẵn sàng (" + pct + "%)");
            lblDetailStockText.setForeground(new Color(22, 101, 52));
            progressDetailStock.setForeground(new Color(34, 197, 94));
        } else {
            lblDetailStockText.setText("Tình trạng kho: ĐÃ HẾT BẢN KHẢ DỤNG (0 / " + total + ")");
            lblDetailStockText.setForeground(new Color(185, 28, 28));
            progressDetailStock.setForeground(new Color(239, 68, 68));
        }

        // Tự động đánh giá lại quyền mượn nếu đã có sinh viên được xác thực
        if (currentVerifiedStudent != null) {
            updateBorrowEligibilityUI();
        } else {
            studentResultCardLayout.show(cardStudentResultWrapper, "HINT");
            pnlBorrowDurationContainer.setVisible(false);
        }

        detailCardLayout.show(cardDetailWrapper, "DETAIL");
    }

    private void executeBorrowCurrentBook() {
        if (currentSelectedBook == null) {
            toastBanner.showNotification("Vui lòng chọn 1 cuốn sách từ bảng!", false);
            return;
        }

        if (currentVerifiedStudent == null || !isCurrentStudentEligible) {
            toastBanner.showNotification("Vui lòng nhập MSSV và bấm nút 'Kiểm tra' để xác thực điều kiện mượn!", false);
            JOptionPane.showMessageDialog(this,
                    "Vui lòng nhập Mã số sinh viên và bấm nút 'Kiểm tra' để đối chiếu CSDL trước khi mượn sách!",
                    "Chưa kiểm tra sinh viên", JOptionPane.WARNING_MESSAGE);
            txtBorrowStudentId.requestFocusInWindow();
            return;
        }

        if (currentSelectedBook.getAvailableQuantity() <= 0) {
            toastBanner.showNotification("Sách '" + currentSelectedBook.getTitle() + "' hiện đã hết bản mượn.", false);
            return;
        }

        String sid = currentVerifiedStudent.getId();
        String sname = currentVerifiedStudent.getFullName();
        int days = (Integer) spBorrowDays.getValue();

        try {
            ServiceResponse<BorrowRecord> resp = libraryService.borrowBook(sid, sname, currentSelectedBook.getId(), days);
            if (resp.isSuccess()) {
                BorrowRecord rec = resp.getData();
                toastBanner.showNotification("Mượn thành công sách '" + rec.getBookTitle() + "' (Phiếu: " + rec.getId() + ")", true);
                JOptionPane.showMessageDialog(this,
                        "Chúc mừng! Bạn đã hoàn tất thủ tục mượn sách:\n\n" +
                                "• Tên sách: " + rec.getBookTitle() + " [" + rec.getBookId() + "]\n" +
                                "• Sinh viên: " + rec.getStudentName() + " (MSSV: " + rec.getStudentId() + ")\n" +
                                "• Mã phiếu mượn: " + rec.getId() + "\n" +
                                "• Ngày mượn: " + rec.getFormattedBorrowDate() + "\n" +
                                "• Hạn trả: " + rec.getFormattedDueDate() + " (" + days + " ngày)",
                        "Mượn sách thành công", JOptionPane.INFORMATION_MESSAGE);

                refreshBookList();
                loadBorrowRecords(txtFilterStudentId != null ? txtFilterStudentId.getText().trim() : null, currentBorrowFilterMode);

                // Cập nhật lại chi tiết sách sau khi mượn
                Book updated = libraryService.getBookById(currentSelectedBook.getId());
                displayBookDetail(updated);

                // Tự động tra cứu lại sinh viên để cập nhật danh sách phiếu đang giữ và đánh giá lại quyền mượn
                checkStudentAction();

            } else {
                toastBanner.showNotification(resp.getMessage(), false);
                JOptionPane.showMessageDialog(this, resp.getMessage(), "Thông báo từ Máy chủ", JOptionPane.WARNING_MESSAGE);
            }
        } catch (RemoteException ex) {
            handleRemoteError("Lỗi kết nối khi gửi yêu cầu mượn: ", ex);
        }
    }

    /**
     * TÌM KIẾM TOÀN DIỆN:
     * Tìm bất cứ từ khóa nào từ thanh tác vụ: Mã sách, ISBN, Tên, Tác giả, Năm XB...
     */
    private void searchBooksAction() {
        try {
            String kw = (txtSearchKeyword != null) ? txtSearchKeyword.getText().trim().toLowerCase() : "";
            String cat = selectedCategory;

            List<Book> all = libraryService.getAllBooks();
            List<Book> filtered = new ArrayList<>();

            boolean hasCategory = (cat != null && !cat.isEmpty() && !"Tất cả".equalsIgnoreCase(cat));
            String[] searchTokens = kw.split("\\s+");

            for (Book b : all) {
                String id = (b.getId() != null) ? b.getId().toLowerCase() : "";
                String isbn = (b.getIsbn() != null) ? b.getIsbn().toLowerCase() : "";
                String title = (b.getTitle() != null) ? b.getTitle().toLowerCase() : "";
                String author = (b.getAuthor() != null) ? b.getAuthor().toLowerCase() : "";
                String category = (b.getCategory() != null) ? b.getCategory().toLowerCase() : "";
                String year = String.valueOf(b.getPublishYear());
                String total = String.valueOf(b.getTotalQuantity());
                String avail = String.valueOf(b.getAvailableQuantity());

                String combined = String.join(" ", id, isbn, title, author, category, year, total, avail);

                boolean matchKw = true;
                if (!kw.isEmpty()) {
                    for (String token : searchTokens) {
                        if (!token.isEmpty() && !combined.contains(token)) {
                            matchKw = false;
                            break;
                        }
                    }
                }

                boolean matchCat = !hasCategory || b.getCategory().equalsIgnoreCase(cat);

                boolean matchStatus = true;
                if ("AVAILABLE".equals(selectedStockFilter)) {
                    matchStatus = b.getAvailableQuantity() > 0;
                } else if ("OUT_OF_STOCK".equals(selectedStockFilter)) {
                    matchStatus = b.getAvailableQuantity() <= 0;
                }

                if (matchKw && matchCat && matchStatus) {
                    filtered.add(b);
                }
            }

            bookTableModel.setBooks(filtered);
            if (toastBanner != null && (!kw.isEmpty() || hasCategory || !"ALL".equals(selectedStockFilter))) {
                toastBanner.showNotification("Tìm thấy " + filtered.size() + " cuốn sách phù hợp bộ lọc.", true);
            }
        } catch (RemoteException ex) {
            handleRemoteError("Lỗi khi tìm kiếm sách: ", ex);
        }
    }

    private void refreshBookList() {
        try {
            List<Book> list = libraryService.getAllBooks();
            bookTableModel.setBooks(list);
            if (librarianTableModel != null) {
                librarianTableModel.setBooks(list);
            }

            // Update top header badges
            int totalCopies = 0;
            int availCopies = 0;
            for (Book b : list) {
                totalCopies += b.getTotalQuantity();
                availCopies += b.getAvailableQuantity();
            }
            lblTotalBooksBadge.setText("Tổng: " + list.size() + " đầu (" + totalCopies + " bản)");
            lblAvailableCopiesBadge.setText("Bản khả dụng: " + availCopies);

        } catch (RemoteException ex) {
            handleRemoteError("Lỗi tải danh mục sách: ", ex);
        }
    }

    private void loadCategories() {
        try {
            List<String> categories = libraryService.getCategories();
            categoryChipsContainer.removeAll();
            categoryChips.clear();

            // "Tất cả" chip
            QuickFilterChip allChip = new QuickFilterChip("Tất cả", "Tất cả".equalsIgnoreCase(selectedCategory));
            allChip.setOnSelectListener(() -> selectCategory("Tất cả"));
            categoryChips.add(allChip);
            categoryChipsContainer.add(allChip);

            for (String c : categories) {
                QuickFilterChip chip = new QuickFilterChip(c, c.equalsIgnoreCase(selectedCategory));
                chip.setOnSelectListener(() -> selectCategory(c));
                categoryChips.add(chip);
                categoryChipsContainer.add(chip);
            }

            categoryChipsContainer.revalidate();
            categoryChipsContainer.repaint();
        } catch (RemoteException ignored) {
        }
    }

    // =========================================================================
    // TAB 2: QUẢN LÝ MƯỢN / TRẢ SÁCH
    // =========================================================================
    private JPanel createBorrowManagementTab() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(new Color(248, 250, 252));
        panel.setBorder(new EmptyBorder(10, 12, 10, 12));

        // Filter Toolbar Card
        JPanel filterBar = new JPanel(new BorderLayout(10, 0));
        filterBar.setBackground(Color.WHITE);
        filterBar.setBorder(new CompoundBorder(
                new LineBorder(new Color(226, 232, 240), 1, true),
                new EmptyBorder(8, 12, 8, 12)
        ));

        // Left Filter: Multi-student ID input
        JPanel leftSearch = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        leftSearch.setOpaque(false);

        JLabel lblStudentSearch = new JLabel("Mã SV (tìm không giới hạn):");
        lblStudentSearch.setFont(new Font("Segoe UI", Font.BOLD, 13));
        leftSearch.add(lblStudentSearch);

        txtFilterStudentId = new JTextField(24);
        txtFilterStudentId.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtFilterStudentId.setToolTipText("Hỗ trợ nhập nhiều MSSV cách nhau bởi dấu phẩy hoặc khoảng trắng, VD: 123, 2380602621, SV001 SV002");
        txtFilterStudentId.addActionListener(e -> loadBorrowRecords(txtFilterStudentId.getText().trim(), currentBorrowFilterMode));
        leftSearch.add(txtFilterStudentId);

        ModernButton btnSearchStudent = new ModernButton("Tìm phiếu", new Color(59, 130, 246), ModernButton.IconType.SEARCH);
        btnSearchStudent.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        btnSearchStudent.setPreferredSize(new Dimension(105, 30));
        btnSearchStudent.setBorderRadius(6);
        btnSearchStudent.addActionListener(e -> loadBorrowRecords(txtFilterStudentId.getText().trim(), currentBorrowFilterMode));
        leftSearch.add(btnSearchStudent);

        filterBar.add(leftSearch, BorderLayout.WEST);

        // Right Filter: Filter Chips for Status (Tất cả, Đang mượn, Đã trả)
        JPanel rightChips = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        rightChips.setOpaque(false);

        chipBorrowAll = new QuickFilterChip("Tất cả phiếu", true);
        chipBorrowActive = new QuickFilterChip("Phiếu ĐANG MƯỢN", false);
        chipBorrowOverdue = new QuickFilterChip("Phiếu QUÁ HẠN", false);

        chipBorrowAll.setOnSelectListener(() -> {
            currentBorrowFilterMode = "ALL";
            chipBorrowAll.setActive(true);
            chipBorrowActive.setActive(false);
            chipBorrowOverdue.setActive(false);
            loadBorrowRecords(txtFilterStudentId.getText().trim(), "ALL");
        });

        chipBorrowActive.setOnSelectListener(() -> {
            currentBorrowFilterMode = "BORROWING";
            chipBorrowAll.setActive(false);
            chipBorrowActive.setActive(true);
            chipBorrowOverdue.setActive(false);
            loadBorrowRecords(txtFilterStudentId.getText().trim(), "BORROWING");
        });

        chipBorrowOverdue.setOnSelectListener(() -> {
            currentBorrowFilterMode = "OVERDUE";
            chipBorrowAll.setActive(false);
            chipBorrowActive.setActive(false);
            chipBorrowOverdue.setActive(true);
            loadBorrowRecords(txtFilterStudentId.getText().trim(), "OVERDUE");
        });

        rightChips.add(chipBorrowAll);
        rightChips.add(chipBorrowActive);
        rightChips.add(chipBorrowOverdue);

        ModernButton btnClearBorrowFilter = new ModernButton("Xem tất cả", new Color(100, 116, 139), ModernButton.IconType.REFRESH);
        btnClearBorrowFilter.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        btnClearBorrowFilter.setPreferredSize(new Dimension(105, 30));
        btnClearBorrowFilter.setBorderRadius(6);
        btnClearBorrowFilter.addActionListener(e -> {
            txtFilterStudentId.setText("");
            currentBorrowFilterMode = "ALL";
            chipBorrowAll.setActive(true);
            chipBorrowActive.setActive(false);
            chipBorrowOverdue.setActive(false);
            loadBorrowRecords(null, "ALL");
        });
        rightChips.add(btnClearBorrowFilter);

        filterBar.add(rightChips, BorderLayout.EAST);
        panel.add(filterBar, BorderLayout.NORTH);

        // Borrow Records Table
        String[] columns = {"Mã phiếu", "Mã SV", "Tên sinh viên", "Mã sách", "Tên sách", "Ngày mượn", "Hạn trả", "Ngày trả", "Trạng thái"};
        borrowTableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tblBorrows = new JTable(borrowTableModel);
        tblBorrows.setRowHeight(34);
        tblBorrows.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        tblBorrows.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 13));
        tblBorrows.getTableHeader().setBackground(new Color(241, 245, 249));
        tblBorrows.getTableHeader().setPreferredSize(new Dimension(0, 36));
        tblBorrows.setSelectionBackground(new Color(37, 99, 235));
        tblBorrows.setSelectionForeground(Color.WHITE);

        ModernTableCellRenderer centerBorrowRenderer = new ModernTableCellRenderer(SwingConstants.CENTER);
        ModernTableCellRenderer leftBorrowRenderer = new ModernTableCellRenderer(SwingConstants.LEFT);

        tblBorrows.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int row = tblBorrows.rowAtPoint(e.getPoint());
                if (row != hoveredBorrowRow) {
                    hoveredBorrowRow = row;
                    centerBorrowRenderer.setHoveredRow(row);
                    leftBorrowRenderer.setHoveredRow(row);
                    tblBorrows.repaint();
                }
            }
        });
        tblBorrows.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseExited(MouseEvent e) {
                hoveredBorrowRow = -1;
                centerBorrowRenderer.setHoveredRow(-1);
                leftBorrowRenderer.setHoveredRow(-1);
                tblBorrows.repaint();
            }
        });

        tblBorrows.getColumnModel().getColumn(0).setCellRenderer(centerBorrowRenderer);
        tblBorrows.getColumnModel().getColumn(1).setCellRenderer(centerBorrowRenderer);
        tblBorrows.getColumnModel().getColumn(2).setCellRenderer(leftBorrowRenderer);
        tblBorrows.getColumnModel().getColumn(3).setCellRenderer(centerBorrowRenderer);
        tblBorrows.getColumnModel().getColumn(4).setCellRenderer(leftBorrowRenderer);
        tblBorrows.getColumnModel().getColumn(5).setCellRenderer(centerBorrowRenderer);
        tblBorrows.getColumnModel().getColumn(6).setCellRenderer(centerBorrowRenderer);
        tblBorrows.getColumnModel().getColumn(7).setCellRenderer(centerBorrowRenderer);
        tblBorrows.getColumnModel().getColumn(8).setCellRenderer(new BadgeTableCellRenderer());

        tblBorrows.getColumnModel().getColumn(0).setPreferredWidth(85);
        tblBorrows.getColumnModel().getColumn(1).setPreferredWidth(105);
        tblBorrows.getColumnModel().getColumn(2).setPreferredWidth(160);
        tblBorrows.getColumnModel().getColumn(3).setPreferredWidth(80);
        tblBorrows.getColumnModel().getColumn(4).setPreferredWidth(230);
        tblBorrows.getColumnModel().getColumn(5).setPreferredWidth(130);
        tblBorrows.getColumnModel().getColumn(6).setPreferredWidth(130);
        tblBorrows.getColumnModel().getColumn(7).setPreferredWidth(130);
        tblBorrows.getColumnModel().getColumn(8).setPreferredWidth(125);

        JScrollPane scrollPane = new JScrollPane(tblBorrows);
        scrollPane.setBorder(new LineBorder(new Color(226, 232, 240), 1));
        panel.add(scrollPane, BorderLayout.CENTER);

        // Bottom Action Bar: Nút Trả Sách
        JPanel bottomBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 8));
        bottomBar.setBackground(new Color(248, 250, 252));

        ModernButton btnReturnBook = new ModernButton(
                "TRẢ CUỐN SÁCH THEO PHIẾU ĐÃ CHỌN",
                new Color(37, 99, 235),
                ModernButton.IconType.ARROW_LEFT
        );
        btnReturnBook.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnReturnBook.setPreferredSize(new Dimension(320, 42));
        btnReturnBook.setBorderRadius(8);
        btnReturnBook.addActionListener(e -> returnBookAction());

        bottomBar.add(btnReturnBook);
        panel.add(bottomBar, BorderLayout.SOUTH);

        return panel;
    }

    private void loadBorrowRecords(String studentIdInput, String filterMode) {
        try {
            List<BorrowRecord> allRecords = libraryService.getAllBorrowRecords();

            List<String> targetIds = new ArrayList<>();
            if (studentIdInput != null && !studentIdInput.trim().isEmpty()) {
                String[] tokens = studentIdInput.trim().split("[,;\\s|]+");
                for (String t : tokens) {
                    String clean = t.trim().toUpperCase();
                    if (!clean.isEmpty()) {
                        targetIds.add(clean);
                    }
                }
            }

            List<BorrowRecord> displayList = new ArrayList<>();
            for (BorrowRecord r : allRecords) {
                boolean matchStudent = true;
                if (!targetIds.isEmpty()) {
                    matchStudent = false;
                    String sid = (r.getStudentId() != null) ? r.getStudentId().toUpperCase() : "";
                    for (String tid : targetIds) {
                        if (sid.contains(tid) || tid.contains(sid)) {
                            matchStudent = true;
                            break;
                        }
                    }
                }
                if (!matchStudent) continue;

                String recordStatus = r.getStatus();
                boolean isReturned = BorrowRecord.STATUS_RETURNED.equalsIgnoreCase(recordStatus);
                boolean isOverdue = BorrowRecord.STATUS_OVERDUE.equalsIgnoreCase(recordStatus);
                if ("BORROWING".equalsIgnoreCase(filterMode)) {
                    if (!isReturned) displayList.add(r);
                } else if ("OVERDUE".equalsIgnoreCase(filterMode)) {
                    if (isOverdue) displayList.add(r);
                } else {
                    displayList.add(r);
                }
            }

            borrowTableModel.setRowCount(0);
            for (BorrowRecord r : displayList) {
                borrowTableModel.addRow(new Object[]{
                        r.getId(),
                        r.getStudentId(),
                        r.getStudentName(),
                        r.getBookId(),
                        r.getBookTitle(),
                        r.getFormattedBorrowDate(),
                        r.getFormattedDueDate(),
                        r.getFormattedReturnDate(),
                        r.getStatusDisplay()
                });
            }

            String msg = "Hiển thị " + displayList.size() + " phiếu mượn ";
            if ("BORROWING".equalsIgnoreCase(filterMode)) msg += "ĐANG MƯỢN";
            else if ("OVERDUE".equalsIgnoreCase(filterMode)) msg += "QUÁ HẠN";
            else msg += "toàn bộ";
            if (!targetIds.isEmpty()) msg += " (Khớp với " + targetIds.size() + " mã SV)";

            if (toastBanner != null) {
                toastBanner.showNotification(msg, true);
            }
        } catch (RemoteException ex) {
            handleRemoteError("Lỗi tải danh sách phiếu mượn: ", ex);
        }
    }

    private void returnBookAction() {
        int selectedRow = tblBorrows.getSelectedRow();
        if (selectedRow < 0) {
            toastBanner.showNotification("Vui lòng chọn 1 phiếu mượn từ bảng để trả sách!", false);
            JOptionPane.showMessageDialog(this, "Vui lòng chọn 1 phiếu mượn từ bảng để trả sách!", "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String recordId = (String) borrowTableModel.getValueAt(selectedRow, 0);
        String status = (String) borrowTableModel.getValueAt(selectedRow, 8);
        String bookTitle = (String) borrowTableModel.getValueAt(selectedRow, 4);

        if ("Đã trả".equals(status)) {
            toastBanner.showNotification("Phiếu mượn " + recordId + " đã được trả trước đó!", false);
            JOptionPane.showMessageDialog(this, "Phiếu mượn này đã được trả trước đó!", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
                "Xác nhận trả sách: '" + bookTitle + "' (Mã phiếu: " + recordId + ")?",
                "Xác nhận trả sách", JOptionPane.YES_NO_OPTION);

        if (confirm == JOptionPane.YES_OPTION) {
            try {
                ServiceResponse<BorrowRecord> resp = libraryService.returnBook(recordId);
                if (resp.isSuccess()) {
                    toastBanner.showNotification("Đã trả sách '" + bookTitle + "' thành công!", true);
                    JOptionPane.showMessageDialog(this, resp.getMessage(), "Thành công", JOptionPane.INFORMATION_MESSAGE);
                    loadBorrowRecords(txtFilterStudentId.getText().trim(), currentBorrowFilterMode);
                    refreshBookList();
                } else {
                    toastBanner.showNotification(resp.getMessage(), false);
                    JOptionPane.showMessageDialog(this, resp.getMessage(), "Lỗi từ Server", JOptionPane.ERROR_MESSAGE);
                }
            } catch (RemoteException ex) {
                handleRemoteError("Lỗi kết nối khi trả sách: ", ex);
            }
        }
    }

    // =========================================================================
    // TAB 3: QUẢN LÝ DANH MỤC SÁCH (THỦ THƯ - 2 CỘT TƯƠNG TÁC)
    // =========================================================================
    private JPanel createLibrarianTab() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBackground(new Color(248, 250, 252));
        panel.setBorder(new EmptyBorder(12, 14, 12, 14));

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        split.setResizeWeight(0.38);
        split.setDividerSize(6);
        split.setBorder(null);

        // LEFT: Form Quản lý Sách
        JPanel formCard = new JPanel(new BorderLayout(10, 10));
        formCard.setBackground(Color.WHITE);
        formCard.setBorder(new CompoundBorder(
                new LineBorder(new Color(226, 232, 240), 1, true),
                new EmptyBorder(14, 16, 14, 16)
        ));

        JLabel lblFormTitle = new JLabel("BIỂU MẪU THÔNG TIN SÁCH");
        lblFormTitle.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblFormTitle.setForeground(new Color(30, 41, 59));
        formCard.add(lblFormTitle, BorderLayout.NORTH);

        JPanel gridFields = new JPanel(new GridBagLayout());
        gridFields.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 4, 6, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        txtBookId = new JTextField(12);
        txtBookIsbn = new JTextField(12);
        txtBookTitle = new JTextField(20);
        txtBookAuthor = new JTextField(16);
        txtBookCategory = new JTextField(12);
        txtBookYear = new JTextField("2024", 8);
        txtBookQty = new JTextField("5", 8);

        addFormField(gridFields, gbc, 0, "Mã sách (*):", txtBookId);
        addFormField(gridFields, gbc, 1, "Mã ISBN:", txtBookIsbn);
        addFormField(gridFields, gbc, 2, "Tên sách (*):", txtBookTitle);
        addFormField(gridFields, gbc, 3, "Tác giả:", txtBookAuthor);
        addFormField(gridFields, gbc, 4, "Thể loại:", txtBookCategory);
        addFormField(gridFields, gbc, 5, "Năm xuất bản:", txtBookYear);
        addFormField(gridFields, gbc, 6, "Số lượng nhập kho:", txtBookQty);

        formCard.add(gridFields, BorderLayout.CENTER);

        // Action Buttons
        JPanel btnPanel = new JPanel(new GridLayout(2, 2, 8, 8));
        btnPanel.setOpaque(false);

        ModernButton btnAdd = new ModernButton("Thêm Mới", new Color(5, 150, 105), ModernButton.IconType.PLUS);
        btnAdd.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnAdd.setBorderRadius(6);
        btnAdd.addActionListener(e -> addBookAction());

        ModernButton btnUpdate = new ModernButton("Cập Nhật", new Color(37, 99, 235), ModernButton.IconType.CHECK);
        btnUpdate.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnUpdate.setBorderRadius(6);
        btnUpdate.addActionListener(e -> updateBookAction());

        ModernButton btnDelete = new ModernButton("Xóa Sách", new Color(220, 38, 38), ModernButton.IconType.TRASH);
        btnDelete.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnDelete.setBorderRadius(6);
        btnDelete.addActionListener(e -> deleteSelectedBookAction());

        ModernButton btnClear = new ModernButton("Làm Mới Form", new Color(100, 116, 139), ModernButton.IconType.REFRESH);
        btnClear.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        btnClear.setBorderRadius(6);
        btnClear.addActionListener(e -> clearBookForm());

        btnPanel.add(btnAdd);
        btnPanel.add(btnUpdate);
        btnPanel.add(btnDelete);
        btnPanel.add(btnClear);

        formCard.add(btnPanel, BorderLayout.SOUTH);
        split.setLeftComponent(formCard);

        // RIGHT: Live Catalog Table Preview (Clicking a row auto-populates the form)
        librarianTableModel = new BookTableModel();
        tblLibrarianBooks = new JTable(librarianTableModel);
        tblLibrarianBooks.setRowHeight(32);
        tblLibrarianBooks.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        tblLibrarianBooks.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        tblLibrarianBooks.getTableHeader().setBackground(new Color(241, 245, 249));
        tblLibrarianBooks.getTableHeader().setPreferredSize(new Dimension(0, 32));
        tblLibrarianBooks.setSelectionBackground(new Color(37, 99, 235));
        tblLibrarianBooks.setSelectionForeground(Color.WHITE);

        ModernTableCellRenderer centerLibRenderer = new ModernTableCellRenderer(SwingConstants.CENTER);
        ModernTableCellRenderer leftLibRenderer = new ModernTableCellRenderer(SwingConstants.LEFT);

        tblLibrarianBooks.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int row = tblLibrarianBooks.rowAtPoint(e.getPoint());
                if (row != hoveredLibrarianRow) {
                    hoveredLibrarianRow = row;
                    centerLibRenderer.setHoveredRow(row);
                    leftLibRenderer.setHoveredRow(row);
                    tblLibrarianBooks.repaint();
                }
            }
        });
        tblLibrarianBooks.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseExited(MouseEvent e) {
                hoveredLibrarianRow = -1;
                centerLibRenderer.setHoveredRow(-1);
                leftLibRenderer.setHoveredRow(-1);
                tblLibrarianBooks.repaint();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                int row = tblLibrarianBooks.getSelectedRow();
                if (row >= 0) {
                    Book b = librarianTableModel.getBookAt(row);
                    if (b != null) {
                        txtBookId.setText(b.getId());
                        txtBookIsbn.setText(b.getIsbn() != null ? b.getIsbn() : "");
                        txtBookTitle.setText(b.getTitle());
                        txtBookAuthor.setText(b.getAuthor());
                        txtBookCategory.setText(b.getCategory());
                        txtBookYear.setText(String.valueOf(b.getPublishYear()));
                        txtBookQty.setText(String.valueOf(b.getTotalQuantity()));
                    }
                }
            }
        });

        tblLibrarianBooks.getColumnModel().getColumn(0).setCellRenderer(centerLibRenderer);
        tblLibrarianBooks.getColumnModel().getColumn(1).setCellRenderer(leftLibRenderer);
        tblLibrarianBooks.getColumnModel().getColumn(2).setCellRenderer(leftLibRenderer);
        tblLibrarianBooks.getColumnModel().getColumn(3).setCellRenderer(leftLibRenderer);
        tblLibrarianBooks.getColumnModel().getColumn(4).setCellRenderer(leftLibRenderer);
        tblLibrarianBooks.getColumnModel().getColumn(5).setCellRenderer(centerLibRenderer);
        tblLibrarianBooks.getColumnModel().getColumn(6).setCellRenderer(centerLibRenderer);
        tblLibrarianBooks.getColumnModel().getColumn(7).setCellRenderer(centerLibRenderer);
        tblLibrarianBooks.getColumnModel().getColumn(8).setCellRenderer(new BadgeTableCellRenderer());

        JScrollPane scrollLibTable = new JScrollPane(tblLibrarianBooks);
        scrollLibTable.setBorder(new LineBorder(new Color(226, 232, 240), 1));

        JPanel rightWrapper = new JPanel(new BorderLayout(6, 6));
        rightWrapper.setOpaque(false);

        JLabel lblHint = new JLabel("Nhấp chọn 1 dòng sách trong bảng để tự động nạp dữ liệu vào biểu mẫu chỉnh sửa bên trái.");
        lblHint.setFont(new Font("Segoe UI", Font.ITALIC, 11));
        lblHint.setForeground(new Color(100, 116, 139));
        rightWrapper.add(lblHint, BorderLayout.NORTH);
        rightWrapper.add(scrollLibTable, BorderLayout.CENTER);

        split.setRightComponent(rightWrapper);
        panel.add(split, BorderLayout.CENTER);

        return panel;
    }

    private void addFormField(JPanel p, GridBagConstraints gbc, int row, String label, JComponent comp) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0.3;
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        p.add(lbl, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.7;
        comp.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        p.add(comp, gbc);
    }

    private void addBookAction() {
        String id = txtBookId.getText().trim();
        String title = txtBookTitle.getText().trim();
        String author = txtBookAuthor.getText().trim();
        String category = txtBookCategory.getText().trim();
        String isbn = txtBookIsbn.getText().trim();

        if (id.isEmpty() || title.isEmpty()) {
            toastBanner.showNotification("Mã sách và Tên sách bắt buộc phải nhập!", false);
            JOptionPane.showMessageDialog(this, "Mã sách và Tên sách bắt buộc phải nhập!", "Lỗi nhập liệu", JOptionPane.ERROR_MESSAGE);
            return;
        }

        int year = 2024;
        int qty = 1;
        try {
            year = Integer.parseInt(txtBookYear.getText().trim());
            qty = Integer.parseInt(txtBookQty.getText().trim());
            if (qty <= 0) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            toastBanner.showNotification("Năm XB và Số lượng phải là số nguyên dương hợp lệ!", false);
            JOptionPane.showMessageDialog(this, "Năm XB và Số lượng phải là số nguyên dương hợp lệ!", "Lỗi", JOptionPane.ERROR_MESSAGE);
            return;
        }

        Book book = new Book(id, isbn, title, author, category.isEmpty() ? "Tổng hợp" : category, year, qty, qty);
        try {
            ServiceResponse<Book> resp = libraryService.addBook(book);
            if (resp.isSuccess()) {
                toastBanner.showNotification("Đã thêm sách mới: " + book.getTitle(), true);
                JOptionPane.showMessageDialog(this, "Thêm sách thành công: " + book.getTitle(), "Thông báo", JOptionPane.INFORMATION_MESSAGE);
                clearBookForm();
                refreshBookList();
                loadCategories();
            } else {
                toastBanner.showNotification(resp.getMessage(), false);
                JOptionPane.showMessageDialog(this, resp.getMessage(), "Lỗi", JOptionPane.WARNING_MESSAGE);
            }
        } catch (RemoteException ex) {
            handleRemoteError("Lỗi khi thêm sách: ", ex);
        }
    }

    private void updateBookAction() {
        String id = txtBookId.getText().trim();
        String title = txtBookTitle.getText().trim();
        String author = txtBookAuthor.getText().trim();
        String category = txtBookCategory.getText().trim();
        String isbn = txtBookIsbn.getText().trim();

        if (id.isEmpty() || title.isEmpty()) {
            toastBanner.showNotification("Mã sách và Tên sách bắt buộc phải nhập!", false);
            JOptionPane.showMessageDialog(this, "Vui lòng chọn 1 cuốn sách để cập nhật!", "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int year = 2024;
        int qty = 1;
        try {
            year = Integer.parseInt(txtBookYear.getText().trim());
            qty = Integer.parseInt(txtBookQty.getText().trim());
            if (qty <= 0) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            toastBanner.showNotification("Năm XB và Số lượng phải hợp lệ!", false);
            return;
        }

        Book book = new Book(id, isbn, title, author, category.isEmpty() ? "Tổng hợp" : category, year, qty, qty);
        try {
            ServiceResponse<Book> resp = libraryService.updateBook(book);
            if (resp.isSuccess()) {
                toastBanner.showNotification("Cập nhật thành công: " + book.getTitle(), true);
                JOptionPane.showMessageDialog(this, "Đã cập nhật thông tin sách thành công!", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
                refreshBookList();
                loadCategories();
            } else {
                toastBanner.showNotification(resp.getMessage(), false);
                JOptionPane.showMessageDialog(this, resp.getMessage(), "Lỗi cập nhật", JOptionPane.WARNING_MESSAGE);
            }
        } catch (RemoteException ex) {
            handleRemoteError("Lỗi khi cập nhật sách: ", ex);
        }
    }

    private void deleteSelectedBookAction() {
        int row = tblBooks.getSelectedRow();
        if (row < 0 && tblLibrarianBooks != null) {
            row = tblLibrarianBooks.getSelectedRow();
        }

        if (row < 0) {
            toastBanner.showNotification("Vui lòng chọn 1 cuốn sách trước khi nhấn Xóa!", false);
            JOptionPane.showMessageDialog(this, "Vui lòng chọn 1 cuốn sách từ bảng trước khi nhấn Xóa!", "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Book book = (tblLibrarianBooks != null && tblLibrarianBooks.getSelectedRow() >= 0)
                ? librarianTableModel.getBookAt(tblLibrarianBooks.getSelectedRow())
                : bookTableModel.getBookAt(tblBooks.getSelectedRow());

        if (book == null) return;

        int confirm = JOptionPane.showConfirmDialog(this,
                "Bạn có chắc muốn xóa cuốn sách: [" + book.getId() + "] " + book.getTitle() + "?",
                "Xác nhận xóa", JOptionPane.YES_NO_OPTION);

        if (confirm == JOptionPane.YES_OPTION) {
            try {
                ServiceResponse<Void> resp = libraryService.deleteBook(book.getId());
                if (resp.isSuccess()) {
                    toastBanner.showNotification("Đã xóa sách '" + book.getTitle() + "' thành công!", true);
                    JOptionPane.showMessageDialog(this, "Đã xóa sách thành công!", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
                    clearBookForm();
                    refreshBookList();
                    loadCategories();
                } else {
                    toastBanner.showNotification(resp.getMessage(), false);
                    JOptionPane.showMessageDialog(this, resp.getMessage(), "Không thể xóa", JOptionPane.WARNING_MESSAGE);
                }
            } catch (RemoteException ex) {
                handleRemoteError("Lỗi khi xóa sách: ", ex);
            }
        }
    }

    private void clearBookForm() {
        txtBookId.setText("");
        txtBookIsbn.setText("");
        txtBookTitle.setText("");
        txtBookAuthor.setText("");
        txtBookCategory.setText("");
        txtBookYear.setText("2024");
        txtBookQty.setText("5");
    }

    private void handleRemoteError(String msg, Exception ex) {
        lblConnectionStatus.setText("Trạng thái RMI: Mất kết nối tới máy chủ!");
        lblConnectionStatus.setForeground(Color.RED);
        if (toastBanner != null) {
            toastBanner.showNotification("Mất kết nối tới máy chủ RMI!", false);
        }
        JOptionPane.showMessageDialog(this, msg + "\n" + ex.getMessage(), "Lỗi mạng RMI", JOptionPane.ERROR_MESSAGE);
    }
}
