package com.campus.lowcarbon.gui.ui;

import com.campus.lowcarbon.gui.theme.DesignTokens;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** 纯格式化逻辑的无头单元测试，不创建任何 Swing 组件。 */
class UiFormatTest {

    @Test
    void priceUsesYuanSymbolAndTwoDecimals() {
        assertEquals("¥ 12.50", UiFormat.price(12.5));
        assertEquals("¥ 0.00", UiFormat.price(0));
        assertEquals("¥ 1234.57", UiFormat.price(1234.567));
    }

    @Test
    void timestampFormatsIsoLocalDateTime() {
        assertEquals("2026-12-07 14:30", UiFormat.timestamp("2026-12-07T14:30:00"));
        assertEquals("2026-12-07 14:30", UiFormat.timestamp("2026-12-07T14:30:59.123"));
        assertEquals("2026-12-07 14:30", UiFormat.timestamp("2026-12-07 14:30:00"));
    }

    @Test
    void timestampIsTolerant() {
        assertEquals(null, UiFormat.timestamp(null));
        assertEquals("", UiFormat.timestamp(""));
        assertEquals("  ", UiFormat.timestamp("  "));
        assertEquals("not-a-date", UiFormat.timestamp("not-a-date"));
        assertEquals("2026-12-07", UiFormat.timestamp("2026-12-07"));
    }

    @Test
    void idPrefixesHash() {
        assertEquals("#1024", UiFormat.id(1024));
        assertEquals("#0", UiFormat.id(0));
    }

    @Test
    void creditKeepsOneDecimal() {
        assertEquals("100.0", UiFormat.credit(100));
        assertEquals("87.5", UiFormat.credit(87.46));
    }

    @Test
    void countGroupsThousands() {
        assertEquals("1,234", UiFormat.count(1234));
        assertEquals("0", UiFormat.count(0));
    }

    @Test
    void starsAlwaysFiveCharacters() {
        assertEquals("★★★★★", UiFormat.stars(5));
        assertEquals("★★★☆☆", UiFormat.stars(3));
        assertEquals("☆☆☆☆☆", UiFormat.stars(0));
        assertEquals("★★★★★", UiFormat.stars(9));
        assertEquals("☆☆☆☆☆", UiFormat.stars(-2));
    }

    @Test
    void toneMapsStatusLabels() {
        assertEquals(DesignTokens.StatusTone.SUCCESS, UiFormat.tone("在售"));
        assertEquals(DesignTokens.StatusTone.INFO, UiFormat.tone("已成交"));
        assertEquals(DesignTokens.StatusTone.WARNING, UiFormat.tone("已预定"));
        assertEquals(DesignTokens.StatusTone.WARNING, UiFormat.tone("待确认"));
        assertEquals(DesignTokens.StatusTone.NEUTRAL, UiFormat.tone("已下架"));
        assertEquals(DesignTokens.StatusTone.NEUTRAL, UiFormat.tone("已取消"));
        assertEquals(DesignTokens.StatusTone.ERROR, UiFormat.tone("失败"));
        assertEquals(DesignTokens.StatusTone.NEUTRAL, UiFormat.tone("未知状态"));
        assertEquals(DesignTokens.StatusTone.NEUTRAL, UiFormat.tone(null));
    }
}
