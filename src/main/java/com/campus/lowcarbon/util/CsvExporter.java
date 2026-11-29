package com.campus.lowcarbon.util;

import com.campus.lowcarbon.model.ItemCategory;
import com.campus.lowcarbon.model.StatisticsReport;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 统计报表 CSV 导出工具。
 */
public final class CsvExporter {

    private CsvExporter() {
    }

    public static void exportStatistics(StatisticsReport report, Path file) {
        try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            writeBom(writer);
            writer.write("指标,数值\n");
            writer.write(row("用户总数", report.getUserCount()));
            writer.write(row("物品总数", report.getItemCount()));
            writer.write(row("在售物品数", report.getAvailableItemCount()));
            writer.write(row("流转记录总数", report.getCirculationCount()));
            writer.write(row("成交流转数", report.getCompletedCirculationCount()));
            writer.write("分类,成交流转数\n");
            for (ItemCategory category : ItemCategory.values()) {
                writer.write(row(category.getLabel(),
                        report.getCompletedByCategory().getOrDefault(category, 0L)));
            }
            writer.write(row("低碳减排估算(kg CO2)", report.getCarbonReduction()));
        } catch (IOException e) {
            throw new IllegalStateException("导出CSV失败: " + e.getMessage(), e);
        }
    }

    private static String row(String key, Object value) {
        return escape(key) + "," + value + "\n";
    }

    private static String escape(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private static void writeBom(Writer writer) throws IOException {
        writer.write('\uFEFF');
    }
}
