package com.campus.lowcarbon.model;

/**
 * 物品分类。
 */
public enum ItemCategory {

    TEXTBOOK("教材图书", 1.5),
    DIGITAL("数码配件", 3.0),
    SPORTS("文体用品", 2.0),
    DAILY("生活物资", 1.0),
    OTHER("其他", 0.5);

    private final String label;
    private final double carbonFactor;

    ItemCategory(String label, double carbonFactor) {
        this.label = label;
        this.carbonFactor = carbonFactor;
    }

    public String getLabel() {
        return label;
    }

    /**
     * 每流转一件该分类物品所节约的碳排放估算量（单位：千克 CO2）。
     */
    public double getCarbonFactor() {
        return carbonFactor;
    }

    public static ItemCategory from(String name) {
        if (name == null) {
            return OTHER;
        }
        try {
            return valueOf(name.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return OTHER;
        }
    }
}
