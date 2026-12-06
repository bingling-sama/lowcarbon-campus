package com.campus.lowcarbon.gui.ui;

import com.campus.lowcarbon.gui.theme.DesignMetrics;
import com.campus.lowcarbon.gui.theme.DesignTokens;
import com.campus.lowcarbon.gui.theme.ShadowBorder;
import com.campus.lowcarbon.gui.theme.ThemeAware;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.border.Border;
import java.awt.BasicStroke;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * DESIGN.md 卡片：surface 底色、1px 边框、圆角、16px 内容内边距与分层阴影。
 *
 * <p>使用复合边框（{@link ShadowBorder} + EmptyBorder）：阴影由边框在组件边界内绘制，
 * 内容区由 EmptyBorder 留白。所有颜色都在绘制时从 {@link DesignTokens} 读取，
 * 因此亮/暗主题切换不会留下过期色。
 *
 * <p>DESIGN.md 规定 elevated 卡片 hover 时升到 Large 阴影并 translateY(-3px)；
 * 位移动画此处刻意省略（"每视口最多一个动画元素"，卡片是高频重复元素），
 * 仅保留 hover 边框与阴影层级变化。
 */
public class VCard extends JPanel implements ThemeAware {

    private final int radius;
    private int padding;
    private DesignMetrics.Elevation elevation;
    private Insets reservedInsets;
    private final ShadowBorder shadow;
    private boolean hovered;

    public VCard(int radius, DesignMetrics.Elevation e, int padding) {
        this.radius = Math.max(0, radius);
        this.elevation = e == null ? DesignMetrics.Elevation.NONE : e;
        this.padding = Math.max(0, padding);
        this.reservedInsets = computeReservedInsets();
        // 预留 hover 最大阴影的间距并固定下来，hover 只改变绘制层级，不触发布局跳动
        this.shadow = new ShadowBorder(this.elevation, this.radius) {
            @Override
            public Insets getBorderInsets(Component c) {
                return reservedInsets;
            }
        };
        setOpaque(false);
        setBorder(createBorder());
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hovered = true;
                applyHoverElevation();
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovered = false;
                applyHoverElevation();
                repaint();
            }
        });
    }

    public VCard(int radius, DesignMetrics.Elevation e) {
        this(radius, e, DesignMetrics.PAD_MD);
    }

    public DesignMetrics.Elevation getElevation() {
        return elevation;
    }

    /** 切换阴影层级，并同步阴影边框的预留间距。 */
    public void setElevation(DesignMetrics.Elevation e) {
        this.elevation = e == null ? DesignMetrics.Elevation.NONE : e;
        this.reservedInsets = computeReservedInsets();
        applyHoverElevation();
        setBorder(createBorder());
        revalidate();
        repaint();
    }

    public int getPadding() {
        return padding;
    }

    public void setPadding(int padding) {
        this.padding = Math.max(0, padding);
        setBorder(createBorder());
        revalidate();
        repaint();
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
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            drawCard(g2);
        } finally {
            g2.dispose();
        }
    }

    /**
     * ShadowBorder 在 paintBorder 阶段绘制（覆盖整块区域），
     * 因此阴影之后再补一次卡面，保证阴影只出现在卡片外侧。
     */
    @Override
    protected void paintBorder(Graphics g) {
        super.paintBorder(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            drawCard(g2);
        } finally {
            g2.dispose();
        }
    }

    private void drawCard(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Insets s = shadow.getBorderInsets(this);
        int x = s.left;
        int y = s.top;
        int w = getWidth() - s.left - s.right;
        int h = getHeight() - s.top - s.bottom;
        if (w <= 0 || h <= 0) {
            return;
        }
        int arc = Math.min(radius, Math.min(w, h));
        g2.setColor(DesignTokens.surface());
        g2.fillRoundRect(x, y, w - 1, h - 1, arc, arc);
        g2.setColor(hovered ? DesignTokens.borderStrong() : DesignTokens.border());
        g2.setStroke(new BasicStroke(1f));
        g2.drawRoundRect(x, y, w - 1, h - 1, arc, arc);
    }

    private Border createBorder() {
        return BorderFactory.createCompoundBorder(shadow,
                BorderFactory.createEmptyBorder(padding, padding, padding, padding));
    }

    private void applyHoverElevation() {
        if (shadow == null) {
            return;
        }
        DesignMetrics.Elevation effective = hoverable()
                ? DesignMetrics.Elevation.LARGE : elevation;
        if (shadow.getElevation() != effective) {
            shadow.setElevation(effective);
        }
    }

    private boolean hoverable() {
        return hovered && (elevation == DesignMetrics.Elevation.MEDIUM
                || elevation == DesignMetrics.Elevation.LARGE);
    }

    private Insets computeReservedInsets() {
        DesignMetrics.Elevation max = elevation == DesignMetrics.Elevation.MEDIUM
                || elevation == DesignMetrics.Elevation.LARGE
                ? DesignMetrics.Elevation.LARGE : elevation;
        return DesignMetrics.shadowInsets(max);
    }
}
