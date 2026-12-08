package com.campus.lowcarbon.gui.ui;

import com.campus.lowcarbon.gui.theme.DesignFonts;
import com.campus.lowcarbon.gui.theme.DesignMetrics;
import com.campus.lowcarbon.gui.theme.DesignTokens;
import com.campus.lowcarbon.gui.theme.ThemeAware;

import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.table.TableCellRenderer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * 状态 Chip 表格渲染器：状态文本经 {@link UiFormat#tone(String)} 映射为语义色调，
 * 背景/前景取 {@link DesignTokens#statusBg} 与 {@link DesignTokens#statusFg}（绘制时求值）。
 *
 * <p>选中行先铺 selection 底色，再绘制胶囊，保证胶囊与行选中态可区分；
 * 文本用 CAPTION 角色经 {@link DesignFonts#drawString} 绘制以正确回退中文。
 */
public class StatusChipRenderer extends JLabel implements TableCellRenderer, ThemeAware {

    private String status = "";
    private boolean rowSelected;

    public StatusChipRenderer() {
        setOpaque(false);
        setHorizontalAlignment(CENTER);
    }

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
        status = value == null ? "" : value.toString();
        rowSelected = isSelected;
        setText(status);
        return this;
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
        // 完全自绘：不调用 super，避免 LabelUI 重复绘制文字
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) {
                return;
            }
            if (rowSelected) {
                g2.setColor(DesignTokens.selection());
                g2.fillRect(0, 0, w, h);
            }
            DesignTokens.StatusTone tone = UiFormat.tone(status);
            Color bg = DesignTokens.statusBg(tone);
            Color fg = DesignTokens.statusFg(tone);
            FontMetrics fm = getFontMetrics(DesignFonts.of(DesignFonts.TextRole.CAPTION));
            float textWidth = DesignFonts.stringWidth(g2, status, DesignFonts.TextRole.CAPTION);
            int chipH = Math.max(DesignMetrics.S8,
                    Math.min(fm.getHeight() + DesignMetrics.S8, h - DesignMetrics.S4));
            int chipW = Math.min(Math.round(textWidth) + DesignMetrics.S16 * 2,
                    w - DesignMetrics.R_SMALL * 2);
            if (chipW <= 0) {
                return;
            }
            int x = (w - chipW) / 2;
            int y = (h - chipH) / 2;
            int arc = Math.min(chipH, DesignMetrics.R_FULL);
            g2.setColor(bg);
            g2.fillRoundRect(x, y, chipW, chipH, arc, arc);
            if (rowSelected) {
                g2.setColor(DesignTokens.withAlpha(fg, 0.6f));
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(x, y, chipW - 1, chipH - 1, arc, arc);
            }
            g2.setColor(fg);
            float textX = x + (chipW - textWidth) / 2f;
            float textY = y + (chipH - fm.getHeight()) / 2f + fm.getAscent();
            DesignFonts.drawString(g2, status, textX, textY, DesignFonts.TextRole.CAPTION);
        } finally {
            g2.dispose();
        }
    }
}
