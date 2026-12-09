package com.campus.lowcarbon.gui.theme;

import org.junit.jupiter.api.Test;

import java.awt.Color;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class DesignTokensTest {

    @Test
    void lightPaletteUsesDesignSpecColors() {
        assertEquals(new Color(0xFAFAFA), DesignTokens.light().getBackground());
        assertEquals(new Color(0xFFFFFF), DesignTokens.light().getSurface());
        assertEquals(new Color(0x22C55E), DesignTokens.light().getSuccess());
        assertEquals(new Color(0xF59E0B), DesignTokens.light().getWarning());
        assertEquals(new Color(0xEF4444), DesignTokens.light().getError());
        assertEquals(new Color(0x3B82F6), DesignTokens.light().getInfo());
        assertEquals(new Color(0x22D3EE), DesignTokens.light().getSecondary());
        assertEquals(new Color(0xFACC15), DesignTokens.light().getTertiary());
        assertEquals(new Color(0x171717), DesignTokens.light().getTextPrimary());
    }

    @Test
    void brandGreenRemainsPrimary() {
        assertEquals(new Color(0x2E7D32), DesignTokens.light().getPrimary());
        assertEquals(new Color(0x66BB6A), DesignTokens.dark().getPrimary());
    }

    @Test
    void darkPaletteIsDerivedAndDistinct() {
        assertNotEquals(DesignTokens.light().getBackground(), DesignTokens.dark().getBackground());
        assertNotEquals(DesignTokens.light().getSurface(), DesignTokens.dark().getSurface());
        assertNotEquals(DesignTokens.light().getTextPrimary(), DesignTokens.dark().getTextPrimary());
        assertEquals(DesignTokens.Mode.LIGHT, DesignTokens.light().mode());
        assertEquals(DesignTokens.Mode.DARK, DesignTokens.dark().mode());
    }

    @Test
    void currentDelegatesToActiveMode() {
        assertSame(com.campus.lowcarbon.gui.UiTheme.isDark()
                ? DesignTokens.dark() : DesignTokens.light(), DesignTokens.current());
    }

    @Test
    void alphaAndMixHelpers() {
        Color c = DesignTokens.withAlpha(new Color(0x112233), 0.5f);
        assertEquals(128, c.getAlpha());
        assertEquals(new Color(0x112233), DesignTokens.mix(new Color(0x112233), Color.WHITE, 0f));
        assertEquals(Color.WHITE, DesignTokens.mix(new Color(0x112233), Color.WHITE, 1f));
    }

    @Test
    void statusTonesHaveContrastingSurfaces() {
        for (DesignTokens.StatusTone tone : DesignTokens.StatusTone.values()) {
            assertNotEquals(DesignTokens.light().getStatusBg(tone), DesignTokens.light().getStatusFg(tone));
            assertNotEquals(DesignTokens.dark().getStatusBg(tone), DesignTokens.dark().getStatusFg(tone));
        }
    }
}
