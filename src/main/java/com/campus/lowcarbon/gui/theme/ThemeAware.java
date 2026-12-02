package com.campus.lowcarbon.gui.theme;

/** 主题切换时由 UiTheme 递归通知的组件接口。 */
public interface ThemeAware {
    void onThemeChanged(DesignTokens tokens);
}
