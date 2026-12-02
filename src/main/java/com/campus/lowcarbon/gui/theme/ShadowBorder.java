package com.campus.lowcarbon.gui.theme;

import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;

/** 按 DESIGN.md 双层规格绘制的分层阴影边框；绘制时读取当前主题色。 */
public class ShadowBorder implements javax.swing.border.Border {

    private static final int PASSES = 7;

    private DesignMetrics.Elevation elevation;
    private final int radius;

    public ShadowBorder(DesignMetrics.Elevation elevation, int radius) {
        this.elevation = elevation == null ? DesignMetrics.Elevation.NONE : elevation;
        this.radius = radius;
    }

    public void setElevation(DesignMetrics.Elevation elevation) {
        this.elevation = elevation == null ? DesignMetrics.Elevation.NONE : elevation;
    }

    public DesignMetrics.Elevation getElevation() {
        return elevation;
    }

    @Override
    public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
        if (elevation == DesignMetrics.Elevation.NONE) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        // 阴影只应出现在边框区域；若不裁剪内容区，半透明的圆角层会盖在卡片表面上形成灰蒙。
        Insets insets = getBorderInsets(c);
        java.awt.Shape oldClip = g2.getClip();
        java.awt.geom.Area clip = new java.awt.geom.Area(oldClip == null
                ? new java.awt.Rectangle(x, y, width, height) : oldClip);
        clip.subtract(new java.awt.geom.Area(new java.awt.Rectangle(
                x + insets.left, y + insets.top,
                Math.max(0, width - insets.left - insets.right),
                Math.max(0, height - insets.top - insets.bottom))));
        g2.setClip(clip);
        int arc = Math.min(radius, Math.min(width, height));
        for (DesignMetrics.ShadowLayer layer : DesignMetrics.layers(elevation)) {
            Color base = layer.primaryTint() ? DesignTokens.primary() : DesignTokens.shadowColor();
            int grow = Math.max(1, layer.blur());
            for (int pass = PASSES; pass >= 1; pass--) {
                float t = pass / (float) PASSES;
                int expand = Math.round(grow * t);
                float alpha = layer.alpha() * (1 - t) * 0.25f;
                g2.setColor(DesignTokens.withAlpha(base, alpha));
                g2.fillRoundRect(x + expand, y + expand + Math.min(layer.dy(), DesignMetrics.S8),
                        Math.max(0, width - 2 * expand), Math.max(0, height - 2 * expand),
                        arc + expand, arc + expand);
            }
        }
        g2.dispose();
    }

    @Override
    public Insets getBorderInsets(Component c) {
        return DesignMetrics.shadowInsets(elevation);
    }

    @Override
    public boolean isBorderOpaque() {
        return false;
    }
}
