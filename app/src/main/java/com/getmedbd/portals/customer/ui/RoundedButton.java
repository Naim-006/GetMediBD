package com.getmedbd.portals.customer.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JButton;

/**
 * Pill-shaped button with optional outline for primary and secondary CTAs.
 */
public class RoundedButton extends JButton {
    private final int cornerRadius;
    private final Color fillColor;
    private final Color borderColor;

    public RoundedButton(String text, int cornerRadius, Color fillColor, Color textColor, Color borderColor) {
        super(text);
        this.cornerRadius = cornerRadius;
        this.fillColor = fillColor;
        this.borderColor = borderColor;

        setForeground(textColor);
        setFont(ThemeColors.FONT_BOLD_SMALL);
        setFocusPainted(false);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setOpaque(false);
        setCursor(new Cursor(Cursor.HAND_CURSOR));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        Color bg = fillColor;
        if (getModel().isRollover() && fillColor.equals(ThemeColors.PRIMARY_GREEN)) {
            bg = ThemeColors.PRIMARY_GREEN_HOVER;
        }

        g2.setColor(bg);
        g2.fillRoundRect(0, 0, w - 1, h - 1, cornerRadius, cornerRadius);

        if (borderColor != null) {
            g2.setColor(borderColor);
            g2.setStroke(new BasicStroke(1f));
            g2.drawRoundRect(0, 0, w - 1, h - 1, cornerRadius, cornerRadius);
        }

        g2.dispose();
        super.paintComponent(g);
    }
}
