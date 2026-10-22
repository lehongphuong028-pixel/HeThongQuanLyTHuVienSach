package com.library.client.gui;

import javax.swing.*;
import java.awt.*;

/**
 * Banner thông báo động (Animated Toast Banner) có hiệu ứng trượt mượt mà (Slide Animation).
 * Tự động xuất hiện và biến mất sau 3.5 giây để người dùng dễ dàng theo dõi kết quả thao tác.
 * Sử dụng icon vector tự vẽ để loại bỏ hoàn toàn lỗi hiển thị ô vuông [].
 */
public class AnimatedToastBanner extends JPanel {
    private final JLabel lblMessage;
    private Timer animTimer;
    private Timer hideTimer;
    private float currentHeight = 0f;
    private final float targetHeight = 42f;
    private boolean isShowingBanner = false;
    private boolean isSuccess = true;

    public AnimatedToastBanner() {
        setLayout(new BorderLayout(12, 0));
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(4, 20, 4, 20));
        setPreferredSize(new Dimension(0, 0));

        JPanel iconPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int size = 20;
                int x = 2;
                int y = (getHeight() - size) / 2;

                if (isSuccess) {
                    // Vòng tròn xanh lá với dấu tích v
                    g2.setColor(new Color(22, 163, 74));
                    g2.fillOval(x, y, size, size);
                    g2.setColor(Color.WHITE);
                    g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.drawLine(x + 5, y + 10, x + 9, y + 14);
                    g2.drawLine(x + 9, y + 14, x + 15, y + 6);
                } else {
                    // Vòng tròn đỏ với dấu !
                    g2.setColor(new Color(220, 38, 38));
                    g2.fillOval(x, y, size, size);
                    g2.setColor(Color.WHITE);
                    g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.drawLine(x + 10, y + 5, x + 10, y + 11);
                    g2.fillOval(x + 9, y + 14, 2, 2);
                }
                g2.dispose();
            }
        };
        iconPanel.setOpaque(false);
        iconPanel.setPreferredSize(new Dimension(26, 26));

        lblMessage = new JLabel("");
        lblMessage.setFont(new Font("Segoe UI", Font.BOLD, 13));

        add(iconPanel, BorderLayout.WEST);
        add(lblMessage, BorderLayout.CENTER);

        initTimers();
    }

    private void initTimers() {
        animTimer = new Timer(15, null);
        hideTimer = new Timer(3500, null);

        animTimer.addActionListener(e -> {
            if (isShowingBanner) {
                currentHeight += 4f;
                if (currentHeight >= targetHeight) {
                    currentHeight = targetHeight;
                    animTimer.stop();
                    hideTimer.restart();
                }
            } else {
                currentHeight -= 4f;
                if (currentHeight <= 0f) {
                    currentHeight = 0f;
                    animTimer.stop();
                    setVisible(false);
                }
            }
            setPreferredSize(new Dimension(getWidth(), (int) currentHeight));
            revalidate();
            repaint();
        });

        hideTimer.addActionListener(e -> {
            hideTimer.stop();
            isShowingBanner = false;
            animTimer.start();
        });
    }

    public void showNotification(String message, boolean isSuccess) {
        this.isSuccess = isSuccess;
        lblMessage.setText(message);
        if (isSuccess) {
            lblMessage.setForeground(new Color(20, 83, 45));
            setBackground(new Color(220, 252, 231));
        } else {
            lblMessage.setForeground(new Color(127, 29, 29));
            setBackground(new Color(254, 226, 226));
        }

        setVisible(true);
        isShowingBanner = true;
        if (hideTimer != null) hideTimer.stop();
        if (animTimer != null) animTimer.start();
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (currentHeight <= 0) return;
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g2.setColor(getBackground());
        g2.fillRect(0, 0, getWidth(), (int) currentHeight);

        // Viền dưới tinh tế
        g2.setColor(new Color(0, 0, 0, 25));
        g2.drawLine(0, (int) currentHeight - 1, getWidth(), (int) currentHeight - 1);

        g2.dispose();
        super.paintComponent(g);
    }
}
