package com.campus.lowcarbon.gui.ui;

import com.campus.lowcarbon.gui.theme.DesignTokens;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;

/**
 * 纯格式化工具：不依赖 Swing / 图形环境，可直接单元测试。
 * 所有返回值都是给界面展示的字符串，不参与业务计算。
 */
public final class UiFormat {

    private static final DateTimeFormatter DISPLAY_TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private static final Map<String, DesignTokens.StatusTone> TONES = Map.ofEntries(
            Map.entry("在售", DesignTokens.StatusTone.SUCCESS),
            Map.entry("已成交", DesignTokens.StatusTone.INFO),
            Map.entry("已预定", DesignTokens.StatusTone.WARNING),
            Map.entry("待确认", DesignTokens.StatusTone.WARNING),
            Map.entry("已下架", DesignTokens.StatusTone.NEUTRAL),
            Map.entry("已取消", DesignTokens.StatusTone.NEUTRAL),
            // 明确的错误/失败状态
            Map.entry("失败", DesignTokens.StatusTone.ERROR),
            Map.entry("已失败", DesignTokens.StatusTone.ERROR),
            Map.entry("已拒绝", DesignTokens.StatusTone.ERROR),
            Map.entry("异常", DesignTokens.StatusTone.ERROR),
            Map.entry("错误", DesignTokens.StatusTone.ERROR),
            Map.entry("违规", DesignTokens.StatusTone.ERROR),
            Map.entry("超时", DesignTokens.StatusTone.ERROR));

    private UiFormat() {
    }

    /** 价格：固定两位小数，例如 {@code "¥ 12.50"}。 */
    public static String price(double value) {
        return String.format(Locale.ROOT, "¥ %.2f", value);
    }

    /**
     * ISO 本地时间（TimeUtils.now() 的格式）→ {@code "2026-12-07 14:30"}。
     * null、空白或无法解析的输入原样返回。
     */
    public static String timestamp(String iso) {
        if (iso == null || iso.isBlank()) {
            return iso;
        }
        String text = iso.trim();
        try {
            LocalDateTime parsed = LocalDateTime.parse(text.replace(' ', 'T'),
                    DateTimeFormatter.ISO_LOCAL_DATE_TIME);
            return parsed.format(DISPLAY_TIME);
        } catch (RuntimeException e) {
            return iso;
        }
    }

    /** ID：例如 {@code "#1024"}。 */
    public static String id(long value) {
        return "#" + value;
    }

    /** 信用分：保留一位小数，例如 {@code "100.0"}。 */
    public static String credit(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    /** 计数：千分位分组，例如 {@code "1,234"}。 */
    public static String count(long value) {
        return String.format(Locale.ROOT, "%,d", value);
    }

    /** 评分：固定 5 位，实心星 + 空心星补齐，例如 {@code "★★★☆☆"}。 */
    public static String stars(int score) {
        int filled = Math.max(0, Math.min(5, score));
        StringBuilder sb = new StringBuilder(5);
        for (int i = 0; i < filled; i++) {
            sb.append('★');
        }
        for (int i = filled; i < 5; i++) {
            sb.append('☆');
        }
        return sb.toString();
    }

    /**
     * 状态文案 → 语义色调；未知状态（含 null）一律 NEUTRAL。
     * 同时接受英文状态名与 {@link DesignTokens.StatusTone} 枚举名。
     */
    public static DesignTokens.StatusTone tone(String statusLabel) {
        if (statusLabel == null) {
            return DesignTokens.StatusTone.NEUTRAL;
        }
        String label = statusLabel.trim();
        DesignTokens.StatusTone tone = TONES.get(label);
        if (tone != null) {
            return tone;
        }
        return switch (label.toUpperCase(Locale.ROOT)) {
            case "SUCCESS", "AVAILABLE", "COMPLETED_TRADE" -> DesignTokens.StatusTone.SUCCESS;
            case "INFO", "COMPLETED", "TRADED", "SOLD" -> DesignTokens.StatusTone.INFO;
            case "WARNING", "PENDING", "RESERVED", "WAITING" -> DesignTokens.StatusTone.WARNING;
            case "NEUTRAL", "REMOVED", "CANCELLED", "CLOSED" -> DesignTokens.StatusTone.NEUTRAL;
            case "ERROR", "FAILED", "FAILURE", "REJECTED", "EXCEPTION" -> DesignTokens.StatusTone.ERROR;
            default -> DesignTokens.StatusTone.NEUTRAL;
        };
    }
}
