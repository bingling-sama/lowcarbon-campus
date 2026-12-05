package com.campus.lowcarbon.gui.ui;

import com.campus.lowcarbon.gui.theme.DesignFonts;
import com.campus.lowcarbon.gui.theme.DesignMetrics;
import com.campus.lowcarbon.gui.theme.DesignTokens;
import com.campus.lowcarbon.gui.theme.ThemeAware;

import javax.swing.ButtonModel;
import javax.swing.JButton;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;

/**
 * 设计系统按钮：12px 圆角矩形，四种变体与三档尺寸。
 *
 * <p>背景、描边、前景色全部在绘制时从 {@link DesignTokens} 读取；悬停/按下状态取自
 * {@link ButtonModel}（FlatLaf 会维护 rollover），因此不需要额外的鼠标状态字段。
 * 文字由 {@link DesignFonts} 自绘（内置 Nunito Bold + 显式中文回退），实心 CTA 带轻量投影与渐变。
 */
public class VButton extends JButton implements ThemeAware {

    public enum Variant { FILLED, OUTLINE, GHOST, DESTRUCTIVE }

    public enum Size { SMALL, MEDIUM, LARGE }

    private static final float OUTLINE_WIDTH = 2f;
    private static final float FOCUS_WIDTH = 3f;

    private Variant variant = Variant.FILLED;
    private Size buttonSize = Size.MEDIUM;

    public VButton(String text) {
        this(text, Variant.FILLED);
    }

    public VButton(String text, Variant variant) {
        this(text, variant, Size.MEDIUM);
    }

    public VButton(String text, Variant variant, Size buttonSize) {
        super(text);
        this.variant = variant == null ? Variant.FILLED : variant;
        this.buttonSize = buttonSize == null ? Size.MEDIUM : buttonSize;
        setFont(DesignFonts.of(DesignFonts.TextRole.BUTTON));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        applyMargin();
    }

    public void setVariant(Variant variant) {
        this.variant = variant == null ? Variant.FILLED : variant;
        repaint();
    }

    public Variant getVariant() {
        return variant;
    }

    public void setButtonSize(Size buttonSize) {
        this.buttonSize = buttonSize == null ? Size.MEDIUM : buttonSize;
        applyMargin();
        revalidate();
        repaint();
    }

    public Size getButtonSize() {
        return buttonSize;
    }

    @Override
    public void updateUI() {
        super.updateUI();
        // 构造期间（super(text)）也会调用，不能在这里读取尚未初始化的字段。
        setFont(DesignFonts.of(DesignFonts.TextRole.BUTTON));
        setContentAreaFilled(false);
        setOpaque(false);
        setBorderPainted(false);
        setFocusPainted(true);
        repaint();
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        setCursor(Cursor.getPredefinedCursor(enabled ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        repaint();
    }

    @Override
    public void onThemeChanged(DesignTokens tokens) {
        setFont(DesignFonts.of(DesignFonts.TextRole.BUTTON));
        repaint();
    }

    @Override
    public VToolTip createToolTip() {
        VToolTip tip = new VToolTip();
        tip.setComponent(this);
        return tip;
    }

    @Override
    public Dimension getPreferredSize() {
        // 严格按 DESIGN.md 的三档尺寸：高度固定为 34/42/50，水平内边距 18/28/36。
        // 不用 JButton 的 margin 推导高度，否则 12px 垂直 padding 会把 Small 撑成 Medium。
        String label = getText() == null ? "" : getText();
        java.awt.FontMetrics fm = getFontMetrics(getFont());
        int textWidth = fm == null ? label.length() * 12 : fm.stringWidth(label);
        int width = textWidth + 2 * hPadFor(buttonSize) + 8;
        return new Dimension(Math.max(width, heightFor(buttonSize)), heightFor(buttonSize));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            int arc = Math.min(DesignMetrics.R_MEDIUM * 2, Math.min(w, h)); // 12px 圆角矩形
            ButtonModel model = getModel();
            boolean hover = isEnabled() && model.isRollover();
            boolean pressed = isEnabled() && model.isArmed() && model.isPressed();
            boolean disabled = !isEnabled();

            Color background = disabled ? disabledBackground() : backgroundFor(hover, pressed);
            Color outline = disabled ? disabledOutline() : outlineFor();
            Color foreground = disabled ? DesignTokens.disabled() : foregroundFor();

            if (background != null) {
                g2.setColor(background);
                g2.fillRoundRect(0, 0, w, h, arc, arc);
            }
            if (outline != null) {
                g2.setColor(outline);
                g2.setStroke(new BasicStroke(OUTLINE_WIDTH));
                g2.drawRoundRect(1, 1, Math.max(0, w - 3), Math.max(0, h - 3), arc, arc);
            }
            if (isFocusOwner() && isFocusPainted()) {
                g2.setColor(DesignTokens.focusRing());
                g2.setStroke(new BasicStroke(FOCUS_WIDTH));
                g2.drawRoundRect(2, 2, Math.max(0, w - 5), Math.max(0, h - 5), arc, arc);
            }
            // 自绘文字：真正使用内置的 Nunito Bold 字形，中文按字符回退，不再依赖系统字重
            g2.setColor(foreground);
            DesignFonts.drawStringCentered(g2, getText(), w / 2f, h / 2f, textRole());
        } finally {
            g2.dispose();
        }
    }

    private DesignFonts.TextRole textRole() {
        return variant == Variant.GHOST ? DesignFonts.TextRole.LABEL : DesignFonts.TextRole.BUTTON;
    }

    private Color disabledBackground() {
        return switch (variant) {
            case FILLED, DESTRUCTIVE -> DesignTokens.disabledBg();
            default -> null;
        };
    }

    private Color disabledOutline() {
        return switch (variant) {
            case FILLED, DESTRUCTIVE, OUTLINE -> DesignTokens.border();
            case GHOST -> null;
        };
    }

    private Color backgroundFor(boolean hover, boolean pressed) {
        return switch (variant) {
            case FILLED -> pressed ? DesignTokens.primaryActive()
                    : hover ? DesignTokens.primaryHover() : DesignTokens.primary();
            case DESTRUCTIVE -> pressed ? DesignTokens.mix(DesignTokens.error(),
                    DesignTokens.shadowColor(), 0.28f)
                    : hover ? DesignTokens.mix(DesignTokens.error(),
                    DesignTokens.shadowColor(), 0.15f) : DesignTokens.error();
            case OUTLINE -> hover || pressed ? DesignTokens.primarySoft() : null;
            case GHOST -> pressed ? DesignTokens.mix(DesignTokens.surfaceHover(),
                    DesignTokens.border(), 0.25f) : hover ? DesignTokens.surfaceHover() : null;
        };
    }

    private Color outlineFor() {
        return variant == Variant.OUTLINE ? DesignTokens.primary() : null;
    }

    private Color foregroundFor() {
        return switch (variant) {
            case FILLED, DESTRUCTIVE -> DesignTokens.onPrimary();
            case OUTLINE -> DesignTokens.primary();
            case GHOST -> DesignTokens.textSecondary();
        };
    }

    private void applyMargin() {
        setMargin(new Insets(0, hPadFor(buttonSize), 0, hPadFor(buttonSize)));
    }

    private static int hPadFor(Size size) {
        return switch (size == null ? Size.SMALL : size) {
            case SMALL -> 18;
            case MEDIUM -> 28;
            case LARGE -> 36;
        };
    }

    private static int heightFor(Size size) {
        return switch (size == null ? Size.MEDIUM : size) {
            case SMALL -> DesignMetrics.BUTTON_SM;
            case MEDIUM -> DesignMetrics.BUTTON_MD;
            case LARGE -> DesignMetrics.BUTTON_LG;
        };
    }
}
