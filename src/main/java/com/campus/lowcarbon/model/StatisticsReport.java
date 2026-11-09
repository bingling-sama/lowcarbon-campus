package com.campus.lowcarbon.model;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 平台统计数据报表（数据传输对象）。
 * 汇总用户/物品/流转数量与低碳减排估算，供统计模块与 CSV 导出使用。
 */
public class StatisticsReport {

    private final long userCount;
    private final long itemCount;
    private final long availableItemCount;
    private final long circulationCount;
    private final long completedCirculationCount;
    private final Map<ItemCategory, Long> completedByCategory;
    private final double carbonReduction;

    public StatisticsReport(long userCount, long itemCount, long availableItemCount,
                            long circulationCount, long completedCirculationCount,
                            Map<ItemCategory, Long> completedByCategory, double carbonReduction) {
        this.userCount = userCount;
        this.itemCount = itemCount;
        this.availableItemCount = availableItemCount;
        this.circulationCount = circulationCount;
        this.completedCirculationCount = completedCirculationCount;
        this.completedByCategory = new LinkedHashMap<>(completedByCategory);
        this.carbonReduction = carbonReduction;
    }

    public long getUserCount() {
        return userCount;
    }

    public long getItemCount() {
        return itemCount;
    }

    public long getAvailableItemCount() {
        return availableItemCount;
    }

    public long getCirculationCount() {
        return circulationCount;
    }

    public long getCompletedCirculationCount() {
        return completedCirculationCount;
    }

    public Map<ItemCategory, Long> getCompletedByCategory() {
        return completedByCategory;
    }

    public double getCarbonReduction() {
        return carbonReduction;
    }
}
