package com.campus.lowcarbon.gui.ui;

import com.campus.lowcarbon.gui.theme.DesignFonts;
import com.campus.lowcarbon.gui.theme.DesignMetrics;
import com.campus.lowcarbon.gui.theme.DesignTokens;
import com.campus.lowcarbon.gui.theme.ThemeAware;

import javax.swing.JTable;
import javax.swing.table.TableModel;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * 支持空状态提示的表格：无数据时居中显示标题（BODY_LARGE）与提示（CAPTION）。
 * 文案颜色在绘制时从 {@link DesignTokens} 读取。
 */
public class EmptyTable extends JTable implements ThemeAware {

    private String emptyTitle = "暂无数据";
    private String emptyHint = "";

    public EmptyTable() {
        super();
    }

    public EmptyTable(TableModel model) {
        super(model);
    }

    public void setEmptyText(String title, String hint) {
        this.emptyTitle = title == null ? "" : title;
        this.emptyHint = hint == null ? "" : hint;
        repaint();
    }

    public String getEmptyTitle() {
        return emptyTitle;
    }

    public String getEmptyHint() {
        return emptyHint;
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
        super.paintComponent(g);
        if (getRowCount() != 0 || (emptyTitle.isEmpty() && emptyHint.isEmpty())) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            FontMetrics titleFm = getFontMetrics(DesignFonts.of(DesignFonts.TextRole.BODY_LARGE));
            FontMetrics hintFm = getFontMetrics(DesignFonts.of(DesignFonts.TextRole.CAPTION));
            float centerY = getHeight() / 2f;
            float titleY = centerY - (emptyHint.isEmpty()
                    ? titleFm.getAscent() / 2f
                    : (float) (titleFm.getHeight() + DesignMetrics.S8) / 2f);
            if (!emptyTitle.isEmpty()) {
                g2.setColor(DesignTokens.textSecondary());
                float x = (getWidth() - DesignFonts.stringWidth(g2, emptyTitle,
                        DesignFonts.TextRole.BODY_LARGE)) / 2f;
                DesignFonts.drawString(g2, emptyTitle, x, titleY, DesignFonts.TextRole.BODY_LARGE);
            }
            if (!emptyHint.isEmpty()) {
                g2.setColor(DesignTokens.textTertiary());
                float x = (getWidth() - DesignFonts.stringWidth(g2, emptyHint,
                        DesignFonts.TextRole.CAPTION)) / 2f;
                float y = titleY + titleFm.getHeight() + DesignMetrics.S8 - hintFm.getDescent();
                DesignFonts.drawString(g2, emptyHint, x, y, DesignFonts.TextRole.CAPTION);
            }
        } finally {
            g2.dispose();
        }
    }
}
