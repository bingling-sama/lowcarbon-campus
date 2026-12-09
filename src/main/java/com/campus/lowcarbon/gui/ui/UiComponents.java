package com.campus.lowcarbon.gui.ui;

import com.campus.lowcarbon.gui.UiTheme;
import com.campus.lowcarbon.gui.theme.DesignFonts;
import com.campus.lowcarbon.gui.theme.DesignMetrics;
import com.campus.lowcarbon.gui.theme.DesignTokens;
import com.campus.lowcarbon.gui.theme.ShadowBorder;
import com.campus.lowcarbon.gui.theme.ThemeAware;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.Window;
import java.util.function.Function;
import java.util.function.Supplier;

/** 设计系统组件工厂与常用对话框；所有自定义绘制均在绘制时读取 {@link DesignTokens}。 */
public final class UiComponents {

    private static final VCheckboxIcon CHECKBOX_ICON = new VCheckboxIcon();
    private static final VRadioIcon RADIO_ICON = new VRadioIcon();
    private static final Object[] YES_NO = {"确定", "取消"};

    static {
        // 屏幕在构造组件前会调用本类的工厂方法，因此图标会先于组件创建安装。
        installIcons();
        UiTheme.addThemeListener(tokens -> installIcons());
    }

    private UiComponents() {
    }

    /** 幂等安装复选框/单选框图标与 10px 图标间距。 */
    public static void installIcons() {
        UIManager.put("CheckBox.icon", CHECKBOX_ICON);
        UIManager.put("RadioButton.icon", RADIO_ICON);
        UIManager.put("CheckBox.iconTextGap", 10);
        UIManager.put("RadioButton.iconTextGap", 10);
        // UIManager.put 写入用户默认层，会保留在 FlatLaf.setup() 之后；
        // 主题切换时由上面的监听器再次确认，无需刷新已有组件树。
        for (Window window : Window.getWindows()) {
            repaintIconComponents(window);
        }
    }

    private static void repaintIconComponents(Container container) {
        for (Component child : container.getComponents()) {
            if (child instanceof JCheckBox || child instanceof JRadioButton) {
                child.repaint();
            }
            if (child instanceof Container nested) {
                repaintIconComponents(nested);
            }
        }
    }

    // ---------- 按钮 ----------

    public static VButton primary(String text) {
        return button(text, VButton.Variant.FILLED, VButton.Size.SMALL);
    }

    public static VButton outline(String text) {
        return button(text, VButton.Variant.OUTLINE, VButton.Size.SMALL);
    }

    public static VButton ghost(String text) {
        return button(text, VButton.Variant.GHOST, VButton.Size.SMALL);
    }

    public static VButton danger(String text) {
        return button(text, VButton.Variant.DESTRUCTIVE, VButton.Size.SMALL);
    }

    public static VButton button(String text, VButton.Variant variant, VButton.Size size) {
        return new VButton(text, variant, size);
    }

    // ---------- 输入控件 ----------

    public static JTextField input(String placeholder, int columns) {
        JTextField field = new JTextField(Math.max(1, columns));
        styleInput(field, placeholder);
        return field;
    }

    public static JPasswordField password(String placeholder) {
        JPasswordField field = new JPasswordField();
        field.setColumns(18);
        styleInput(field, placeholder);
        return field;
    }

    private static void styleInput(JTextField field, String placeholder) {
        field.putClientProperty("JTextField.placeholderText", placeholder);
        field.setFont(DesignFonts.of(DesignFonts.TextRole.BODY));
        Dimension preferred = field.getPreferredSize();
        field.setPreferredSize(new Dimension(preferred.width, DesignMetrics.INPUT_H));
    }

    public static JTextArea textArea(int rows) {
        JTextArea area = new JTextArea(Math.max(1, rows), 20);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(DesignFonts.of(DesignFonts.TextRole.BODY_SMALL));
        area.putClientProperty(com.campus.lowcarbon.gui.theme.ThemeAware.class,
                (com.campus.lowcarbon.gui.theme.ThemeAware) tokens -> applyTextAreaColors(area, tokens));
        applyTextAreaColors(area, DesignTokens.current());
        return area;
    }

    private static void applyTextAreaColors(JTextArea area, DesignTokens tokens) {
        area.setBackground(tokens.getSurface());
        area.setForeground(tokens.getTextPrimary());
        area.setCaretColor(tokens.getTextPrimary());
        area.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(tokens.getBorder(), 1),
                BorderFactory.createEmptyBorder(DesignMetrics.S8, DesignMetrics.S12,
                        DesignMetrics.S8, DesignMetrics.S12)));
    }

    /** 枚举/字符串数组下拉框，renderer 使用 labeler 得到中文标签。 */
    public static <E> JComboBox<E> enumCombo(E[] values, Function<E, String> labeler) {
        DefaultComboBoxModel<E> model = new DefaultComboBoxModel<>();
        if (values != null) {
            for (E value : values) {
                model.addElement(value);
            }
        }
        JComboBox<E> combo = new JComboBox<>(model);
        combo.setFont(DesignFonts.of(DesignFonts.TextRole.BODY_SMALL));
        Dimension size = combo.getPreferredSize();
        combo.setPreferredSize(new Dimension(size.width, DesignMetrics.INPUT_H));
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value != null) {
                    @SuppressWarnings("unchecked") E item = (E) value;
                    String text = labeler == null ? value.toString() : labeler.apply(item);
                    setText(text == null ? "" : text);
                }
                setFont(DesignFonts.of(DesignFonts.TextRole.BODY_SMALL));
                return this;
            }
        });
        return combo;
    }

    // ---------- 容器与排版 ----------

    public static JPanel card(int radius, DesignMetrics.Elevation elevation, int padding) {
        int corner = Math.max(0, radius);
        int pad = Math.max(0, padding);
        TokenPanel panel = new TokenPanel(DesignTokens::surface, corner, true);
        panel.setBorder(BorderFactory.createCompoundBorder(
                new ShadowBorder(elevation, corner * 2),
                BorderFactory.createEmptyBorder(pad, pad, pad, pad)));
        return panel;
    }

    public static JPanel elevatedCard() {
        return card(DesignMetrics.R_LARGE, DesignMetrics.Elevation.MEDIUM, DesignMetrics.PAD_MD);
    }

    public static JPanel toolbar(JComponent... children) {
        TokenPanel panel = new TokenPanel(DesignTokens::background, 0, false);
        panel.setLayout(new FlowLayout(FlowLayout.LEFT, DesignMetrics.S8, DesignMetrics.S8));
        if (children != null) {
            for (JComponent child : children) {
                if (child != null) {
                    panel.add(child);
                }
            }
        }
        return panel;
    }

    public static JPanel sectionTitle(String title, String subtitle) {
        TokenPanel panel = new TokenPanel(null, 0, false);
        panel.setLayout(new javax.swing.BoxLayout(panel, javax.swing.BoxLayout.Y_AXIS));
        JLabel titleLabel = tokenLabel(title, DesignFonts.TextRole.SUBHEAD, DesignTokens::textPrimary);
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(titleLabel);
        if (subtitle != null && !subtitle.isEmpty()) {
            JLabel sub = tokenLabel(subtitle, DesignFonts.TextRole.BODY_SMALL, DesignTokens::textSecondary);
            sub.setAlignmentX(Component.LEFT_ALIGNMENT);
            panel.add(Box.createVerticalStrut(DesignMetrics.S4));
            panel.add(sub);
        }
        return panel;
    }

    public static JLabel label(String text, DesignFonts.TextRole role) {
        return tokenLabel(text, role == null ? DesignFonts.TextRole.LABEL : role, DesignTokens::textPrimary);
    }

    public static JLabel caption(String text) {
        return tokenLabel(text, DesignFonts.TextRole.CAPTION, DesignTokens::textSecondary);
    }

    public static JLabel overline(String text) {
        return tokenLabel(text, DesignFonts.TextRole.OVERLINE, DesignTokens::textTertiary);
    }

    /** 紧迫感提示：放在主 CTA 附近的短说明。 */
    public static JLabel urgency(String text) {
        return tokenLabel(text, DesignFonts.TextRole.CAPTION, DesignTokens::warning);
    }

    public static JToggleButton filterChip(String text) {
        return new FilterChipButton(text);
    }

    public static JLabel statusChip(String text, DesignTokens.StatusTone tone) {
        DesignTokens.StatusTone actual = tone == null ? DesignTokens.StatusTone.NEUTRAL : tone;
        return new ChipLabel(text, () -> DesignTokens.statusBg(actual),
                () -> DesignTokens.statusFg(actual));
    }

    /**
     * GridBagLayout 表单行：每个 row 占用三个连续网格行（标签 / 输入 / 帮助文字），
     * 因此按 0、1、2… 递增传 row 即可；传入的 c 会在返回前恢复原值。
     */
    public static void addFormRow(JPanel panel, GridBagConstraints c, int row, String labelText,
                                  JComponent field, String helper) {
        if (!(panel.getLayout() instanceof GridBagLayout)) {
            panel.setLayout(new GridBagLayout());
        }
        GridBagConstraints saved = (GridBagConstraints) c.clone();
        int base = row * 3;
        boolean hasHelper = helper != null && !helper.isEmpty();
        c.gridx = 0;
        c.gridwidth = 1;
        c.gridheight = 1;
        c.weightx = 1.0;
        c.weighty = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.WEST;
        c.gridy = base;
        c.insets = new Insets(0, 0, DesignMetrics.S4, 0);
        panel.add(label(labelText, DesignFonts.TextRole.LABEL), c);
        c.gridy = base + 1;
        c.insets = new Insets(0, 0, hasHelper ? DesignMetrics.S4 : DesignMetrics.S8, 0);
        panel.add(field, c);
        if (hasHelper) {
            c.gridy = base + 2;
            c.insets = new Insets(0, 0, DesignMetrics.S8, 0);
            panel.add(caption(helper), c);
        }
        restore(saved, c);
    }

    private static void restore(GridBagConstraints from, GridBagConstraints to) {
        to.gridx = from.gridx;
        to.gridy = from.gridy;
        to.gridwidth = from.gridwidth;
        to.gridheight = from.gridheight;
        to.weightx = from.weightx;
        to.weighty = from.weighty;
        to.anchor = from.anchor;
        to.fill = from.fill;
        to.insets = from.insets;
        to.ipadx = from.ipadx;
        to.ipady = from.ipady;
    }

    // ---------- 对话框 ----------

    public static boolean confirm(Component parent, String title, String message) {
        return option(parent, message, title, JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE, YES_NO, YES_NO[1]) == 0;
    }

    public static boolean confirmDestructive(Component parent, String title, String message) {
        return option(parent, message, title, JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE, YES_NO, YES_NO[1]) == 0;
    }

    /** 返回用户输入的密码字符数组，取消或关闭返回 null；不会用明文输入框。 */
    public static char[] passwordDialog(Component parent, String title, String message) {
        JPanel panel = dialogPanel();
        JLabel messageLabel = tokenLabel(message, DesignFonts.TextRole.BODY, DesignTokens::textPrimary);
        messageLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPasswordField field = password("请输入密码");
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel hint = tokenLabel("密码以遮蔽方式输入，不会明文显示", DesignFonts.TextRole.CAPTION,
                DesignTokens::textSecondary);
        hint.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(messageLabel);
        panel.add(Box.createVerticalStrut(DesignMetrics.S8));
        panel.add(field);
        panel.add(Box.createVerticalStrut(DesignMetrics.S4));
        panel.add(hint);
        SwingUtilities.invokeLater(field::requestFocusInWindow);
        int result = option(parent, panel, title, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE, YES_NO, YES_NO[0]);
        return result == 0 ? field.getPassword() : null;
    }

    /** 可滚动的自动换行详情内容，可直接作为 JOptionPane 的 message。 */
    public static JComponent infoPanel(String... lines) {
        JPanel content = dialogPanel();
        if (lines != null) {
            for (String line : lines) {
                JLabel lineLabel = tokenLabel(VToolTip.wrapHtml(line, 380),
                        DesignFonts.TextRole.BODY_SMALL, DesignTokens::textPrimary);
                lineLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
                content.add(lineLabel);
                content.add(Box.createVerticalStrut(DesignMetrics.S8));
            }
        }
        JScrollPane scroll = new JScrollPane(content);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setPreferredSize(new Dimension(440, 280));
        scroll.getVerticalScrollBar().setUnitIncrement(DesignMetrics.S16);
        return scroll;
    }

    public static String showFormDialog(Component parent, String title, String labelText, String helper) {
        JTextField field = input("", 20);
        JPanel panel = dialogPanel();
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        addFormRow(form, new GridBagConstraints(), 0, labelText, field, helper);
        panel.add(form);
        SwingUtilities.invokeLater(field::requestFocusInWindow);
        int result = option(parent, panel, title, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE, YES_NO, YES_NO[0]);
        return result == 0 ? field.getText() : null;
    }

    /** 一个对话框内同时采集两个字段（如分类名与说明），取消返回 null。 */
    public static String[] showFormDialog(Component parent, String title, String label1,
                                          String helper1, String label2, String helper2) {
        JTextField field1 = input("", 20);
        JTextField field2 = input("", 20);
        JPanel panel = dialogPanel();
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        addFormRow(form, c, 0, label1, field1, helper1);
        addFormRow(form, c, 1, label2, field2, helper2);
        panel.add(form);
        SwingUtilities.invokeLater(field1::requestFocusInWindow);
        int result = option(parent, panel, title, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE, YES_NO, YES_NO[0]);
        return result == 0 ? new String[]{field1.getText(), field2.getText()} : null;
    }

    private static JPanel dialogPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new javax.swing.BoxLayout(panel, javax.swing.BoxLayout.Y_AXIS));
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(DesignMetrics.S8, DesignMetrics.S4,
                DesignMetrics.S8, DesignMetrics.S4));
        return panel;
    }

    private static int option(Component parent, Object message, String title, int optionType,
                              int messageType, Object[] options, Object initial) {
        return JOptionPane.showOptionDialog(parent, message, title, optionType, messageType,
                null, options, initial);
    }

    public static void windowDefaults(JFrame frame, int minW, int minH) {
        frame.setMinimumSize(new Dimension(minW, minH));
        Container content = frame.getContentPane();
        content.setBackground(DesignTokens.background());
        if (content instanceof JComponent pane) {
            // 借 UiTheme 的 ThemeAware 客户端属性机制刷新，避免为每个窗口注册常驻监听器。
            ThemeAware refresher = tokens -> content.setBackground(tokens.getBackground());
            pane.putClientProperty(ThemeAware.class, refresher);
        }
    }

    // ---------- 内部组件 ----------

    private static TokenLabel tokenLabel(String text, DesignFonts.TextRole role, Supplier<Color> foreground) {
        return new TokenLabel(text, role, foreground);
    }

    /** 语义色面板：fill 为 null 表示透明，radius 为圆角半径（而非 Swing 的 arc 直径）。 */
    private static final class TokenPanel extends JPanel implements ThemeAware {
        private final Supplier<Color> fill;
        private final int radius;
        private final boolean bordered;

        TokenPanel(Supplier<Color> fill, int radius, boolean bordered) {
            this.fill = fill;
            this.radius = radius;
            this.bordered = bordered;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                int arc = Math.min(radius * 2, Math.min(w, h));
                if (fill != null) {
                    g2.setColor(fill.get());
                    if (arc > 0) {
                        g2.fillRoundRect(0, 0, w, h, arc, arc);
                    } else {
                        g2.fillRect(0, 0, w, h);
                    }
                }
                if (bordered) {
                    g2.setColor(DesignTokens.borderStrong());
                    g2.setStroke(new BasicStroke(1f));
                    if (arc > 0) {
                        g2.drawRoundRect(0, 0, w - 1, h - 1, arc, arc);
                    } else {
                        g2.drawRect(0, 0, w - 1, h - 1);
                    }
                }
            } finally {
                g2.dispose();
            }
        }

        @Override
        public void onThemeChanged(DesignTokens tokens) {
            repaint();
        }
    }

    private static final class TokenLabel extends JLabel implements ThemeAware {
        private final Supplier<Color> foreground;

        TokenLabel(String text, DesignFonts.TextRole role, Supplier<Color> foreground) {
            super(text);
            this.foreground = foreground;
            setFont(DesignFonts.of(role));
        }

        @Override
        public Color getForeground() {
            // 构造期间 UI 也可能调用 getForeground()，此时 foreground 尚未赋值。
            return foreground == null ? super.getForeground() : foreground.get();
        }

        @Override
        public void onThemeChanged(DesignTokens tokens) {
            repaint();
        }
    }

    private static final class ChipLabel extends JLabel implements ThemeAware {
        private final Supplier<Color> fill;
        private final Supplier<Color> foreground;

        ChipLabel(String text, Supplier<Color> fill, Supplier<Color> foreground) {
            super(text);
            this.fill = fill;
            this.foreground = foreground;
            setOpaque(false);
            setHorizontalAlignment(CENTER);
            setFont(DesignFonts.of(DesignFonts.TextRole.CAPTION));
            setBorder(BorderFactory.createEmptyBorder(DesignMetrics.S4, DesignMetrics.S12,
                    DesignMetrics.S4, DesignMetrics.S12));
        }

        @Override
        public Color getForeground() {
            return foreground == null ? super.getForeground() : foreground.get();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                int arc = Math.min(w, h);
                g2.setColor(fill.get());
                g2.fillRoundRect(0, 0, w, h, arc, arc);
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }

        @Override
        public void onThemeChanged(DesignTokens tokens) {
            repaint();
        }
    }

    private static final class FilterChipButton extends JToggleButton implements ThemeAware {
        private static final float BORDER_WIDTH = 1.5f;

        FilterChipButton(String text) {
            super(text);
            setFont(DesignFonts.of(DesignFonts.TextRole.BODY_SMALL));
            setMargin(new Insets(0, 14, 0, 14));
            setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        }

        @Override
        public void updateUI() {
            super.updateUI();
            setFont(DesignFonts.of(DesignFonts.TextRole.BODY_SMALL));
            setContentAreaFilled(false);
            setOpaque(false);
            setBorderPainted(false);
            setFocusPainted(true);
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension size = super.getPreferredSize();
            if (size != null) {
                size.height = Math.max(size.height, DesignMetrics.CHIP_H);
            }
            return size;
        }

        @Override
        public VToolTip createToolTip() {
            VToolTip tip = new VToolTip();
            tip.setComponent(this);
            return tip;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                int arc = Math.min(w, h);
                float alpha = isEnabled() ? 1f : 0.4f;
                boolean selected = getModel().isSelected();
                boolean hover = isEnabled() && getModel().isRollover();
                Color background = selected ? DesignTokens.primary()
                        : hover ? DesignTokens.surfaceHover() : null;
                Color outline = selected ? DesignTokens.primary() : DesignTokens.border();
                Color foreground = selected ? DesignTokens.onPrimary() : DesignTokens.textSecondary();
                if (background != null) {
                    g2.setColor(DesignTokens.withAlpha(background, alpha));
                    g2.fillRoundRect(0, 0, w, h, arc, arc);
                }
                g2.setColor(DesignTokens.withAlpha(outline, alpha));
                g2.setStroke(new BasicStroke(BORDER_WIDTH));
                g2.drawRoundRect(1, 1, Math.max(0, w - 3), Math.max(0, h - 3), arc, arc);
                if (isFocusOwner() && isFocusPainted()) {
                    g2.setColor(DesignTokens.withAlpha(DesignTokens.primary(), 0.15f));
                    g2.setStroke(new BasicStroke(3f));
                    g2.drawRoundRect(2, 2, Math.max(0, w - 5), Math.max(0, h - 5), arc, arc);
                }
                if (!foreground.equals(getForeground())) {
                    setForeground(foreground);
                }
                g2.setColor(DesignTokens.withAlpha(foreground, alpha));
                DesignFonts.drawStringCentered(g2, getText(), w / 2f, h / 2f,
                        DesignFonts.TextRole.LABEL);
            } finally {
                g2.dispose();
            }
        }

        @Override
        public void onThemeChanged(DesignTokens tokens) {
            setFont(DesignFonts.of(DesignFonts.TextRole.BODY_SMALL));
            repaint();
        }
    }
}
