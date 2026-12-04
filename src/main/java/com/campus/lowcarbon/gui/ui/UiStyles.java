package com.campus.lowcarbon.gui.ui;

import com.campus.lowcarbon.gui.theme.DesignFonts;
import com.campus.lowcarbon.gui.theme.DesignMetrics;
import com.campus.lowcarbon.gui.theme.DesignTokens;
import com.campus.lowcarbon.gui.theme.ThemeAware;

import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableModel;
import javax.swing.table.TableRowSorter;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Comparator;

/**
 * 表格/控件样式工具：统一行高、表头、选择色、排序器、Chip 状态渲染器与空状态。
 *
 * <p>颜色通过 UIManager + {@link DesignTokens} 在每次调用/主题刷新时求值，
 * 自定义渲染器则在绘制时取色，均不缓存主题色。
 */
public final class UiStyles {

    /** DefaultTableModel#getColumnClass 默认返回 Object，数值列需显式安装比较器。 */
    private static final Comparator<Object> NUMERIC_COMPARATOR = (left, right) -> {
        if (left == right) {
            return 0;
        }
        if (left == null) {
            return -1;
        }
        if (right == null) {
            return 1;
        }
        Double a = numeric(left);
        Double b = numeric(right);
        if (a != null && b != null) {
            return Double.compare(a, b);
        }
        return left.toString().compareToIgnoreCase(right.toString());
    };

    private UiStyles() {
    }

    /**
     * 应用 DESIGN.md 表格样式，并安装排序器、状态/ID 渲染器与空状态文案。
     */
    public static void styleTable(JTable table, String emptyTitle, String emptyHint) {
        if (table == null) {
            return;
        }
        // UIManager 选择色由 UiTheme 在主题切换时重新安装，此处保证调用即时生效
        UIManager.put("Table.selectionBackground", DesignTokens.selection());
        UIManager.put("Table.background", DesignTokens.surface());
        UIManager.put("Table.selectionForeground", DesignTokens.textPrimary());
        UIManager.put("Table.gridColor", DesignTokens.divider());
        UIManager.put("Table.alternateRowColor", DesignTokens.tableAlternate());
        UIManager.put("TableHeader.background", DesignTokens.surfaceAlt());
        UIManager.put("TableHeader.foreground", DesignTokens.textSecondary());
        UIManager.put("TableHeader.font", DesignFonts.of(DesignFonts.TextRole.OVERLINE));
        UIManager.put("Table.rowHeight", DesignMetrics.TABLE_ROW_H);
        table.updateUI();

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(DesignMetrics.TABLE_ROW_H);
        table.setAutoCreateRowSorter(false);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(false);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setFillsViewportHeight(true);

        JTableHeader header = table.getTableHeader();
        if (header != null) {
            header.setFont(DesignFonts.of(DesignFonts.TextRole.OVERLINE));
            header.setReorderingAllowed(false);
        }
        ensureSorter(table);
        installIdRenderers(table);
        if (table instanceof EmptyTable emptyTable) {
            emptyTable.setEmptyText(emptyTitle, emptyHint);
        }
    }

    /** 双击行触发动作（仅左键、且命中有效行）。 */
    public static void installDoubleClick(JTable table, Runnable action) {
        if (table == null || action == null) {
            return;
        }
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)
                        && table.rowAtPoint(e.getPoint()) >= 0) {
                    action.run();
                }
            }
        });
    }

    /** 为状态列安装语义色 Chip 渲染器。 */
    public static void installStatusRenderer(JTable table, int column) {
        if (table == null || column < 0 || column >= table.getColumnCount()) {
            return;
        }
        table.getColumnModel().getColumn(column).setCellRenderer(new StatusChipRenderer());
    }

    /** 设置/清除行过滤；必要时为 DefaultTableModel 补建排序器。 */
    public static void installFilter(JTable table,
                                     RowFilter<? super TableModel, ? super Integer> filter) {
        if (table == null) {
            return;
        }
        TableRowSorter<TableModel> rowSorter = ensureSorter(table);
        if (rowSorter != null) {
            rowSorter.setRowFilter(filter);
        }
    }

    /** 表格当前的 TableRowSorter（筛选 Chip 可复用）；无法建立时返回 null。 */
    public static TableRowSorter<TableModel> sorter(JTable table) {
        return table == null ? null : ensureSorter(table);
    }

    private static TableRowSorter<TableModel> ensureSorter(JTable table) {
        if (table.getRowSorter() instanceof TableRowSorter<?> existing) {
            @SuppressWarnings("unchecked")
            TableRowSorter<TableModel> typed = (TableRowSorter<TableModel>) existing;
            installComparators(typed, table.getModel());
            return typed;
        }
        if (table.getModel() instanceof DefaultTableModel) {
            TableRowSorter<TableModel> created = new TableRowSorter<>(table.getModel());
            table.setRowSorter(created);
            installComparators(created, table.getModel());
            return created;
        }
        return null;
    }

    private static void installComparators(TableRowSorter<TableModel> sorter, TableModel model) {
        // DefaultTableModel 的 getColumnClass 常返回 Object，且 styleTable 调用时表通常为空，
        // 因此给所有列安装"数值优先、字符串兜底"的比较器，后续加行也无需重新安装。
        for (int column = 0; column < model.getColumnCount(); column++) {
            if (sorter.getComparator(column) == null) {
                sorter.setComparator(column, NUMERIC_COMPARATOR);
            }
        }
    }

    private static Double numeric(Object value) {
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        String text = value.toString().trim();
        if (text.startsWith("#") || text.startsWith("¥")) {
            text = text.substring(1).trim();
        }
        text = text.replace(",", "");
        if (text.isEmpty()) {
            return null;
        }
        try {
            return Double.valueOf(text);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static void installIdRenderers(JTable table) {
        for (int column = 0; column < table.getColumnCount(); column++) {
            String name = table.getColumnName(column);
            if (name != null && (name.equals("编号") || name.toUpperCase().endsWith("ID"))) {
                table.getColumnModel().getColumn(column).setCellRenderer(new IdRenderer());
            }
        }
    }

    /** ID 列使用 CODE 排版角色，颜色在绘制时取色。 */
    private static final class IdRenderer extends JLabel implements TableCellRenderer, ThemeAware {

        private String text = "";
        private boolean rowSelected;

        private IdRenderer() {
            setOpaque(false);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            text = value == null ? "" : value.toString();
            rowSelected = isSelected;
            setText(text);
            return this;
        }

        @Override
        public void onThemeChanged(DesignTokens tokens) {
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                        RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                if (rowSelected) {
                    g2.setColor(DesignTokens.selection());
                    g2.fillRect(0, 0, getWidth(), getHeight());
                }
                FontMetrics fm = getFontMetrics(DesignFonts.of(DesignFonts.TextRole.CODE));
                float y = (getHeight() - fm.getHeight()) / 2f + fm.getAscent();
                g2.setColor(rowSelected ? DesignTokens.textPrimary() : DesignTokens.textSecondary());
                DesignFonts.drawString(g2, text, DesignMetrics.S8, y, DesignFonts.TextRole.CODE);
            } finally {
                g2.dispose();
            }
        }
    }
}
