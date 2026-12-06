package com.campus.lowcarbon.gui.ui;

import com.campus.lowcarbon.gui.theme.DesignMetrics;
import com.campus.lowcarbon.gui.theme.DesignTokens;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** 单选框图标：20px 圆形、2px 边框、选中时带 6px 内点，绘制时读取当前主题色。 */
public final class VRadioIcon implements Icon {

    private static final float STROKE = 2f;
    private static final int DOT = 6;

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            float alpha = ViIconState.opacity(c);
            boolean checked = ViIconState.selected(c);
            int size = DesignMetrics.ICON;
            g2.setColor(DesignTokens.withAlpha(DesignTokens.surface(), alpha));
            g2.fillOval(x, y, size, size);
            g2.setColor(DesignTokens.withAlpha(
                    checked ? DesignTokens.primary() : DesignTokens.border(), alpha));
            g2.setStroke(new BasicStroke(STROKE));
            g2.drawOval(x + 1, y + 1, size - 3, size - 3);
            if (checked) {
                g2.setColor(DesignTokens.withAlpha(DesignTokens.primary(), alpha));
                g2.fillOval(x + (size - DOT) / 2, y + (size - DOT) / 2, DOT, DOT);
            }
        } finally {
            g2.dispose();
        }
    }

    @Override
    public int getIconWidth() {
        return DesignMetrics.ICON;
    }

    @Override
    public int getIconHeight() {
        return DesignMetrics.ICON;
    }
}
