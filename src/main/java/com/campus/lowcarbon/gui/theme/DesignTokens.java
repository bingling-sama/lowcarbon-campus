package com.campus.lowcarbon.gui.theme;

import com.campus.lowcarbon.gui.UiTheme;

import java.awt.Color;
import java.util.EnumMap;
import java.util.Map;

/**
 * 设计系统色板：DESIGN.md 的语义色 + 低碳绿品牌主色。
 *
 * <p>亮色板严格采用 DESIGN.md 的背景、表面、语义色与中性色；DESIGN.md 未提供暗色板，
 * 暗色板为按相同语义层级派生（更深的表面、更浅的文字与状态色），见 {@link #dark()}。
 * 所有取色入口都是静态且模式感知的，自定义绘制组件应在绘制时调用，避免缓存颜色导致暗色主题失效。
 */
public final class DesignTokens {

    public enum Mode { LIGHT, DARK }

    public enum StatusTone { SUCCESS, WARNING, ERROR, INFO, NEUTRAL }

    private static final DesignTokens LIGHT = lightPalette();
    private static final DesignTokens DARK = darkPalette();

    private final Mode mode;
    private final Color background;
    private final Color surface;
    private final Color surfaceAlt;
    private final Color surfaceHover;
    private final Color textPrimary;
    private final Color textSecondary;
    private final Color textTertiary;
    private final Color border;
    private final Color borderStrong;
    private final Color divider;
    private final Color focus;
    private final Color focusRing;
    private final Color primary;
    private final Color primaryHover;
    private final Color primaryActive;
    private final Color onPrimary;
    private final Color primarySoft;
    private final Color primarySoftText;
    private final Color secondary;
    private final Color tertiary;
    private final Color success;
    private final Color warning;
    private final Color error;
    private final Color info;
    private final Color selection;
    private final Color tableAlternate;
    private final Color tooltipBg;
    private final Color tooltipFg;
    private final Color disabled;
    private final Color disabledBg;
    private final Color shadowColor;
    private final Map<StatusTone, Color[]> statusSurfaces;

    @SuppressWarnings("ParameterNumber")
    private DesignTokens(Mode mode, Color background, Color surface, Color surfaceAlt, Color surfaceHover,
                         Color textPrimary, Color textSecondary, Color textTertiary, Color border,
                         Color borderStrong, Color divider, Color focus, Color focusRing,
                         Color primary, Color primaryHover, Color primaryActive, Color onPrimary,
                         Color primarySoft, Color primarySoftText, Color secondary, Color tertiary,
                         Color success, Color warning, Color error, Color info, Color selection,
                         Color tableAlternate, Color tooltipBg, Color tooltipFg, Color disabled,
                         Color disabledBg, Color shadowColor, Map<StatusTone, Color[]> statusSurfaces) {
        this.mode = mode;
        this.background = background;
        this.surface = surface;
        this.surfaceAlt = surfaceAlt;
        this.surfaceHover = surfaceHover;
        this.textPrimary = textPrimary;
        this.textSecondary = textSecondary;
        this.textTertiary = textTertiary;
        this.border = border;
        this.borderStrong = borderStrong;
        this.divider = divider;
        this.focus = focus;
        this.focusRing = focusRing;
        this.primary = primary;
        this.primaryHover = primaryHover;
        this.primaryActive = primaryActive;
        this.onPrimary = onPrimary;
        this.primarySoft = primarySoft;
        this.primarySoftText = primarySoftText;
        this.secondary = secondary;
        this.tertiary = tertiary;
        this.success = success;
        this.warning = warning;
        this.error = error;
        this.info = info;
        this.selection = selection;
        this.tableAlternate = tableAlternate;
        this.tooltipBg = tooltipBg;
        this.tooltipFg = tooltipFg;
        this.disabled = disabled;
        this.disabledBg = disabledBg;
        this.shadowColor = shadowColor;
        this.statusSurfaces = statusSurfaces;
    }

    public static DesignTokens light() {
        return LIGHT;
    }

    public static DesignTokens dark() {
        return DARK;
    }

    public static DesignTokens current() {
        return UiTheme.isDark() ? DARK : LIGHT;
    }

    public Mode mode() {
        return mode;
    }

    // ---------- 亮色板（DESIGN.md 原值） ----------

    private static DesignTokens lightPalette() {
        Map<StatusTone, Color[]> chips = new EnumMap<>(StatusTone.class);
        chips.put(StatusTone.SUCCESS, new Color[]{new Color(0xDCFCE7), new Color(0x166534)});
        chips.put(StatusTone.WARNING, new Color[]{new Color(0xFEF9C3), new Color(0x854D0E)});
        chips.put(StatusTone.ERROR, new Color[]{new Color(0xFEE2E2), new Color(0x991B1B)});
        chips.put(StatusTone.INFO, new Color[]{new Color(0xE3F2FD), new Color(0x1565C0)});
        chips.put(StatusTone.NEUTRAL, new Color[]{new Color(0xF5F5F5), new Color(0x525252)});
        return new DesignTokens(Mode.LIGHT,
                new Color(0xFAFAFA), new Color(0xFFFFFF), new Color(0xF5F5F5), new Color(0xF5F5F5),
                new Color(0x171717), new Color(0x525252), new Color(0xA3A3A3),
                new Color(0xD4D4D4), new Color(0xE5E5E5), new Color(0xE5E5E5),
                new Color(0x2E7D32), withAlphaStatic(new Color(0x2E7D32), 0.15f),
                new Color(0x2E7D32), new Color(0x1B5E20), new Color(0x145A18), new Color(0xFFFFFF),
                new Color(0xE8F5E9), new Color(0x166534),
                new Color(0x22D3EE), new Color(0xFACC15),
                new Color(0x22C55E), new Color(0xF59E0B), new Color(0xEF4444), new Color(0x3B82F6),
                new Color(0xC8E6C9), new Color(0xF4FBF4),
                new Color(0x171717), new Color(0xFFFFFF),
                new Color(0xA3A3A3), new Color(0xF5F5F5),
                new Color(0x000000), chips);
    }

    // ---------- 暗色板（派生） ----------

    private static DesignTokens darkPalette() {
        Map<StatusTone, Color[]> chips = new EnumMap<>(StatusTone.class);
        chips.put(StatusTone.SUCCESS, new Color[]{new Color(0x14361F), new Color(0x86EFAC)});
        chips.put(StatusTone.WARNING, new Color[]{new Color(0x3B2E10), new Color(0xFDE68A)});
        chips.put(StatusTone.ERROR, new Color[]{new Color(0x3B1D1D), new Color(0xFCA5A5)});
        chips.put(StatusTone.INFO, new Color[]{new Color(0x142B45), new Color(0x93C5FD)});
        chips.put(StatusTone.NEUTRAL, new Color[]{new Color(0x333333), new Color(0xD4D4D4)});
        return new DesignTokens(Mode.DARK,
                new Color(0x1C1C1C), new Color(0x262626), new Color(0x2E2E2E), new Color(0x333333),
                new Color(0xE5E5E5), new Color(0xA3A3A3), new Color(0x737373),
                new Color(0x3A3A3A), new Color(0x525252), new Color(0x333333),
                new Color(0x81C784), withAlphaStatic(new Color(0x66BB6A), 0.24f),
                new Color(0x66BB6A), new Color(0x81C784), new Color(0xA5D6A7), new Color(0x0F1B0F),
                new Color(0x1E2B1E), new Color(0x86EFAC),
                new Color(0x22D3EE), new Color(0xFACC15),
                new Color(0x22C55E), new Color(0xF59E0B), new Color(0xEF4444), new Color(0x3B82F6),
                new Color(0x2E4A2E), new Color(0x222722),
                new Color(0x171717), new Color(0xE5E5E5),
                new Color(0x737373), new Color(0x2E2E2E),
                new Color(0x000000), chips);
    }

    // ---------- 静态模式感知取色入口 ----------

    public static Color background() { return current().background; }
    public static Color surface() { return current().surface; }
    public static Color surfaceAlt() { return current().surfaceAlt; }
    public static Color surfaceHover() { return current().surfaceHover; }
    public static Color textPrimary() { return current().textPrimary; }
    public static Color textSecondary() { return current().textSecondary; }
    public static Color textTertiary() { return current().textTertiary; }
    public static Color border() { return current().border; }
    public static Color borderStrong() { return current().borderStrong; }
    public static Color divider() { return current().divider; }
    public static Color focus() { return current().focus; }
    public static Color focusRing() { return current().focusRing; }
    public static Color primary() { return current().primary; }
    public static Color primaryHover() { return current().primaryHover; }
    public static Color primaryActive() { return current().primaryActive; }
    public static Color onPrimary() { return current().onPrimary; }
    public static Color primarySoft() { return current().primarySoft; }
    public static Color primarySoftText() { return current().primarySoftText; }
    public static Color secondary() { return current().secondary; }
    public static Color tertiary() { return current().tertiary; }
    public static Color success() { return current().success; }
    public static Color warning() { return current().warning; }
    public static Color error() { return current().error; }
    public static Color info() { return current().info; }
    public static Color selection() { return current().selection; }
    public static Color tableAlternate() { return current().tableAlternate; }
    public static Color tooltipBg() { return current().tooltipBg; }
    public static Color tooltipFg() { return current().tooltipFg; }
    public static Color disabled() { return current().disabled; }
    public static Color disabledBg() { return current().disabledBg; }
    public static Color shadowColor() { return current().shadowColor; }

    public static Color successSurface() { return statusBg(StatusTone.SUCCESS); }
    public static Color successText() { return statusFg(StatusTone.SUCCESS); }
    public static Color warningSurface() { return statusBg(StatusTone.WARNING); }
    public static Color warningText() { return statusFg(StatusTone.WARNING); }
    public static Color errorSurface() { return statusBg(StatusTone.ERROR); }
    public static Color errorText() { return statusFg(StatusTone.ERROR); }
    public static Color infoSurface() { return statusBg(StatusTone.INFO); }
    public static Color infoText() { return statusFg(StatusTone.INFO); }

    public static Color statusBg(StatusTone tone) {
        return current().statusSurfaces.get(tone == null ? StatusTone.NEUTRAL : tone)[0];
    }

    public static Color statusFg(StatusTone tone) {
        return current().statusSurfaces.get(tone == null ? StatusTone.NEUTRAL : tone)[1];
    }

    // ---------- 实例取色（供 UiTheme.tokens() 使用） ----------

    public Color getBackground() { return background; }
    public Color getSurface() { return surface; }
    public Color getSurfaceAlt() { return surfaceAlt; }
    public Color getSurfaceHover() { return surfaceHover; }
    public Color getTextPrimary() { return textPrimary; }
    public Color getTextSecondary() { return textSecondary; }
    public Color getTextTertiary() { return textTertiary; }
    public Color getBorder() { return border; }
    public Color getBorderStrong() { return borderStrong; }
    public Color getDivider() { return divider; }
    public Color getFocus() { return focus; }
    public Color getFocusRing() { return focusRing; }
    public Color getPrimary() { return primary; }
    public Color getPrimaryHover() { return primaryHover; }
    public Color getPrimaryActive() { return primaryActive; }
    public Color getOnPrimary() { return onPrimary; }
    public Color getPrimarySoft() { return primarySoft; }
    public Color getPrimarySoftText() { return primarySoftText; }
    public Color getSecondary() { return secondary; }
    public Color getTertiary() { return tertiary; }
    public Color getSuccess() { return success; }
    public Color getWarning() { return warning; }
    public Color getError() { return error; }
    public Color getInfo() { return info; }
    public Color getSelection() { return selection; }
    public Color getTableAlternate() { return tableAlternate; }
    public Color getTooltipBg() { return tooltipBg; }
    public Color getTooltipFg() { return tooltipFg; }
    public Color getDisabled() { return disabled; }
    public Color getDisabledBg() { return disabledBg; }
    public Color getShadowColor() { return shadowColor; }
    public Color getStatusBg(StatusTone tone) { return statusSurfaces.get(tone == null ? StatusTone.NEUTRAL : tone)[0]; }
    public Color getStatusFg(StatusTone tone) { return statusSurfaces.get(tone == null ? StatusTone.NEUTRAL : tone)[1]; }

    private static Color withAlphaStatic(Color c, float alpha) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.round(alpha * 255));
    }

    /** 返回带指定 alpha 的同色。 */
    public static Color withAlpha(Color c, float alpha) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.round(Math.max(0, Math.min(1, alpha)) * 255));
    }

    /** 线性混合两个颜色，t=0 取 a，t=1 取 b。 */
    public static Color mix(Color a, Color b, float t) {
        float k = Math.max(0, Math.min(1, t));
        return new Color(Math.round(a.getRed() + (b.getRed() - a.getRed()) * k),
                Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * k),
                Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * k),
                Math.round(a.getAlpha() + (b.getAlpha() - a.getAlpha()) * k));
    }
}
