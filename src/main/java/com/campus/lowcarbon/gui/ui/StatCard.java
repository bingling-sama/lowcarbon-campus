package com.campus.lowcarbon.gui.ui;

import com.campus.lowcarbon.gui.theme.DesignFonts;
import com.campus.lowcarbon.gui.theme.DesignMetrics;
import com.campus.lowcarbon.gui.theme.DesignTokens;
import com.campus.lowcarbon.gui.theme.ThemeAware;

import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;

/**
 * 统计卡片：标题（LABEL）、数值（SUBHEAD，用语义强调色）、单位（CAPTION）。
 *  MEDIUM 阴影 / R_LARGE 圆角，颜色由 {@link DesignTokens} 在主题切换时刷新。
 *
 * <p>强调色使用 {@link DesignTokens.StatusTone} 角色，实际颜色始终来自当前色板。
 */
public class StatCard extends VCard implements ThemeAware {

    private final JLabel titleLabel = new JLabel();
    private final JLabel valueLabel = new JLabel();
    private final JLabel unitLabel = new JLabel();
    private DesignTokens.StatusTone accentRole = DesignTokens.StatusTone.SUCCESS;

    public StatCard(String title, String value, String unit, DesignTokens.StatusTone accentRole) {
        super(DesignMetrics.R_LARGE, DesignMetrics.Elevation.MEDIUM, DesignMetrics.PAD_MD);
        setLayout(new BorderLayout(0, DesignMetrics.S8));
        this.accentRole = accentRole == null ? DesignTokens.StatusTone.NEUTRAL : accentRole;

        titleLabel.setText(title);
        titleLabel.setFont(DesignFonts.of(DesignFonts.TextRole.LABEL));
        valueLabel.setText(value);
        valueLabel.setFont(DesignFonts.of(DesignFonts.TextRole.SUBHEAD));
        unitLabel.setText(unit);
        unitLabel.setFont(DesignFonts.of(DesignFonts.TextRole.CAPTION));

        JPanel valuePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, DesignMetrics.S4, 0));
        valuePanel.setOpaque(false);
        valuePanel.add(valueLabel);
        valuePanel.add(unitLabel);

        add(titleLabel, BorderLayout.NORTH);
        add(valuePanel, BorderLayout.CENTER);
        applyColors(DesignTokens.current());
    }

    public void setValue(String value) {
        valueLabel.setText(value);
        repaint();
    }

    public void setUnit(String unit) {
        unitLabel.setText(unit);
        repaint();
    }

    public DesignTokens.StatusTone getAccentRole() {
        return accentRole;
    }

    public void setAccentRole(DesignTokens.StatusTone role) {
        this.accentRole = role == null ? DesignTokens.StatusTone.NEUTRAL : role;
        applyColors(DesignTokens.current());
    }

    @Override
    public void onThemeChanged(DesignTokens tokens) {
        super.onThemeChanged(tokens);
        applyColors(tokens);
    }

    @Override
    public void updateUI() {
        super.updateUI();
        if (valueLabel != null) {
            applyColors(DesignTokens.current());
        }
    }

    private void applyColors(DesignTokens tokens) {
        DesignTokens palette = tokens == null ? DesignTokens.current() : tokens;
        titleLabel.setForeground(palette.getTextSecondary());
        valueLabel.setForeground(palette.getStatusFg(accentRole));
        unitLabel.setForeground(palette.getTextSecondary());
        repaint();
    }

}
