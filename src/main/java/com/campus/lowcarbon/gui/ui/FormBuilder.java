package com.campus.lowcarbon.gui.ui;

import com.campus.lowcarbon.exception.ServiceException;
import com.campus.lowcarbon.gui.theme.DesignFonts;
import com.campus.lowcarbon.gui.theme.DesignMetrics;
import com.campus.lowcarbon.gui.theme.DesignTokens;
import com.campus.lowcarbon.gui.theme.ThemeAware;
import com.formdev.flatlaf.FlatClientProperties;

import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.JTextComponent;
import java.awt.Color;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * GridBagLayout 表单构建器：标签在上、输入居中、帮助文字在下。
 *
 * <p>校验按需执行（validateAll），也支持用户输入时立即清除该字段的错误；
 * 字段错误只使用 FlatLaf 的 error outline 与帮助文字着色，不弹模态错误框。
 * 若校验谓词直接调用 {@code ValidationUtils} 并抛出 {@link ServiceException}，
 * 异常消息会作为帮助文字显示。
 */
public final class FormBuilder {

    private record Rule(JComponent field, Predicate<String> predicate, String errorMessage) {
    }

    private final JPanel panel = new JPanel(new GridBagLayout());
    private final Map<JComponent, HelperLabel> helpers = new LinkedHashMap<>();
    private final List<Rule> rules = new ArrayList<>();
    private int nextRow;

    public FormBuilder() {
        panel.setOpaque(false);
    }

    /** 一行占三个网格行（标签 / 字段 / 帮助文字），可连续调用。 */
    public FormBuilder row(String labelText, JComponent field, String helper) {
        int base = nextRow++ * 3;
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridwidth = 1;
        c.weightx = 1.0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.WEST;
        c.gridy = base;
        c.insets = new Insets(0, 0, DesignMetrics.S4, 0);
        panel.add(UiComponents.label(labelText, DesignFonts.TextRole.LABEL), c);
        c.gridy = base + 1;
        c.insets = new Insets(0, 0, DesignMetrics.S4, 0);
        panel.add(field, c);
        c.gridy = base + 2;
        c.insets = new Insets(0, 0, DesignMetrics.S8, 0);
        HelperLabel helperLabel = new HelperLabel(helper == null ? "" : helper);
        panel.add(helperLabel, c);
        helpers.put(field, helperLabel);
        panel.revalidate();
        return this;
    }

    public FormBuilder rule(JTextComponent field, Predicate<String> predicate, String errorMessage) {
        return rule((JComponent) field, predicate, errorMessage);
    }

    /** 同时支持 JTextField、JPasswordField 以及 JComboBox 等可读文本的字段。 */
    public FormBuilder rule(JComponent field, Predicate<String> predicate, String errorMessage) {
        if (field != null && predicate != null) {
            rules.add(new Rule(field, predicate, errorMessage));
            if (field instanceof JTextComponent text) {
                text.getDocument().addDocumentListener(new DocumentListener() {
                    @Override
                    public void insertUpdate(DocumentEvent e) {
                        clearError(field);
                    }

                    @Override
                    public void removeUpdate(DocumentEvent e) {
                        clearError(field);
                    }

                    @Override
                    public void changedUpdate(DocumentEvent e) {
                        clearError(field);
                    }
                });
            }
        }
        return this;
    }

    /** 校验全部规则，聚焦首个非法字段；有错误时返回 false。 */
    public boolean validateAll() {
        boolean valid = true;
        JComponent firstInvalid = null;
        for (Rule rule : rules) {
            boolean ok;
            String message = rule.errorMessage();
            try {
                ok = rule.predicate().test(textOf(rule.field()));
            } catch (ServiceException e) {
                ok = false;
                if (e.getMessage() != null && !e.getMessage().isBlank()) {
                    message = e.getMessage();
                }
            } catch (RuntimeException e) {
                ok = false;
            }
            if (ok) {
                clearError(rule.field());
            } else {
                markError(rule.field(), message);
                valid = false;
                if (firstInvalid == null) {
                    firstInvalid = rule.field();
                }
            }
        }
        if (firstInvalid != null) {
            firstInvalid.requestFocusInWindow();
        }
        return valid;
    }

    public void clearErrors() {
        for (JComponent field : helpers.keySet()) {
            clearError(field);
        }
    }

    public JPanel panel() {
        return panel;
    }

    private void markError(JComponent field, String message) {
        field.putClientProperty(FlatClientProperties.OUTLINE, FlatClientProperties.OUTLINE_ERROR);
        field.repaint();
        HelperLabel helper = helpers.get(field);
        if (helper != null) {
            helper.setError(true);
            helper.setText(message == null ? "" : message);
        }
    }

    private void clearError(JComponent field) {
        if (field.getClientProperty(FlatClientProperties.OUTLINE) != null) {
            field.putClientProperty(FlatClientProperties.OUTLINE, null);
            field.repaint();
        }
        HelperLabel helper = helpers.get(field);
        if (helper != null) {
            helper.restore();
        }
    }

    private static String textOf(JComponent field) {
        if (field instanceof JPasswordField password) {
            return new String(password.getPassword());
        }
        if (field instanceof JTextComponent text) {
            return text.getText();
        }
        if (field instanceof JComboBox<?> combo) {
            Object value = combo.getSelectedItem();
            return value == null ? "" : value.toString();
        }
        return "";
    }

    private static final class HelperLabel extends JLabel implements ThemeAware {
        private final String original;
        private boolean error;

        HelperLabel(String text) {
            super(text);
            this.original = text;
            setFont(DesignFonts.of(DesignFonts.TextRole.CAPTION));
        }

        @Override
        public Color getForeground() {
            return error ? DesignTokens.errorText() : DesignTokens.textSecondary();
        }

        void setError(boolean error) {
            this.error = error;
            repaint();
        }

        void restore() {
            error = false;
            if (!original.equals(getText())) {
                setText(original);
            }
            repaint();
        }

        @Override
        public void onThemeChanged(DesignTokens tokens) {
            repaint();
        }
    }
}
