package com.campus.lowcarbon.gui.theme;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DesignMetricsTest {

    @Test
    void spacingScaleMatchesDesignSpec() {
        assertEquals(4, DesignMetrics.S4);
        assertEquals(8, DesignMetrics.S8);
        assertEquals(16, DesignMetrics.S16);
        assertEquals(24, DesignMetrics.S24);
        assertEquals(32, DesignMetrics.S32);
        assertEquals(48, DesignMetrics.S48);
        assertEquals(64, DesignMetrics.S64);
        assertEquals(96, DesignMetrics.S96);
        assertEquals(128, DesignMetrics.S128);
        assertEquals(56, DesignMetrics.SECTION_SM);
        assertEquals(80, DesignMetrics.SECTION_MD);
        assertEquals(112, DesignMetrics.SECTION_LG);
    }

    @Test
    void radiiAndHeightsMatchDesignSpec() {
        assertEquals(0, DesignMetrics.R_NONE);
        assertEquals(4, DesignMetrics.R_SMALL);
        assertEquals(12, DesignMetrics.R_MEDIUM);
        assertEquals(16, DesignMetrics.R_LARGE);
        assertEquals(24, DesignMetrics.R_XL);
        assertEquals(9999, DesignMetrics.R_FULL);
        assertEquals(44, DesignMetrics.INPUT_H);
        assertEquals(48, DesignMetrics.LIST_ITEM_H);
        assertEquals(40, DesignMetrics.TABLE_ROW_H);
        assertEquals(34, DesignMetrics.BUTTON_SM);
        assertEquals(42, DesignMetrics.BUTTON_MD);
        assertEquals(50, DesignMetrics.BUTTON_LG);
        assertEquals(34, DesignMetrics.CHIP_H);
    }

    @Test
    void elevationLayersAreTwoPerSpec() {
        for (DesignMetrics.Elevation e : DesignMetrics.Elevation.values()) {
            if (e == DesignMetrics.Elevation.NONE) {
                assertTrue(DesignMetrics.layers(e).isEmpty());
            } else {
                assertEquals(2, DesignMetrics.layers(e).size());
            }
        }
        assertEquals(0.06f, DesignMetrics.layers(DesignMetrics.Elevation.SUBTLE).get(0).alpha());
        assertEquals(14, DesignMetrics.layers(DesignMetrics.Elevation.PRODUCT_HOVER).get(0).dy());
        assertTrue(DesignMetrics.layers(DesignMetrics.Elevation.PRODUCT_HOVER).get(0).primaryTint());
    }

    @Test
    void shadowInsetsGrowWithElevationButStayDesktopFriendly() {
        int subtle = DesignMetrics.shadowInsets(DesignMetrics.Elevation.SUBTLE).left;
        int medium = DesignMetrics.shadowInsets(DesignMetrics.Elevation.MEDIUM).left;
        int overlay = DesignMetrics.shadowInsets(DesignMetrics.Elevation.OVERLAY).left;
        assertTrue(subtle <= medium && medium <= overlay);
        assertTrue(overlay <= 18);
    }
}
