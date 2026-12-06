package com.campus.lowcarbon.gui.ui;

import com.campus.lowcarbon.gui.theme.DesignMetrics;
import com.campus.lowcarbon.gui.theme.DesignTokens;
import com.formdev.flatlaf.FlatClientProperties;

import javax.swing.AbstractButton;
import javax.swing.Icon;
import javax.swing.JComponent;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** 复选框图标：20px、2px 边框、圆角半径 6，绘制时读取当前主题色。 */
public final class VCheckboxIcon implements Icon {

    private static final int ARC = 12; // 圆角半径 6
    private static final float STROKE = 2f;

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            float alpha = ViIconState.opacity(c);
            boolean indeterminate = ViIconState.indeterminate(c);
            boolean checked = ViIconState.selected(c) || indeterminate;
            Color fill = checked ? DesignTokens.primary() : DesignTokens.surface();
            Color line = checked ? DesignTokens.primary() : DesignTokens.border();
            int size = DesignMetrics.ICON;
            g2.setColor(DesignTokens.withAlpha(fill, alpha));
            g2.fillRoundRect(x, y, size, size, ARC, ARC);
            g2.setColor(DesignTokens.withAlpha(line, alpha));
            g2.setStroke(new BasicStroke(STROKE));
            g2.drawRoundRect(x + 1, y + 1, size - 3, size - 3, ARC, ARC);
            if (checked) {
                g2.setColor(DesignTokens.withAlpha(DesignTokens.onPrimary(), alpha));
                g2.setStroke(new BasicStroke(STROKE, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                if (indeterminate) {
                    g2.drawLine(x + 5, y + size / 2, x + size - 5, y + size / 2);
                } else {
                    g2.drawPolyline(new int[]{x + 4, x + 8, x + 16},
                            new int[]{y + 10, y + 14, y + 6}, 3);
                }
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

/** 图标共用的组件状态读取，避免缓存选中态或主题色。 */
final class ViIconState {

    private ViIconState() {
    }

    static float opacity(Component c) {
        return c == null || c.isEnabled() ? 1f : 0.4f;
    }

    static boolean selected(Component c) {
        return c instanceof AbstractButton button && button.getModel().isSelected();
    }

    static boolean indeterminate(Component c) {
        return c instanceof JComponent component
                && FlatClientProperties.SELECTED_STATE_INDETERMINATE.equals(
                component.getClientProperty(FlatClientProperties.SELECTED_STATE));
    }
}
