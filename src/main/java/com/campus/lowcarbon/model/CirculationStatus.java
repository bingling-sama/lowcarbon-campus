package com.campus.lowcarbon.model;

/**
 * 流转记录状态。
 */
public enum CirculationStatus {

    PENDING("待确认"),
    COMPLETED("已成交"),
    CANCELLED("已取消");

    private final String label;

    CirculationStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static CirculationStatus from(String name) {
        if (name == null) {
            return PENDING;
        }
        try {
            return valueOf(name.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return PENDING;
        }
    }
}
