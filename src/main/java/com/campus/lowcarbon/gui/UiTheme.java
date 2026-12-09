package com.campus.lowcarbon.gui;

import com.campus.lowcarbon.gui.theme.DesignFonts;
import com.campus.lowcarbon.gui.theme.DesignMetrics;
import com.campus.lowcarbon.gui.theme.DesignTokens;
import com.campus.lowcarbon.gui.theme.ThemeAware;
import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.JComponent;
import javax.swing.SwingUtilities;
import javax.swing.ToolTipManager;
import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Font;
import java.awt.Window;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

/**
 * 主题门面：安装 FlatLaf、注册字体、广播式亮/暗切换与偏好持久化。
 *
 * <p>所有颜色从 {@link DesignTokens} 动态读取；自定义绘制组件实现 {@link ThemeAware} 或
 * 在 paintComponent 中重新取色，因此切换主题不会留下过期颜色。
 */
public final class UiTheme {

    private static final String PREF_DARK = "darkMode";
    private static final List<Consumer<DesignTokens>> LISTENERS = new CopyOnWriteArrayList<>();

    private static boolean dark;
    private static boolean initialized;

    private UiTheme() {
    }

    public static void init() {
        DesignFonts.init();
        dark = preferences().getBoolean(PREF_DARK, false);
        initialized = true;
        apply();
    }

    public static boolean isDark() {
        return dark;
    }

    public static DesignTokens tokens() {
        return DesignTokens.current();
    }

    public static void toggle() {
        setDark(!dark);
    }

    /** 切换主题并刷新所有窗口；可从任意线程调用。 */
    public static void setDark(boolean darkMode) {
        if (initialized && dark == darkMode) {
            return;
        }
        dark = darkMode;
        try {
            preferences().putBoolean(PREF_DARK, darkMode);
            preferences().flush();
        } catch (SecurityException | BackingStoreException e) {
            // 偏好存储不可用时仅影响持久化
        }
        if (SwingUtilities.isEventDispatchThread()) {
            apply();
        } else {
            SwingUtilities.invokeLater(UiTheme::apply);
        }
    }

    public static void addThemeListener(Consumer<DesignTokens> listener) {
        if (listener != null) {
            LISTENERS.add(listener);
        }
    }

    public static void removeThemeListener(Consumer<DesignTokens> listener) {
        LISTENERS.remove(listener);
    }

    private static Preferences preferences() {
        return Preferences.userNodeForPackage(UiTheme.class);
    }

    private static void apply() {
        if (dark) {
            FlatDarkLaf.setup();
        } else {
            FlatLightLaf.setup();
        }
        installDefaults();
        refreshWindows();
        for (Consumer<DesignTokens> listener : LISTENERS) {
            listener.accept(tokens());
        }
    }

    private static void installDefaults() {
        put("Component.accentColor", DesignTokens.primary());
        put("Component.focusColor", DesignTokens.focus());
        put("Component.focusWidth", 3);
        // FlatLaf 的 arc 是 Java2D 圆角直径，DESIGN.md 的 12px 圆角半径对应 arc=24
        int radius = DesignMetrics.R_MEDIUM;
        put("Component.arc", radius * 2);
        put("Button.arc", radius * 2);
        put("TextField.arc", radius * 2);
        put("TextComponent.arc", radius * 2);
        put("ComboBox.arc", radius * 2);
        put("Component.borderWidth", 2);
        put("Component.borderColor", DesignTokens.mix(DesignTokens.border(), DesignTokens.surface(), 0.3f));
        put("Component.disabledBorderColor", DesignTokens.borderStrong());
        put("TextField.placeholderForeground", DesignTokens.textTertiary());
        put("Button.background", DesignTokens.surface());
        put("Button.foreground", DesignTokens.textPrimary());
        put("Button.disabledText", DesignTokens.disabled());
        put("Button.hoverBackground", DesignTokens.surfaceHover());
        put("Button.pressedBackground", DesignTokens.surfaceAlt());
        put("Button.focusedBackground", DesignTokens.surfaceHover());
        put("Table.background", DesignTokens.surface());
        put("Table.rowHeight", DesignMetrics.TABLE_ROW_H);
        put("Table.selectionBackground", DesignTokens.selection());
        put("Table.selectionForeground", DesignTokens.textPrimary());
        put("Table.alternateRowColor", DesignTokens.tableAlternate());
        put("Table.gridColor", DesignTokens.divider());
        put("TableHeader.background", DesignTokens.surfaceAlt());
        put("TableHeader.foreground", DesignTokens.textSecondary());
        put("ToolTip.background", DesignTokens.tooltipBg());
        put("ToolTip.foreground", DesignTokens.tooltipFg());
        put("Popup.dropShadowEnabled", true);
        put("ScrollBar.track", DesignTokens.background());
        put("TabbedPane.selectedBackground", DesignTokens.surface());
        put("TabbedPane.underlineColor", DesignTokens.primary());
        put("TabbedPane.hoverColor", DesignTokens.surfaceHover());
        put("TabbedPane.focusColor", DesignTokens.focusRing());
        put("TabbedPane.tabHeight", DesignMetrics.TABLE_ROW_H);
        put("MenuBar.background", DesignTokens.surface());
        put("MenuItem.selectionBackground", DesignTokens.selection());
        put("TitlePane.background", DesignTokens.surface());
        put("TitlePane.foreground", DesignTokens.textPrimary());
        put("defaultFont", DesignFonts.of(DesignFonts.TextRole.BODY_SMALL));
        installFont("Label.font", DesignFonts.TextRole.BODY_SMALL);
        installFont("Button.font", DesignFonts.TextRole.BUTTON);
        installFont("TextField.font", DesignFonts.TextRole.BODY);
        installFont("PasswordField.font", DesignFonts.TextRole.BODY);
        installFont("FormattedTextField.font", DesignFonts.TextRole.BODY);
        installFont("TextArea.font", DesignFonts.TextRole.BODY);
        installFont("ComboBox.font", DesignFonts.TextRole.BODY_SMALL);
        installFont("Table.font", DesignFonts.TextRole.BODY_SMALL);
        installFont("TableHeader.font", DesignFonts.TextRole.OVERLINE);
        installFont("MenuBar.font", DesignFonts.TextRole.BODY_SMALL);
        installFont("Menu.font", DesignFonts.TextRole.BODY_SMALL);
        installFont("MenuItem.font", DesignFonts.TextRole.BODY_SMALL);
        installFont("List.font", DesignFonts.TextRole.BODY_SMALL);
        installFont("TabbedPane.font", DesignFonts.TextRole.BODY_SMALL);
        installFont("CheckBox.font", DesignFonts.TextRole.BODY_SMALL);
        installFont("RadioButton.font", DesignFonts.TextRole.BODY_SMALL);
        installFont("ToolTip.font", DesignFonts.TextRole.CAPTION);
        installFont("OptionPane.messageFont", DesignFonts.TextRole.BODY);
        installFont("OptionPane.buttonFont", DesignFonts.TextRole.BUTTON);
        installFont("TitledBorder.font", DesignFonts.TextRole.LABEL);
        ToolTipManager.sharedInstance().setInitialDelay(DesignMetrics.TOOLTIP_DELAY);
        ToolTipManager.sharedInstance().setDismissDelay(6000);
    }

    private static void installFont(String key, DesignFonts.TextRole role) {
        put(key, DesignFonts.of(role));
    }

    private static void put(String key, Object value) {
        if (value instanceof Font || value instanceof Color || value instanceof Integer || value instanceof Boolean) {
            UIManager.put(key, value);
        }
    }

    /** 刷新所有已存在的窗口与对话框，并递归通知 ThemeAware 组件。 */
    private static void refreshWindows() {
        Window[] windows = Window.getWindows();
        for (Window window : windows) {
            try {
                SwingUtilities.updateComponentTreeUI(window);
                notifyThemeAware(window);
                window.repaint();
            } catch (RuntimeException e) {
                // 单个窗口刷新失败不影响其它窗口
            }
        }
    }

    private static void notifyThemeAware(Container container) {
        if (container instanceof ThemeAware aware) {
            aware.onThemeChanged(tokens());
        }
        if (container instanceof JComponent component
                && component.getClientProperty(ThemeAware.class) instanceof ThemeAware aware) {
            aware.onThemeChanged(tokens());
        }
        for (Component child : container.getComponents()) {
            if (child instanceof Container c) {
                notifyThemeAware(c);
            } else if (child instanceof ThemeAware aware) {
                aware.onThemeChanged(tokens());
            }
        }
    }
}
