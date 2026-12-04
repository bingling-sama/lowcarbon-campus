package com.campus.lowcarbon.gui.ui;

import com.campus.lowcarbon.gui.theme.DesignFonts;
import com.campus.lowcarbon.gui.theme.DesignTokens;

import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableModel;
import java.awt.Component;
import java.util.List;

/**
 * GUI 通用工具：表格模型、选中行取值、错误弹窗等重复代码的复用点。
 */
public final class UiUtils {

    private UiUtils() {
    }

    /**
     * 创建只读表格模型；列类型从已有数据推断，便于排序器与默认渲染器工作。
     */
    public static DefaultTableModel createModel(String... columns) {
        return new DefaultTableModel(columns == null ? new String[0] : columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int column) {
                for (int row = 0; row < getRowCount(); row++) {
                    Object value = getValueAt(row, column);
                    if (value != null) {
                        return value.getClass();
                    }
                }
                return Object.class;
            }
        };
    }

    /** 选中行的模型索引（未选中返回 -1），用于按模型取数据前转换视图行号。 */
    public static int selectedModelRow(JTable table) {
        if (table == null) {
            return -1;
        }
        int row = table.getSelectedRow();
        if (row < 0 || row >= table.getRowCount()) {
            return -1;
        }
        try {
            return table.convertRowIndexToModel(row);
        } catch (RuntimeException e) {
            return -1;
        }
    }

    /**
     * 获取表格选中行首列的长整型 ID，未选中或取值非法返回 -1。
     */
    public static long selectedId(JTable table) {
        return selectedId(table, 0);
    }

    /** 获取选中行指定列（视图列索引）的长整型 ID，容忍 -1 行号与 null 值。 */
    public static long selectedId(JTable table, int column) {
        if (table == null) {
            return -1;
        }
        int row = table.getSelectedRow();
        if (row < 0 || row >= table.getRowCount() || column < 0 || column >= table.getColumnCount()) {
            return -1;
        }
        try {
            return asId(table.getValueAt(row, column));
        } catch (RuntimeException e) {
            return -1;
        }
    }

    /** 清空并批量写入行；null 安全。 */
    public static void replaceRows(DefaultTableModel model, List<Object[]> rows) {
        if (model == null) {
            return;
        }
        model.setRowCount(0);
        if (rows == null) {
            return;
        }
        for (Object[] row : rows) {
            if (row != null) {
                model.addRow(row);
            }
        }
    }

    /**
     * 弹出错误提示框：沿用 UiTheme 安装到 UIManager 的字体/颜色，不写死色值。
     */
    public static void showError(Component parent, String message) {
        UIManager.put("OptionPane.messageFont", DesignFonts.of(DesignFonts.TextRole.BODY));
        UIManager.put("OptionPane.messageForeground", DesignTokens.textPrimary());
        UIManager.put("OptionPane.background", DesignTokens.surface());
        JOptionPane.showMessageDialog(parent, message, "错误", JOptionPane.ERROR_MESSAGE);
    }

    private static long asId(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value == null) {
            return -1;
        }
        String text = value.toString().trim();
        if (text.startsWith("#")) {
            text = text.substring(1).trim();
        }
        if (text.isEmpty()) {
            return -1;
        }
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
