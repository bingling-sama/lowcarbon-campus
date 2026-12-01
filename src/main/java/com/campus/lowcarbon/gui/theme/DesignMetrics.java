package com.campus.lowcarbon.gui.theme;

import java.awt.Insets;
import java.util.List;

/** DESIGN.md 的间距、圆角、尺寸与层次阴影规格（桌面端适配）。 */
public final class DesignMetrics {

    /** 8px 基准刻度。 */
    public static final int S4 = 4;
    public static final int S8 = 8;
    public static final int S12 = 12;
    public static final int S16 = 16;
    public static final int S24 = 24;
    public static final int S32 = 32;
    public static final int S48 = 48;
    public static final int S64 = 64;
    public static final int S96 = 96;
    public static final int S128 = 128;

    /** Section spacing：mobile / tablet / desktop。 */
    public static final int SECTION_SM = 56;
    public static final int SECTION_MD = 80;
    public static final int SECTION_LG = 112;

    public static final int R_NONE = 0;
    public static final int R_SMALL = 4;
    public static final int R_MEDIUM = 12;
    public static final int R_LARGE = 16;
    public static final int R_XL = 24;
    public static final int R_FULL = 9999;

    public static final int PAD_SM = 8;
    public static final int PAD_MD = 16;
    public static final int PAD_LG = 24;

    public static final int INPUT_H = 44;
    public static final int LIST_ITEM_H = 48;
    /** 桌面密集表格对 48px 列表项的适配值。 */
    public static final int TABLE_ROW_H = 40;
    public static final int BUTTON_SM = 34;
    public static final int BUTTON_MD = 42;
    public static final int BUTTON_LG = 50;
    public static final int CHIP_H = 34;
    public static final int ICON = 20;
    public static final int TOOLTIP_MAX_W = 200;
    public static final int TOOLTIP_DELAY = 200;

    public enum Elevation { NONE, SUBTLE, MEDIUM, LARGE, OVERLAY, PRODUCT_HOVER }

    /** 一层阴影的规格：dy 偏移、blur 模糊、alpha 透明度、是否使用品牌绿着色。 */
    public record ShadowLayer(int dy, int blur, float alpha, boolean primaryTint) {
    }

    private static final List<ShadowLayer> SUBTLE = List.of(
            new ShadowLayer(1, 3, 0.06f, false), new ShadowLayer(1, 2, 0.04f, false));
    private static final List<ShadowLayer> MEDIUM = List.of(
            new ShadowLayer(4, 6, 0.07f, false), new ShadowLayer(2, 4, 0.05f, false));
    private static final List<ShadowLayer> LARGE = List.of(
            new ShadowLayer(10, 25, 0.10f, false), new ShadowLayer(6, 10, 0.06f, false));
    private static final List<ShadowLayer> OVERLAY = List.of(
            new ShadowLayer(25, 50, 0.15f, false), new ShadowLayer(12, 24, 0.08f, false));
    /** DESIGN.md 的 Product Hover 用洋红着色，本项目保留绿色品牌色，改用主色着色。 */
    private static final List<ShadowLayer> PRODUCT_HOVER = List.of(
            new ShadowLayer(14, 32, 0.12f, true), new ShadowLayer(6, 12, 0.06f, false));

    private DesignMetrics() {
    }

    public static List<ShadowLayer> layers(Elevation e) {
        if (e == null) {
            return List.of();
        }
        return switch (e) {
            case SUBTLE -> SUBTLE;
            case MEDIUM -> MEDIUM;
            case LARGE -> LARGE;
            case OVERLAY -> OVERLAY;
            case PRODUCT_HOVER -> PRODUCT_HOVER;
            case NONE -> List.of();
        };
    }

    /** 为阴影预留的外扩边距；限制在桌面合理的范围内，避免卡片内容被推得过远。 */
    public static Insets shadowInsets(Elevation e) {
        int max = 0;
        for (ShadowLayer layer : layers(e)) {
            max = Math.max(max, layer.dy() + layer.blur());
        }
        int inset = Math.min(Math.max(max / 3, 3), 18);
        return new Insets(inset, inset, inset + Math.min(max / 6, 6), inset);
    }
}
