package com.library.client.gui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;

/**
 * Renderer hiển thị các ô trong bảng JTable:
 * - Khi click chọn (Selected): Nền xanh Royal Blue sáng rực rỡ (new Color(37, 99, 235))
 *   với chữ TRẮNG ĐẬM TUYỆT ĐỐI, đồng bộ hoàn hảo giữa Tab 1 và Tab 2.
 * - Khi không chọn: Chữ màu đen xám đậm (#1E293B) cực kỳ sắc nét, rõ ràng, không bị mờ.
 * - Hỗ trợ căn lề linh hoạt (trái/giữa) và padding thông thoáng.
 */
public class ModernTableCellRenderer extends DefaultTableCellRenderer {
    private final int alignment;
    private int hoveredRow = -1;

    public ModernTableCellRenderer(int alignment) {
        this.alignment = alignment;
    }

    public void setHoveredRow(int row) {
        this.hoveredRow = row;
    }

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
        super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, col);

        setHorizontalAlignment(alignment);
        setBorder(new EmptyBorder(0, 10, 0, 10)); // Khoảng cách đệm chữ 10px

        if (isSelected) {
            // Khi click chọn: Nền xanh sáng rực rỡ, chữ trắng đậm siêu dễ nhìn
            setBackground(new Color(37, 99, 235));
            setForeground(Color.WHITE);
            setFont(new Font("Segoe UI", Font.BOLD, 13));
        } else if (row == hoveredRow) {
            // Khi rê chuột qua: Nền xanh nhạt dịu mắt
            setBackground(new Color(239, 246, 255));
            setForeground(new Color(15, 23, 42));
            setFont(new Font("Segoe UI", Font.PLAIN, 13));
        } else {
            // Bình thường: Nền trắng / xám xen kẽ, chữ đen xám đậm sắc nét
            setBackground(row % 2 == 0 ? Color.WHITE : new Color(248, 250, 252));
            setForeground(new Color(30, 41, 59));
            setFont(new Font("Segoe UI", Font.PLAIN, 13));
        }

        return this;
    }
}
