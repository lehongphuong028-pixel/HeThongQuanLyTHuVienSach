package com.library.client.gui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Nút lọc danh mục dạng viên thuốc (Filter Chip) bo tròn mềm mại.
 * Hỗ trợ hiệu ứng chuyển màu khi hover và trạng thái kích hoạt (Active/Inactive).
 * 100% tương thích Java 8 Swing và mọi phiên bản NetBeans.
 */
public class QuickFilterChip extends JPanel {
    private final String label;
    private boolean active = false;
    private boolean hovered = false;
    private Runnable onSelectListener;

    private static final Color BG_INACTIVE = new Color(241, 245, 249);
    private static final Color BG_HOVER = new Color(226, 232, 240);
    private static final Color BG_ACTIVE = new Color(37, 99, 235);

    private static final Color TEXT_INACTIVE = new Color(71, 85, 105);
    private static final Color TEXT_ACTIVE = Color.WHITE;

    private static final Color BORDER_INACTIVE = new Color(203, 213, 225);
    private static final Color BORDER_ACTIVE = new Color(29, 78, 216);

    public QuickFilterChip(String label, boolean initialActive) {
        this.label = label;
        this.active = initialActive;
        setOpaque(false);
        setCursor(new Cursor(Cursor.HAND_CURSOR));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hovered = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovered = false;
                repaint();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (onSelectListener != null) {
                    onSelectListener.run();
                }
            }
        });
    }

    public void setActive(boolean active) {
        this.active = active;
        repaint();
    }

    public boolean isActive() {
        return active;
    }

    public String getLabel() {
        return label;
    }

    public void setOnSelectListener(Runnable listener) {
        this.onSelectListener = listener;
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(getFont());
        int w = fm.stringWidth(label) + 24;
        int h = 30;
        return new Dimension(w, h);
    }

    @Override
    public Font getFont() {
        return new Font("Segoe UI", active ? Font.BOLD : Font.PLAIN, 12);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth() - 1;
        int h = getHeight() - 1;
        int arc = h;

        Color bg = active ? BG_ACTIVE : (hovered ? BG_HOVER : BG_INACTIVE);
        Color border = active ? BORDER_ACTIVE : BORDER_INACTIVE;
        Color fg = active ? TEXT_ACTIVE : TEXT_INACTIVE;

        g2.setColor(bg);
        g2.fillRoundRect(0, 0, w, h, arc, arc);

        g2.setColor(border);
        g2.setStroke(new BasicStroke(active ? 1.5f : 1.0f));
        g2.drawRoundRect(0, 0, w, h, arc, arc);

        g2.setFont(getFont());
        g2.setColor(fg);
        FontMetrics fm = g2.getFontMetrics();
        int tx = (w - fm.stringWidth(label)) / 2;
        int ty = (h - fm.getHeight()) / 2 + fm.getAscent();
        g2.drawString(label, tx, ty);

        g2.dispose();
    }
}
