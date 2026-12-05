package com.campus.lowcarbon.gui.ui;

import javax.swing.table.DefaultTableModel;
import java.util.List;

/**
 * 表格模型工厂：声明列类型（供 TableRowSorter / 渲染器正确识别数值、布尔列）。
 */
public final class UiModels {

    private UiModels() {
    }

    /** 只读模型；{@code columnTypes} 可短于列名数组，缺少的列按 Object 处理。 */
    public static DefaultTableModel model(Class<?>[] columnTypes, String... columns) {
        return new DefaultTableModel(columns == null ? new String[0] : columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int column) {
                if (columnTypes != null && column >= 0 && column < columnTypes.length
                        && columnTypes[column] != null) {
                    return columnTypes[column];
                }
                return Object.class;
            }
        };
    }

    /** {@link UiUtils#replaceRows(DefaultTableModel, java.util.List)} 的便捷别名。 */
    public static void replaceRows(DefaultTableModel model, List<Object[]> rows) {
        UiUtils.replaceRows(model, rows);
    }
}
