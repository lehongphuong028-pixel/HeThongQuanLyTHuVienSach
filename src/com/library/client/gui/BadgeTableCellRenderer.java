package com.library.client.gui;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;

/**
 * Renderer tùy biến hiển thị trạng thái dạng Huy hiệu Bo tròn (Pill Badge).
 * Khi dòng được chọn (Selected), nền hòa cùng màu xanh sáng rực rỡ của dòng
 * và huy hiệu chuyển sang nền trắng sắc nét, giúp toàn bộ chữ cực kỳ dễ đọc.
 */
public class BadgeTableCellRenderer extends DefaultTableCellRenderer {

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
        String text = (value != null) ? value.toString() : "";

        JPanel panel = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();

                Color bg;
                Color border;

                if (isSelected) {
                    // Khi được click chọn: Huy hiệu nền trắng nổi bật trên nền xanh
                    bg = Color.WHITE;
                    border = new Color(255, 255, 255, 220);
                } else {
                    if (text.contains("Còn sách")) {
                        bg = new Color(220, 252, 231);      // Xanh lá dịu
                        border = new Color(134, 239, 172);
                    } else if (text.contains("HẾT SÁCH") || text.contains("Hết sách")) {
                        bg = new Color(254, 226, 226);      // Đỏ hồng dịu
                        border = new Color(252, 165, 165);
                    } else if (text.contains("Đang mượn")) {
                        bg = new Color(254, 243, 199);      // Cam vàng dịu
                        border = new Color(252, 211, 77);
                    } else if (text.contains("Đã trả")) {
                        bg = new Color(224, 242, 254);      // Xanh dương nhạt
                        border = new Color(186, 230, 253);
                    } else if (text.contains("Quá hạn")) {
                        bg = new Color(255, 228, 230);
                        border = new Color(253, 164, 175);
                    } else {
                        bg = new Color(241, 245, 249);
                        border = new Color(203, 213, 225);
                    }
                }

                int badgeWidth = Math.min(w - 12, 130);
                int badgeHeight = Math.min(h - 6, 24);
                int x = (w - badgeWidth) / 2;
                int y = (h - badgeHeight) / 2;

                g2.setColor(bg);
                g2.fillRoundRect(x, y, badgeWidth, badgeHeight, 12, 12);

                g2.setColor(border);
                g2.setStroke(new BasicStroke(1.2f));
                g2.drawRoundRect(x, y, badgeWidth, badgeHeight, 12, 12);

                g2.dispose();
            }
        };

        panel.setOpaque(true);
        if (isSelected) {
            // Nền dòng khi được chọn: Xanh Royal Blue sáng đồng bộ với các cột khác
            panel.setBackground(new Color(37, 99, 235));
        } else {
            panel.setBackground(row % 2 == 0 ? Color.WHITE : new Color(248, 250, 252));
        }

        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));

        if (text.contains("Còn sách")) {
            lbl.setForeground(new Color(22, 101, 52));
        } else if (text.contains("HẾT SÁCH") || text.contains("Hết sách")) {
            lbl.setForeground(new Color(185, 28, 28));
        } else if (text.contains("Đang mượn")) {
            lbl.setForeground(new Color(180, 83, 9));
        } else if (text.contains("Đã trả")) {
            lbl.setForeground(new Color(3, 105, 161));
        } else if (text.contains("Quá hạn")) {
            lbl.setForeground(new Color(190, 18, 60));
        } else {
            lbl.setForeground(new Color(71, 85, 105));
        }

        panel.add(lbl);
        return panel;
    }
}
