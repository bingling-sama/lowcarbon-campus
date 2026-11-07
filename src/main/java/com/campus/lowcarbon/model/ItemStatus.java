package com.campus.lowcarbon.model;

/**
 * 物品状态。
 */
public enum ItemStatus {

    AVAILABLE("在售"),
    RESERVED("已预定"),
    TRADED("已成交"),
    REMOVED("已下架");

    private final String label;

    ItemStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static ItemStatus from(String name) {
        if (name == null) {
            return AVAILABLE;
        }
        try {
            return valueOf(name.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return AVAILABLE;
        }
    }
}
