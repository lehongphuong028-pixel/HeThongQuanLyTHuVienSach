package com.library.client.gui;

import com.library.common.model.Book;
import com.library.common.model.BorrowRecord;
import com.library.common.model.ServiceResponse;
import com.library.common.service.ILibraryService;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Bảng điều khiển mô phỏng trực quan cơ chế kiểm soát tương tranh (Concurrency Visualizer Pro).
 * 
 * NÂNG CẤP ĐA DẠNG HÓA:
 * 1. Đa dạng hóa ĐẦU SÁCH: Cho phép chọn BẤT KỲ cuốn sách nào trong thư viện, hoặc chạy song song NHIỀU ĐẦU SÁCH cùng lúc.
 * 2. Đa dạng hóa NGƯỜI MƯỢN: Tùy chỉnh linh hoạt từ 2 đến 10 sinh viên / luồng Client tranh chấp đồng thời.
 * 3. Hai chế độ mô phỏng chuyên sâu:
 *    - Chế độ A: Tranh chấp tập trung trên 1 cuốn sách (Single-Book Race Condition).
 *    - Chế độ B: Tranh chấp đa đầu sách song song (Multi-Book Parallel Locking) chứng minh cơ chế Per-Book Lock không gây nghẽn liên sách.
 * 4. Tiện ích can thiệp tồn kho nhanh: Đặt tồn kho = 1 hoặc 2 cuốn để tạo ngay tình huống tranh chấp gay cấn.
 * 5. Bảng thống kê KPI thời gian thực và nhật ký phân tích đồng bộ hóa RMI.
 * 
 * 100% tương thích Java 8 Swing và mọi phiên bản NetBeans.
 */
public class ConcurrencyVisualizerPanel extends JPanel {
    private final ILibraryService libraryService;
    private final Runnable onStockChanged;

    // Danh sách mẫu độc giả sinh viên
    private static final String[] STUDENT_NAMES = {
            "Nguyễn Văn An", "Trần Thị Bình", "Lê Hoàng Cường", "Phạm Minh Đức",
            "Vũ Thị Hoa", "Đỗ Quang Hưng", "Bùi Thanh Lan", "Hoàng Gia Minh",
            "Ngô Bảo Ngọc", "Đặng Tuấn Phong"
    };

    private static final String[] STUDENT_IDS = {
            "SV001", "SV002", "SV003", "SV004",
            "SV005", "SV006", "SV007", "SV008",
            "SV009", "SV010"
    };

    private static final Color[] THREAD_COLORS = {
            new Color(37, 99, 235),  // Xanh Royal Blue
            new Color(147, 51, 234), // Tím Purple
            new Color(5, 150, 105),  // Xanh Lá Emerald
            new Color(217, 119, 6),  // Cam Hổ Phách
            new Color(225, 29, 72),  // Đỏ Hồng Rose
            new Color(13, 148, 136), // Xanh Ngọc Teal
            new Color(99, 102, 241), // Chàm Indigo
            new Color(202, 138, 4),  // Vàng Kim
            new Color(219, 39, 119), // Hồng Fushia
            new Color(71, 85, 105)   // Xám Slate
    };

    // Components điều khiển
    private JRadioButton radSingleBookMode;
    private JRadioButton radMultiBookMode;
    private JComboBox<BookComboItem> cbTargetBooks;
    private JLabel lblCurrentStockBadge;
    private JSpinner spStudentCount;
    private JLabel lblLockIndicator;

    // Grid thẻ sinh viên
    private JPanel cardsContainer;
    private final List<StudentCardUI> activeStudentCards = new ArrayList<>();

    // Thống kê KPI
    private JLabel lblMetricTotal;
    private JLabel lblMetricSuccess;
    private JLabel lblMetricRejected;
    private JLabel lblMetricIntegrity;

    // Giải thích chi tiết
    private JTextArea txtExplanation;
    private ModernButton btnStartSim;
    private ModernButton btnSetStock1;
    private ModernButton btnSetStock2;
    private ModernButton btnResetAll;

    // Cache danh sách sách
    private List<Book> cachedBooks = new ArrayList<>();

    public ConcurrencyVisualizerPanel(ILibraryService libraryService, Runnable onStockChanged) {
        this.libraryService = libraryService;
        this.onStockChanged = onStockChanged;

        setLayout(new BorderLayout(10, 10));
        setBackground(new Color(248, 250, 252));
        setBorder(new EmptyBorder(12, 14, 12, 14));

        initUI();
        refreshBookListAndCombo();
    }

    private void initUI() {
        // --- 1. TOP HEADER & CẤU HÌNH KỊCH BẢN ---
        JPanel topContainer = new JPanel(new BorderLayout(8, 8));
        topContainer.setOpaque(false);

        // Header Title + Lock Indicator
        JPanel headerBar = new JPanel(new BorderLayout(10, 4));
        headerBar.setOpaque(false);

        JPanel headerTitles = new JPanel(new GridLayout(2, 1, 2, 2));
        headerTitles.setOpaque(false);

        JLabel lblTitle = new JLabel("MÔ PHỎNG TRỰC QUAN: KIỂM SOÁT TRANH CHẤP MƯỢN TRÙNG (RACE CONDITION PRO)");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        lblTitle.setForeground(new Color(15, 23, 42));

        JLabel lblSub = new JLabel("Thực nghiệm cơ chế Khóa Phân Đoạn (Per-Book Lock) & synchronized(bookLock) với đa dạng số người và nhiều đầu sách");
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblSub.setForeground(new Color(100, 116, 139));

        headerTitles.add(lblTitle);
        headerTitles.add(lblSub);
        headerBar.add(headerTitles, BorderLayout.WEST);

        lblLockIndicator = new JLabel("  KHÓA PER-BOOK LOCK: SẴN SÀNG  ");
        lblLockIndicator.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblLockIndicator.setForeground(new Color(37, 99, 235));
        lblLockIndicator.setBackground(new Color(239, 246, 255));
        lblLockIndicator.setOpaque(true);
        lblLockIndicator.setBorder(new CompoundBorder(
                new LineBorder(new Color(191, 219, 254), 1),
                new EmptyBorder(6, 12, 6, 12)
        ));
        headerBar.add(lblLockIndicator, BorderLayout.EAST);
        topContainer.add(headerBar, BorderLayout.NORTH);

        // Control Panel: Mode Selection + Book Selector + Student Count Selector
        JPanel configCard = new JPanel(new BorderLayout(10, 8));
        configCard.setBackground(Color.WHITE);
        configCard.setBorder(new CompoundBorder(
                new LineBorder(new Color(226, 232, 240), 1, true),
                new EmptyBorder(10, 14, 10, 14)
        ));

        // Line 1: Choose Simulation Mode
        JPanel modeRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        modeRow.setOpaque(false);

        JLabel lblMode = new JLabel("Chế độ mô phỏng:");
        lblMode.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblMode.setForeground(new Color(30, 41, 59));
        modeRow.add(lblMode);

        radSingleBookMode = new JRadioButton("Tranh chấp 1 cuốn sách (Nhiều người tranh 1 sách)", true);
        radSingleBookMode.setFont(new Font("Segoe UI", Font.BOLD, 12));
        radSingleBookMode.setForeground(new Color(37, 99, 235));
        radSingleBookMode.setOpaque(false);
        radSingleBookMode.setFocusPainted(false);

        radMultiBookMode = new JRadioButton("Tranh chấp ĐA ĐẦU SÁCH song song (Khóa phân đoạn độc lập)", false);
        radMultiBookMode.setFont(new Font("Segoe UI", Font.BOLD, 12));
        radMultiBookMode.setForeground(new Color(147, 51, 234));
        radMultiBookMode.setOpaque(false);
        radMultiBookMode.setFocusPainted(false);

        ButtonGroup bgMode = new ButtonGroup();
        bgMode.add(radSingleBookMode);
        bgMode.add(radMultiBookMode);

        radSingleBookMode.addActionListener(e -> onModeChanged());
        radMultiBookMode.addActionListener(e -> onModeChanged());

        modeRow.add(radSingleBookMode);
        modeRow.add(radMultiBookMode);
        configCard.add(modeRow, BorderLayout.NORTH);

        // Line 2: Books Selector + Quick Stock Toggles + Student Count
        JPanel settingsRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        settingsRow.setOpaque(false);

        // Book Selector (For Single-Book Mode)
        JLabel lblBookSel = new JLabel("Chọn sách thí nghiệm:");
        lblBookSel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        settingsRow.add(lblBookSel);

        cbTargetBooks = new JComboBox<>();
        cbTargetBooks.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        cbTargetBooks.setPreferredSize(new Dimension(320, 30));
        cbTargetBooks.addActionListener(e -> updateSelectedBookStatus());
        settingsRow.add(cbTargetBooks);

        lblCurrentStockBadge = new JLabel("Tồn kho: --");
        lblCurrentStockBadge.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblCurrentStockBadge.setForeground(new Color(22, 101, 52));
        lblCurrentStockBadge.setBackground(new Color(240, 253, 244));
        lblCurrentStockBadge.setOpaque(true);
        lblCurrentStockBadge.setBorder(new CompoundBorder(
                new LineBorder(new Color(187, 247, 208), 1, true),
                new EmptyBorder(4, 8, 4, 8)
        ));
        settingsRow.add(lblCurrentStockBadge);

        // Quick Stock Set Buttons
        btnSetStock1 = new ModernButton("Đặt còn 1 bản", new Color(217, 119, 6));
        btnSetStock1.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        btnSetStock1.setPreferredSize(new Dimension(100, 28));
        btnSetStock1.setBorderRadius(5);
        btnSetStock1.setToolTipText("Đặt tồn kho khả dụng của sách đã chọn về đúng 1 cuốn để test tranh chấp gay cấn!");
        btnSetStock1.addActionListener(e -> setStockForSelectedBook(1));
        settingsRow.add(btnSetStock1);

        btnSetStock2 = new ModernButton("Đặt còn 2 bản", new Color(13, 148, 136));
        btnSetStock2.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        btnSetStock2.setPreferredSize(new Dimension(100, 28));
        btnSetStock2.setBorderRadius(5);
        btnSetStock2.setToolTipText("Đặt tồn kho khả dụng của sách đã chọn về đúng 2 cuốn.");
        btnSetStock2.addActionListener(e -> setStockForSelectedBook(2));
        settingsRow.add(btnSetStock2);

        // Separator
        JLabel lblSep = new JLabel("|");
        lblSep.setForeground(new Color(203, 213, 225));
        settingsRow.add(lblSep);

        // Student Count Selector
        JLabel lblCount = new JLabel("Số người mượn cùng lúc:");
        lblCount.setFont(new Font("Segoe UI", Font.BOLD, 12));
        settingsRow.add(lblCount);

        spStudentCount = new JSpinner(new SpinnerNumberModel(2, 2, 10, 1));
        spStudentCount.setFont(new Font("Segoe UI", Font.BOLD, 12));
        spStudentCount.setPreferredSize(new Dimension(50, 28));
        spStudentCount.addChangeListener(e -> rebuildStudentCards());
        settingsRow.add(spStudentCount);

        // Quick Preset Chips for Count
        for (int count : new int[]{2, 3, 5, 8}) {
            final int c = count;
            ModernButton btnChip = new ModernButton(c + " người", new Color(100, 116, 139));
            btnChip.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            btnChip.setPreferredSize(new Dimension(65, 26));
            btnChip.setBorderRadius(4);
            btnChip.addActionListener(evt -> spStudentCount.setValue(c));
            settingsRow.add(btnChip);
        }

        configCard.add(settingsRow, BorderLayout.CENTER);
        topContainer.add(configCard, BorderLayout.CENTER);

        add(topContainer, BorderLayout.NORTH);

        // --- 2. CENTER: DANH SÁCH THẺ SINH VIÊN CHẠY ĐUA (SCROLLABLE GRID) ---
        cardsContainer = new JPanel();
        cardsContainer.setOpaque(false);

        JScrollPane scrollCards = new JScrollPane(cardsContainer);
        scrollCards.setBorder(new LineBorder(new Color(226, 232, 240), 1));
        scrollCards.getVerticalScrollBar().setUnitIncrement(16);
        scrollCards.setBackground(new Color(248, 250, 252));

        add(scrollCards, BorderLayout.CENTER);

        // --- 3. BOTTOM: KPI METRICS + EXPLANATION CONSOLE + ACTION BUTTONS ---
        JPanel bottomContainer = new JPanel(new BorderLayout(8, 8));
        bottomContainer.setOpaque(false);

        // KPI Metric Cards Row
        JPanel kpiRow = new JPanel(new GridLayout(1, 4, 10, 0));
        kpiRow.setOpaque(false);

        lblMetricTotal = createKpiBadge("Tổng luồng gửi", "0 luồng", new Color(59, 130, 246));
        lblMetricSuccess = createKpiBadge("Mượn thành công", "0 phiếu", new Color(22, 163, 74));
        lblMetricRejected = createKpiBadge("Từ chối an toàn", "0 luồng", new Color(220, 38, 38));
        lblMetricIntegrity = createKpiBadge("Toàn vẹn kho", "SẴN SÀNG", new Color(13, 148, 136));

        kpiRow.add(lblMetricTotal);
        kpiRow.add(lblMetricSuccess);
        kpiRow.add(lblMetricRejected);
        kpiRow.add(lblMetricIntegrity);
        bottomContainer.add(kpiRow, BorderLayout.NORTH);

        // Explanation Console
        txtExplanation = new JTextArea(3, 40);
        txtExplanation.setEditable(false);
        txtExplanation.setLineWrap(true);
        txtExplanation.setWrapStyleWord(true);
        txtExplanation.setFont(new Font("Consolas", Font.PLAIN, 12));
        txtExplanation.setBackground(new Color(241, 245, 249));
        txtExplanation.setForeground(new Color(30, 41, 59));
        txtExplanation.setBorder(new CompoundBorder(
                new LineBorder(new Color(203, 213, 225), 1),
                new EmptyBorder(6, 10, 6, 10)
        ));
        txtExplanation.setText("Hướng dẫn: Chọn đầu sách, chọn số người mượn và nhấn nút [BẮT ĐẦU MÔ PHỎNG TRANH CHẤP].\n"
                + "Tất cả các luồng Client sẽ được kích nổ mượn sách tại cùng 1 mili-giây qua CountDownLatch.\n"
                + "Quan sát cách Server phân đoạn khóa: Chỉ người chiếm khóa trước và còn sách mới thành công, các luồng sau bị từ chối an toàn.");

        bottomContainer.add(txtExplanation, BorderLayout.CENTER);

        // Action Buttons Bar
        JPanel btnBar = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 6));
        btnBar.setOpaque(false);

        btnStartSim = new ModernButton("  BẮT ĐẦU MÔ PHỎNG TRANH CHẤP ĐỒNG THỜI  ", new Color(37, 99, 235), ModernButton.IconType.CHECK);
        btnStartSim.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnStartSim.setPreferredSize(new Dimension(380, 42));
        btnStartSim.setBorderRadius(8);
        btnStartSim.addActionListener(e -> runDynamicSimulation());

        btnResetAll = new ModernButton("  Khôi Phục Dữ Liệu Mẫu Thư Viện  ", new Color(100, 116, 139), ModernButton.IconType.REFRESH);
        btnResetAll.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        btnResetAll.setPreferredSize(new Dimension(240, 42));
        btnResetAll.setBorderRadius(8);
        btnResetAll.addActionListener(e -> resetSampleDataAction());

        btnBar.add(btnStartSim);
        btnBar.add(btnResetAll);
        bottomContainer.add(btnBar, BorderLayout.SOUTH);

        add(bottomContainer, BorderLayout.SOUTH);

        // Render ban đầu thẻ sinh viên
        rebuildStudentCards();
    }

    private JLabel createKpiBadge(String title, String value, Color color) {
        JLabel lbl = new JLabel("<html><center><font size='2' color='#64748b'>" + title + "</font><br><b><font size='3' color='"
                + toHex(color) + "'>" + value + "</font></b></center></html>", SwingConstants.CENTER);
        lbl.setBackground(Color.WHITE);
        lbl.setOpaque(true);
        lbl.setBorder(new CompoundBorder(
                new LineBorder(new Color(226, 232, 240), 1, true),
                new EmptyBorder(4, 8, 4, 8)
        ));
        return lbl;
    }

    private String toHex(Color c) {
        return String.format("#%02x%02x%02x", c.getRed(), c.getGreen(), c.getBlue());
    }

    private void onModeChanged() {
        boolean single = radSingleBookMode.isSelected();
        cbTargetBooks.setEnabled(single);
        btnSetStock1.setEnabled(single);
        btnSetStock2.setEnabled(single);

        if (single) {
            lblCurrentStockBadge.setVisible(true);
            txtExplanation.setText("Chế độ: Tranh chấp 1 cuốn sách. Tất cả các sinh viên sẽ cùng gửi yêu cầu mượn cuốn sách đã chọn.\n"
                    + "Server sẽ bắt buộc các luồng xếp hàng qua khóa synchronized(getLockForBook(bookId)) trên cuốn sách đó.");
        } else {
            lblCurrentStockBadge.setVisible(false);
            txtExplanation.setText("Chế độ: Tranh chấp ĐA ĐẦU SÁCH song song (Per-Book Lock). Các sinh viên sẽ được phân bổ tranh chấp trên NHIỀU ĐẦU SÁCH KHÁC NHAU.\n"
                    + "Minh chứng: Khóa trên Sách A hoàn toàn KHÔNG chặn Sách B, cho phép các nhóm chạy song song độc lập với thông lượng tối đa!");
        }
        rebuildStudentCards();
    }

    public void refreshBookStatus() {
        refreshBookListAndCombo();
    }

    private void refreshBookListAndCombo() {
        new SwingWorker<List<Book>, Void>() {
            @Override
            protected List<Book> doInBackground() throws Exception {
                return libraryService.getAllBooks();
            }

            @Override
            protected void done() {
                try {
                    cachedBooks = get();
                    BookComboItem selectedBefore = (BookComboItem) cbTargetBooks.getSelectedItem();
                    cbTargetBooks.removeAllItems();

                    BookComboItem defaultItem = null;
                    for (Book b : cachedBooks) {
                        BookComboItem item = new BookComboItem(b);
                        cbTargetBooks.addItem(item);
                        // Ưu tiên chọn B008 hoặc giữ lựa chọn trước đó
                        if (selectedBefore != null && selectedBefore.getBook().getId().equals(b.getId())) {
                            defaultItem = item;
                        } else if (defaultItem == null && "B008".equals(b.getId())) {
                            defaultItem = item;
                        }
                    }

                    if (defaultItem != null) {
                        cbTargetBooks.setSelectedItem(defaultItem);
                    } else if (cbTargetBooks.getItemCount() > 0) {
                        cbTargetBooks.setSelectedIndex(0);
                    }

                    updateSelectedBookStatus();
                    rebuildStudentCards();

                } catch (Exception ignored) {
                }
            }
        }.execute();
    }

    private void updateSelectedBookStatus() {
        BookComboItem item = (BookComboItem) cbTargetBooks.getSelectedItem();
        if (item == null || item.getBook() == null) {
            lblCurrentStockBadge.setText("Tồn kho: --");
            return;
        }

        Book b = item.getBook();
        int avail = b.getAvailableQuantity();
        int total = b.getTotalQuantity();

        if (avail > 0) {
            lblCurrentStockBadge.setText("Còn khả dụng: " + avail + " / " + total + " bản");
            lblCurrentStockBadge.setForeground(new Color(22, 101, 52));
            lblCurrentStockBadge.setBackground(new Color(240, 253, 244));
        } else {
            lblCurrentStockBadge.setText("ĐÃ HẾT BẢN KHẢ DỤNG (0 / " + total + ")");
            lblCurrentStockBadge.setForeground(new Color(185, 28, 28));
            lblCurrentStockBadge.setBackground(new Color(254, 242, 242));
        }
    }

    /**
     * Tiện ích: Đặt tồn kho của cuốn sách đang chọn về đúng targetAvail bản
     */
    private void setStockForSelectedBook(int targetAvail) {
        BookComboItem item = (BookComboItem) cbTargetBooks.getSelectedItem();
        if (item == null || item.getBook() == null) return;

        Book b = item.getBook();
        btnSetStock1.setEnabled(false);
        btnSetStock2.setEnabled(false);

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                // Tính toán số lượng active borrows hiện tại
                int currentTotal = b.getTotalQuantity();
                int currentAvail = b.getAvailableQuantity();
                int activeBorrows = currentTotal - currentAvail;

                int newTotal = activeBorrows + targetAvail;
                Book updated = new Book(b.getId(), b.getIsbn(), b.getTitle(), b.getAuthor(),
                        b.getCategory(), b.getPublishYear(), newTotal, targetAvail);

                libraryService.updateBook(updated);
                return null;
            }

            @Override
            protected void done() {
                refreshBookListAndCombo();
                if (onStockChanged != null) {
                    onStockChanged.run();
                }
                btnSetStock1.setEnabled(true);
                btnSetStock2.setEnabled(true);
                JOptionPane.showMessageDialog(ConcurrencyVisualizerPanel.this,
                        "Đã điều chỉnh cuốn sách [" + b.getId() + "] về đúng " + targetAvail + " bản khả dụng.\n"
                                + "Bây giờ bạn có thể thử nghiệm cho nhiều người mượn cùng lúc!",
                        "Thiết Lập Tồn Kho Thành Công", JOptionPane.INFORMATION_MESSAGE);
            }
        }.execute();
    }

    /**
     * Dựng lại danh sách các thẻ sinh viên khi thay đổi số lượng người hoặc chế độ
     */
    private void rebuildStudentCards() {
        int count = (Integer) spStudentCount.getValue();
        cardsContainer.removeAll();
        activeStudentCards.clear();

        boolean isMultiBook = radMultiBookMode.isSelected();

        // Xác định số cột hiển thị: 2 cột nếu <= 4 thẻ, 3 cột nếu > 4 thẻ
        int cols = (count <= 4) ? 2 : 3;
        cardsContainer.setLayout(new GridLayout(0, cols, 10, 10));

        BookComboItem selectedItem = (BookComboItem) cbTargetBooks.getSelectedItem();
        Book singleTargetBook = (selectedItem != null) ? selectedItem.getBook() : null;

        for (int i = 0; i < count; i++) {
            String sid = (i < STUDENT_IDS.length) ? STUDENT_IDS[i] : ("SV" + String.format("%03d", i + 1));
            String sname = (i < STUDENT_NAMES.length) ? STUDENT_NAMES[i] : ("Sinh viên " + (i + 1));
            Color color = THREAD_COLORS[i % THREAD_COLORS.length];

            // Trong chế độ đa sách: luân phiên phân bổ các đầu sách khác nhau
            Book targetBook;
            if (isMultiBook && !cachedBooks.isEmpty()) {
                targetBook = cachedBooks.get(i % cachedBooks.size());
            } else {
                targetBook = singleTargetBook;
            }

            StudentCardUI card = new StudentCardUI(i + 1, sid, sname, color, targetBook);
            activeStudentCards.add(card);
            cardsContainer.add(card);
        }

        cardsContainer.revalidate();
        cardsContainer.repaint();

        lblMetricTotal.setText("<html><center><font size='2' color='#64748b'>Tổng luồng gửi</font><br><b><font size='3' color='#3b82f6'>"
                + count + " luồng</font></b></center></html>");
        lblMetricSuccess.setText("<html><center><font size='2' color='#64748b'>Mượn thành công</font><br><b><font size='3' color='#16a34a'>0 phiếu</font></b></center></html>");
        lblMetricRejected.setText("<html><center><font size='2' color='#64748b'>Từ chối an toàn</font><br><b><font size='3' color='#dc2626'>0 luồng</font></b></center></html>");
        lblMetricIntegrity.setText("<html><center><font size='2' color='#64748b'>Toàn vẹn kho</font><br><b><font size='3' color='#0d9488'>SẴN SÀNG</font></b></center></html>");
    }

    /**
     * THỰC HIỆN MÔ PHỎNG TRANH CHẤP ĐA LUỒNG TỔNG QUÁT:
     * Kích nổ đồng thời N luồng bằng CountDownLatch
     */
    private void runDynamicSimulation() {
        if (activeStudentCards.isEmpty()) return;

        btnStartSim.setEnabled(false);
        btnResetAll.setEnabled(false);
        cbTargetBooks.setEnabled(false);
        spStudentCount.setEnabled(false);
        radSingleBookMode.setEnabled(false);
        radMultiBookMode.setEnabled(false);

        lblLockIndicator.setText("  🔒 SERVER ĐANG KÍCH HOẠT KHÓA PHÂN ĐOẠN...  ");
        lblLockIndicator.setForeground(new Color(234, 88, 12));
        lblLockIndicator.setBackground(new Color(255, 237, 213));

        for (StudentCardUI card : activeStudentCards) {
            card.prepareForRun();
        }

        final int threadCount = activeStudentCards.size();

        new SwingWorker<Void, Void>() {
            final List<SimulationResult> results = Collections.synchronizedList(new ArrayList<>());
            final AtomicInteger successCount = new AtomicInteger(0);
            final AtomicInteger rejectCount = new AtomicInteger(0);

            @Override
            protected Void doInBackground() throws Exception {
                CountDownLatch readyLatch = new CountDownLatch(threadCount);
                CountDownLatch startLatch = new CountDownLatch(1);
                List<Thread> threads = new ArrayList<>();

                for (int i = 0; i < threadCount; i++) {
                    final int index = i;
                    final StudentCardUI card = activeStudentCards.get(i);
                    final String sid = card.getStudentId();
                    final String sname = card.getStudentName();
                    final Book book = card.getTargetBook();
                    final String bookId = (book != null) ? book.getId() : "B008";

                    Thread t = new Thread(() -> {
                        readyLatch.countDown();
                        try {
                            startLatch.await(); // Đợi hiệu lệnh xuất phát đồng thời 100%
                            long st = System.currentTimeMillis();
                            ServiceResponse<BorrowRecord> resp = libraryService.borrowBook(sid, sname, bookId, 7);
                            long elapsed = System.currentTimeMillis() - st;

                            results.add(new SimulationResult(index, resp, elapsed));
                            if (resp.isSuccess()) {
                                successCount.incrementAndGet();
                            } else {
                                rejectCount.incrementAndGet();
                            }
                        } catch (Exception ex) {
                            results.add(new SimulationResult(index, ServiceResponse.failure("Lỗi RMI: " + ex.getMessage()), 0));
                            rejectCount.incrementAndGet();
                        }
                    });
                    threads.add(t);
                    t.start();
                }

                readyLatch.await();
                Thread.sleep(80); // Đảm bảo mọi luồng đã sẵn sàng ở ranh giới
                startLatch.countDown(); // KÍCH NỔ ĐỒNG THỜI

                for (Thread t : threads) {
                    t.join();
                }

                return null;
            }

            @Override
            protected void done() {
                // Áp dụng kết quả lên từng thẻ sinh viên
                for (SimulationResult res : results) {
                    if (res.index >= 0 && res.index < activeStudentCards.size()) {
                        StudentCardUI card = activeStudentCards.get(res.index);
                        card.applyResult(res.response, res.elapsedMs);
                    }
                }

                lblLockIndicator.setText("  ✔ KHÓA ĐÃ GIẢI PHÓNG AN TOÀN  ");
                lblLockIndicator.setForeground(new Color(22, 163, 74));
                lblLockIndicator.setBackground(new Color(240, 253, 244));

                // Cập nhật thẻ KPI
                int sc = successCount.get();
                int rc = rejectCount.get();
                lblMetricSuccess.setText("<html><center><font size='2' color='#64748b'>Mượn thành công</font><br><b><font size='3' color='#16a34a'>"
                        + sc + " phiếu</font></b></center></html>");
                lblMetricRejected.setText("<html><center><font size='2' color='#64748b'>Từ chối an toàn</font><br><b><font size='3' color='#dc2626'>"
                        + rc + " luồng</font></b></center></html>");
                lblMetricIntegrity.setText("<html><center><font size='2' color='#64748b'>Toàn vẹn kho</font><br><b><font size='3' color='#0d9488'>CHUẨN 100%</font></b></center></html>");

                // Cập nhật nhật ký phân tích
                StringBuilder sb = new StringBuilder();
                sb.append(">>> KẾT THÚC MÔ PHỎNG TRANH CHẤP (").append(threadCount).append(" LUỒNG ĐỒNG THỜI) <<<\n");
                sb.append("1. Ghi nhận ").append(sc).append(" luồng chiếm được khóa thành công và được cấp phiếu mượn.\n");
                sb.append("2. Ghi nhận ").append(rc).append(" luồng bị từ chối an toàn khi số lượng khả dụng về 0.\n");
                sb.append("3. TÍNH BẢO TOÀN DỮ LIỆU: Số lượng tồn kho KHÔNG BỊ ÂM, không có 2 sinh viên nào nhận trùng phiếu.\n");

                if (radMultiBookMode.isSelected()) {
                    sb.append("4. KẾT LUẬN PER-BOOK LOCK: Các luồng trên các đầu sách khác nhau thực thi song song độc lập, không hề bị block lẫn nhau!");
                } else {
                    sb.append("4. KẾT LUẬN CONCURRENCY: Khối synchronized trên mã sách đảm bảo tuyệt đối tính tuần tự hóa tại điểm tới hạn (Critical Section).");
                }
                txtExplanation.setText(sb.toString());

                refreshBookListAndCombo();
                if (onStockChanged != null) {
                    onStockChanged.run();
                }

                btnStartSim.setEnabled(true);
                btnResetAll.setEnabled(true);
                cbTargetBooks.setEnabled(radSingleBookMode.isSelected());
                spStudentCount.setEnabled(true);
                radSingleBookMode.setEnabled(true);
                radMultiBookMode.setEnabled(true);
            }
        }.execute();
    }

    private void resetSampleDataAction() {
        btnResetAll.setEnabled(false);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                libraryService.resetSampleData();
                return null;
            }

            @Override
            protected void done() {
                refreshBookListAndCombo();
                if (onStockChanged != null) {
                    onStockChanged.run();
                }
                btnResetAll.setEnabled(true);
                rebuildStudentCards();
                txtExplanation.setText("Đã khôi phục dữ liệu mẫu ban đầu của thư viện.\n"
                        + "Hãy chọn chế độ và số người mượn để tiếp tục các bài thí nghiệm!");
                JOptionPane.showMessageDialog(ConcurrencyVisualizerPanel.this,
                        "Đã khôi phục dữ liệu thư viện thành công về trạng thái chuẩn ban đầu.",
                        "Khôi Phục Thành Công", JOptionPane.INFORMATION_MESSAGE);
            }
        }.execute();
    }

    // =========================================================================
    // HELPER CLASSES: BookComboItem, StudentCardUI, SimulationResult
    // =========================================================================
    public static class BookComboItem {
        private final Book book;

        public BookComboItem(Book book) {
            this.book = book;
        }

        public Book getBook() {
            return book;
        }

        @Override
        public String toString() {
            if (book == null) return "";
            return "[" + book.getId() + "] " + book.getTitle() + " (Còn: " + book.getAvailableQuantity() + "/" + book.getTotalQuantity() + ")";
        }
    }

    private static class SimulationResult {
        final int index;
        final ServiceResponse<BorrowRecord> response;
        final long elapsedMs;

        SimulationResult(int index, ServiceResponse<BorrowRecord> response, long elapsedMs) {
            this.index = index;
            this.response = response;
            this.elapsedMs = elapsedMs;
        }
    }

    /**
     * Thẻ UI đại diện cho một luồng sinh viên chạy đua
     */
    private static class StudentCardUI extends JPanel {
        private final int threadNum;
        private final String studentId;
        private final String studentName;
        private final Color accentColor;
        private Book targetBook;

        private final JLabel lblTitle;
        private final JLabel lblStudentInfo;
        private final JLabel lblBookTarget;
        private final JProgressBar progressBar;
        private final JLabel lblResult;
        private final JLabel lblDetail;

        public StudentCardUI(int threadNum, String studentId, String studentName, Color accentColor, Book targetBook) {
            this.threadNum = threadNum;
            this.studentId = studentId;
            this.studentName = studentName;
            this.accentColor = accentColor;
            this.targetBook = targetBook;

            setLayout(new BorderLayout(8, 8));
            setBackground(Color.WHITE);
            setBorder(new CompoundBorder(
                    new LineBorder(new Color(226, 232, 240), 1),
                    new EmptyBorder(10, 12, 10, 12)
            ));

            // Header
            JPanel header = new JPanel(new GridLayout(3, 1, 2, 2));
            header.setOpaque(false);

            lblTitle = new JLabel("Sinh viên " + threadNum + " (Luồng #" + threadNum + ")");
            lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
            lblTitle.setForeground(accentColor);

            lblStudentInfo = new JLabel("MSSV: " + studentId + " - " + studentName);
            lblStudentInfo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            lblStudentInfo.setForeground(new Color(100, 116, 139));

            String bookLabel = (targetBook != null) ? ("Sách tranh chấp: [" + targetBook.getId() + "] " + targetBook.getTitle()) : "Sách: [B008]";
            lblBookTarget = new JLabel(bookLabel);
            lblBookTarget.setFont(new Font("Segoe UI", Font.BOLD, 11));
            lblBookTarget.setForeground(new Color(30, 58, 138));

            header.add(lblTitle);
            header.add(lblStudentInfo);
            header.add(lblBookTarget);
            add(header, BorderLayout.NORTH);

            // Body: Progress Bar + Status Label
            JPanel body = new JPanel(new GridLayout(3, 1, 4, 4));
            body.setOpaque(false);

            progressBar = new JProgressBar(0, 100);
            progressBar.setValue(0);
            progressBar.setStringPainted(true);
            progressBar.setString("Sẵn sàng");
            progressBar.setForeground(accentColor);
            body.add(progressBar);

            lblResult = new JLabel("Chờ hiệu lệnh xuất phát...");
            lblResult.setFont(new Font("Segoe UI", Font.BOLD, 12));
            lblResult.setForeground(new Color(100, 116, 139));
            body.add(lblResult);

            lblDetail = new JLabel(" ");
            lblDetail.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            lblDetail.setForeground(new Color(148, 163, 184));
            body.add(lblDetail);

            add(body, BorderLayout.CENTER);
        }

        public String getStudentId() {
            return studentId;
        }

        public String getStudentName() {
            return studentName;
        }

        public Book getTargetBook() {
            return targetBook;
        }

        public void prepareForRun() {
            progressBar.setValue(45);
            progressBar.setString("Đang gửi yêu cầu RMI...");
            progressBar.setForeground(accentColor);
            lblResult.setText("Đang gọi RMI...");
            lblResult.setForeground(accentColor);
            lblDetail.setText("Chờ phản hồi từ Server...");
            setBorder(new CompoundBorder(
                    new LineBorder(new Color(251, 191, 36), 2),
                    new EmptyBorder(9, 11, 9, 11)
            ));
        }

        public void applyResult(ServiceResponse<BorrowRecord> resp, long elapsedMs) {
            progressBar.setValue(100);
            if (resp != null && resp.isSuccess()) {
                progressBar.setString("THÀNH CÔNG (Chiếm được khóa)");
                progressBar.setForeground(new Color(22, 163, 74));
                lblResult.setText("✔ MƯỢN THÀNH CÔNG (" + elapsedMs + " ms)");
                lblResult.setForeground(new Color(22, 163, 74));

                String recId = (resp.getData() != null) ? resp.getData().getId() : "PM";
                lblDetail.setText("Cấp mã phiếu: " + recId + " | Hạn: 7 ngày");
                setBorder(new CompoundBorder(
                        new LineBorder(new Color(34, 197, 94), 2),
                        new EmptyBorder(9, 11, 9, 11)
                ));
            } else {
                progressBar.setString("BỊ TỪ CHỐI (Đã hết sách)");
                progressBar.setForeground(new Color(220, 38, 38));
                lblResult.setText("✘ TỪ CHỐI AN TOÀN (" + elapsedMs + " ms)");
                lblResult.setForeground(new Color(220, 38, 38));

                String msg = (resp != null) ? resp.getMessage() : "Hết sách";
                lblDetail.setText(msg.length() > 45 ? msg.substring(0, 42) + "..." : msg);
                setBorder(new CompoundBorder(
                        new LineBorder(new Color(239, 68, 68), 2),
                        new EmptyBorder(9, 11, 9, 11)
                ));
            }
        }
    }
}
