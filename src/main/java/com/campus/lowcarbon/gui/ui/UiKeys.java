package com.campus.lowcarbon.gui.ui;

import javax.swing.AbstractAction;
import javax.swing.AbstractButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JRootPane;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;

/** 键盘快捷键、记忆键与无障碍描述工具。 */
public final class UiKeys {

    private UiKeys() {
    }

    /** 在 root 所属根面板注册 WHEN_IN_FOCUSED_WINDOW 快捷键。 */
    public static void shortcut(JComponent root, KeyStroke keyStroke, String actionName, Runnable action) {
        if (root == null || keyStroke == null || actionName == null || action == null) {
            return;
        }
        JRootPane pane = root instanceof JRootPane rootPane ? rootPane : root.getRootPane();
        if (pane == null) {
            pane = SwingUtilities.getRootPane(root);
        }
        if (pane == null) {
            return;
        }
        pane.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(keyStroke, actionName);
        pane.getActionMap().put(actionName, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                action.run();
            }
        });
    }

    /** Escape 键：对话框内任意位置可触发传入动作（通常为 dispose）。 */
    public static void escape(JDialog dialog, Runnable action) {
        if (dialog == null) {
            return;
        }
        Runnable runnable = action == null ? (Runnable) dialog::dispose : action;
        shortcut(dialog.getRootPane(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                "uiKeys.escape", runnable);
    }

    public static void mnemonic(AbstractButton button, int key, String accessibleName) {
        if (button == null) {
            return;
        }
        button.setMnemonic(key);
        String text = button.getText();
        if (text != null) {
            int index = text.indexOf((char) Character.toUpperCase(key));
            if (index < 0) {
                index = text.indexOf((char) Character.toLowerCase(key));
            }
            if (index >= 0) {
                try {
                    button.setDisplayedMnemonicIndex(index);
                } catch (IllegalArgumentException ignored) {
                    // 文本与记忆键不匹配时忽略下划线提示
                }
            }
        }
        if (accessibleName != null) {
            button.getAccessibleContext().setAccessibleName(accessibleName);
        }
    }

    public static void describe(JComponent component, String accessibleDescription) {
        if (component != null && accessibleDescription != null) {
            component.getAccessibleContext().setAccessibleDescription(accessibleDescription);
        }
    }
}
