package com.campus.lowcarbon.gui.ui;

import com.campus.lowcarbon.gui.theme.DesignFonts;
import com.campus.lowcarbon.gui.theme.DesignMetrics;
import com.campus.lowcarbon.gui.theme.DesignTokens;
import com.campus.lowcarbon.gui.theme.ThemeAware;

import javax.swing.BorderFactory;
import javax.swing.JToggleButton;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * DESIGN.md 筛选 Chip：34px 高、胶囊圆角、1.5px 描边，选中态用主色填充。
 * 颜色在绘制时从 {@link DesignTokens} 读取，字体使用 CAPTION 角色（12px/500）。
 */
public class Chip extends JToggleButton implements ThemeAware {

    private static final int HORIZONTAL_PADDING = 14;

    private boolean hovered;

    public Chip(String text) {
        super(text);
        setFont(DesignFonts.of(DesignFonts.TextRole.CAPTION));
        setOpaque(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setRolloverEnabled(true);
        setBorder(BorderFactory.createEmptyBorder(0, HORIZONTAL_PADDING, 0, HORIZONTAL_PADDING));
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
        });
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension size = super.getPreferredSize();
        return new Dimension(Math.max(size.width, DesignMetrics.CHIP_H), DesignMetrics.CHIP_H);
    }

    @Override
    public Dimension getMinimumSize() {
        return getPreferredSize();
    }

    @Override
    public Dimension getMaximumSize() {
        return getPreferredSize();
    }

    @Override
    public void onThemeChanged(DesignTokens tokens) {
        repaint();
    }

    @Override
    public void updateUI() {
        super.updateUI();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        // 完全自绘：不调用 super，避免 ButtonUI 重复绘制文字
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            if (w <= 1 || h <= 1) {
                return;
            }
            boolean selected = isSelected();
            boolean enabled = isEnabled();
            Color fill = selected ? DesignTokens.primary()
                    : hovered && enabled ? DesignTokens.surfaceHover() : DesignTokens.surface();
            Color edge = selected ? DesignTokens.primary() : DesignTokens.border();
            Color ink = selected ? DesignTokens.onPrimary()
                    : enabled ? DesignTokens.textSecondary() : DesignTokens.disabled();
            if (!enabled) {
                fill = DesignTokens.disabledBg();
            }
            int arc = Math.min(h, DesignMetrics.R_FULL);
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, w - 1, h - 1, arc, arc);
            g2.setColor(edge);
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawRoundRect(0, 0, w - 1, h - 1, arc, arc);
            if (hasFocus() && enabled) {
                g2.setColor(DesignTokens.focusRing());
                g2.setStroke(new BasicStroke(3f));
                g2.drawRoundRect(1, 1, w - 3, h - 3, arc, arc);
            }

            String text = getText() == null ? "" : getText();
            FontMetrics fm = getFontMetrics(DesignFonts.of(DesignFonts.TextRole.CAPTION));
            float textWidth = DesignFonts.stringWidth(g2, text, DesignFonts.TextRole.CAPTION);
            float x = Math.max(HORIZONTAL_PADDING, (w - textWidth) / 2f);
            float y = (h - fm.getHeight()) / 2f + fm.getAscent();
            g2.setColor(ink);
            DesignFonts.drawString(g2, text, x, y, DesignFonts.TextRole.CAPTION);
        } finally {
            g2.dispose();
        }
    }
}
