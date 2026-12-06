package com.campus.lowcarbon.gui.ui;

import com.campus.lowcarbon.gui.theme.DesignTokens;
import com.campus.lowcarbon.gui.theme.ThemeAware;

import javax.swing.JPanel;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;

/**
 * 顶部横幅渐变面板：主色 → 主色按下态的竖向渐变。
 * 颜色在绘制时从 {@link DesignTokens} 读取，主题切换立即生效。
 */
public class GradientPanel extends JPanel implements ThemeAware {

    public GradientPanel() {
        setOpaque(false);
    }

    @Override
    public void onThemeChanged(DesignTokens tokens) {
        repaint();
    }

    @Override
    public void updateUI() {
        super.updateUI();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            int h = Math.max(1, getHeight());
            g2.setPaint(new GradientPaint(0, 0, DesignTokens.primary(), 0, h,
                    DesignTokens.primaryActive()));
            g2.fillRect(0, 0, getWidth(), getHeight());
        } finally {
            g2.dispose();
        }
    }
}
