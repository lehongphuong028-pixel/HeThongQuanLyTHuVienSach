package com.library.client.gui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Nút bấm hiện đại (Modern Button) với Animation chuyển màu và Vector Icons tích hợp.
 * Vẽ trực tiếp bằng Graphics2D Vector, KHÔNG DÙNG EMOJI để tránh hoàn toàn lỗi ô vuông [] trên Windows.
 */
public class ModernButton extends JButton {
    public enum IconType {
        NONE, SEARCH, CHECK, ARROW_RIGHT, ARROW_LEFT, REFRESH, PLUS, TRASH, LIST, CLOCK
    }

    private Color normalColor;
    private Color hoverColor;
    private Color pressedColor;
    private Color currentColor;
    private int borderRadius = 8;
    private float animationProgress = 0f;
    private Timer hoverTimer;
    private boolean isHovered = false;
    private IconType iconType = IconType.NONE;

    public ModernButton(String text, Color baseColor, IconType iconType) {
        super(text);
        this.normalColor = baseColor;
        this.hoverColor = brighten(baseColor, 0.18f);
        this.pressedColor = darken(baseColor, 0.22f);
        this.currentColor = normalColor;
        this.iconType = iconType;

        initButton();
    }

    public ModernButton(String text, Color baseColor, Color hoverColor, IconType iconType) {
        super(text);
        this.normalColor = baseColor;
        this.hoverColor = hoverColor;
        this.pressedColor = darken(baseColor, 0.22f);
        this.currentColor = normalColor;
        this.iconType = iconType;

        initButton();
    }

    public ModernButton(String text, Color baseColor) {
        this(text, baseColor, IconType.NONE);
    }

    private void initButton() {
        setFont(new Font("Segoe UI", Font.BOLD, 13));
        setForeground(Color.WHITE);
        setFocusPainted(false);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setOpaque(false);
        setCursor(new Cursor(Cursor.HAND_CURSOR));
        setMargin(new Insets(8, 16, 8, 16));

        // Animation Timer cho hiệu ứng hover chuyển màu mượt mà
        hoverTimer = new Timer(15, e -> {
            if (isHovered) {
                animationProgress += 0.15f;
                if (animationProgress >= 1f) {
                    animationProgress = 1f;
                    hoverTimer.stop();
                }
            } else {
                animationProgress -= 0.15f;
                if (animationProgress <= 0f) {
                    animationProgress = 0f;
                    hoverTimer.stop();
                }
            }
            currentColor = interpolateColor(normalColor, hoverColor, animationProgress);
            repaint();
        });

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (isEnabled()) {
                    isHovered = true;
                    hoverTimer.start();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (isEnabled()) {
                    isHovered = false;
                    hoverTimer.start();
                }
            }

            @Override
            public void mousePressed(MouseEvent e) {
                if (isEnabled()) {
                    currentColor = pressedColor;
                    repaint();
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (isEnabled()) {
                    currentColor = isHovered ? hoverColor : normalColor;
                    repaint();
                }
            }
        });
    }

    public void setBorderRadius(int radius) {
        this.borderRadius = radius;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int width = getWidth();
        int height = getHeight();

        // Đổ bóng nhẹ phía dưới (Drop shadow effect)
        if (isEnabled()) {
            g2.setColor(new Color(0, 0, 0, 20));
            g2.fillRoundRect(0, 2, width, height - 2, borderRadius, borderRadius);
        }

        // Nền nút
        if (!isEnabled()) {
            g2.setColor(new Color(203, 213, 225));
        } else {
            g2.setColor(currentColor);
        }
        g2.fillRoundRect(0, 0, width, height - (isEnabled() ? 2 : 0), borderRadius, borderRadius);

        // Viền sáng trên đỉnh
        if (isEnabled()) {
            g2.setColor(new Color(255, 255, 255, 45));
            g2.drawRoundRect(0, 0, width - 1, height - 3, borderRadius, borderRadius);
        }

        // Tính toán vị trí chữ và icon vector
        FontMetrics fm = g2.getFontMetrics(getFont());
        String text = getText();
        int textWidth = fm.stringWidth(text);
        int iconWidth = (iconType != IconType.NONE) ? 18 : 0;
        int spacing = (iconType != IconType.NONE && !text.isEmpty()) ? 8 : 0;
        int totalContentWidth = iconWidth + spacing + textWidth;

        int startX = (width - totalContentWidth) / 2;
        int centerY = (height - (isEnabled() ? 2 : 0)) / 2;

        // Vẽ Vector Icon
        if (iconType != IconType.NONE) {
            g2.setColor(Color.WHITE);
            drawVectorIcon(g2, iconType, startX, centerY);
        }

        // Vẽ chữ sắc nét
        g2.setColor(isEnabled() ? getForeground() : new Color(148, 163, 184));
        g2.setFont(getFont());
        int textX = startX + iconWidth + spacing;
        int textY = centerY + (fm.getAscent() - fm.getDescent()) / 2;
        g2.drawString(text, textX, textY);

        g2.dispose();
    }

    private void drawVectorIcon(Graphics2D g2, IconType type, int x, int centerY) {
        g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (type) {
            case SEARCH:
                // Vẽ kính lúp
                g2.drawOval(x, centerY - 6, 9, 9);
                g2.drawLine(x + 7, centerY + 1, x + 13, centerY + 7);
                break;
            case CHECK:
                // Vẽ dấu tích v
                g2.drawLine(x + 1, centerY, x + 5, centerY + 4);
                g2.drawLine(x + 5, centerY + 4, x + 13, centerY - 4);
                break;
            case ARROW_RIGHT:
                // Mũi tên chỉ phải ->
                g2.drawLine(x + 1, centerY, x + 11, centerY);
                g2.drawLine(x + 7, centerY - 4, x + 12, centerY);
                g2.drawLine(x + 7, centerY + 4, x + 12, centerY);
                break;
            case ARROW_LEFT:
                // Mũi tên chỉ trái <-
                g2.drawLine(x + 3, centerY, x + 13, centerY);
                g2.drawLine(x + 7, centerY - 4, x + 2, centerY);
                g2.drawLine(x + 7, centerY + 4, x + 2, centerY);
                break;
            case CLOCK:
                // Đồng hồ hẹn giờ
                g2.drawOval(x, centerY - 6, 12, 12);
                g2.drawLine(x + 6, centerY - 3, x + 6, centerY);
                g2.drawLine(x + 6, centerY, x + 9, centerY);
                break;
            case LIST:
                // Danh sách 3 gạch
                g2.drawLine(x + 1, centerY - 4, x + 13, centerY - 4);
                g2.drawLine(x + 1, centerY, x + 13, centerY);
                g2.drawLine(x + 1, centerY + 4, x + 13, centerY + 4);
                break;
            case PLUS:
                // Dấu cộng +
                g2.drawLine(x + 1, centerY, x + 13, centerY);
                g2.drawLine(x + 7, centerY - 6, x + 7, centerY + 6);
                break;
            case TRASH:
                // Thùng rác
                g2.drawRect(x + 2, centerY - 3, 10, 9);
                g2.drawLine(x, centerY - 4, x + 14, centerY - 4);
                g2.drawLine(x + 5, centerY - 6, x + 9, centerY - 6);
                break;
            case REFRESH:
                // Vòng quay tải lại
                g2.drawArc(x + 1, centerY - 6, 11, 11, 45, 270);
                g2.drawLine(x + 9, centerY - 6, x + 12, centerY - 3);
                g2.drawLine(x + 6, centerY - 6, x + 12, centerY - 3);
                break;
            default:
                break;
        }
    }

    private static Color interpolateColor(Color c1, Color c2, float ratio) {
        ratio = Math.max(0f, Math.min(1f, ratio));
        int r = (int) (c1.getRed() + (c2.getRed() - c1.getRed()) * ratio);
        int g = (int) (c1.getGreen() + (c2.getGreen() - c1.getGreen()) * ratio);
        int b = (int) (c1.getBlue() + (c2.getBlue() - c1.getBlue()) * ratio);
        return new Color(r, g, b);
    }

    private static Color brighten(Color c, float factor) {
        int r = Math.min(255, (int) (c.getRed() + (255 - c.getRed()) * factor));
        int g = Math.min(255, (int) (c.getGreen() + (255 - c.getGreen()) * factor));
        int b = Math.min(255, (int) (c.getBlue() + (255 - c.getBlue()) * factor));
        return new Color(r, g, b);
    }

    private static Color darken(Color c, float factor) {
        int r = Math.max(0, (int) (c.getRed() * (1f - factor)));
        int g = Math.max(0, (int) (c.getGreen() * (1f - factor)));
        int b = Math.max(0, (int) (c.getBlue() * (1f - factor)));
        return new Color(r, g, b);
    }
}
