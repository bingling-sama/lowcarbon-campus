package com.campus.lowcarbon.gui.ui;

import com.campus.lowcarbon.gui.theme.DesignFonts;
import com.campus.lowcarbon.gui.theme.DesignMetrics;
import com.campus.lowcarbon.gui.theme.DesignTokens;
import com.campus.lowcarbon.gui.theme.ThemeAware;

import javax.swing.BorderFactory;
import javax.swing.JToolTip;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * 深色圆角提示：radius 8、8x12 内边距、CAPTION 字体、HTML 自动换行至 200px。
 *
 * <p>桌面端偏差：DESIGN.md 的 6px 箭头不做绘制（Swing 由 Popup 决定提示位置与阴影），
 * 保留 200ms 延迟与上方优先的定位策略。颜色在绘制时读取当前主题色。
 */
public class VToolTip extends JToolTip implements ThemeAware {

    private static final int RADIUS = 8;
    private static final int CONTENT_WIDTH = DesignMetrics.TOOLTIP_MAX_W - 2 * DesignMetrics.S12 - 6;

    @Override
    public void updateUI() {
        super.updateUI();
        setFont(DesignFonts.of(DesignFonts.TextRole.CAPTION));
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(DesignMetrics.PAD_SM, DesignMetrics.S12,
                DesignMetrics.PAD_SM, DesignMetrics.S12));
    }

    @Override
    public void setTipText(String text) {
        super.setTipText(wrapHtml(text));
    }

    /** 把纯文本包装成带宽度约束的 HTML，已含 HTML 的内容原样保留。 */
    public static String wrapHtml(String text) {
        return wrapHtml(text, CONTENT_WIDTH);
    }

    /** 把纯文本包装成带宽度约束的 HTML，用于提示与详情面板的换行。 */
    public static String wrapHtml(String text, int width) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        if (text.regionMatches(true, 0, "<html", 0, 5)) {
            return text;
        }
        StringBuilder html = new StringBuilder("<html><body style=\"width:")
                .append(Math.max(40, width)).append("px\">");
        html.append(escape(text));
        return html.append("</body></html>").toString();
    }

    private static String escape(String text) {
        StringBuilder out = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            switch (ch) {
                case '&' -> out.append("&amp;");
                case '<' -> out.append("&lt;");
                case '>' -> out.append("&gt;");
                case '"' -> out.append("&quot;");
                case '\n' -> out.append("<br>");
                default -> out.append(ch);
            }
        }
        return out.toString();
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension size = super.getPreferredSize();
        if (size != null) {
            size.width = Math.min(size.width, DesignMetrics.TOOLTIP_MAX_W);
        }
        return size;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(DesignTokens.tooltipBg());
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), RADIUS * 2, RADIUS * 2);
        } finally {
            g2.dispose();
        }
        if (!DesignTokens.tooltipFg().equals(getForeground())) {
            setForeground(DesignTokens.tooltipFg());
        }
        super.paintComponent(g);
    }

    @Override
    public void onThemeChanged(DesignTokens tokens) {
        setFont(DesignFonts.of(DesignFonts.TextRole.CAPTION));
        repaint();
    }
}
