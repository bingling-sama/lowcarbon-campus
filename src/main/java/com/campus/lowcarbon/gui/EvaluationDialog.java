package com.campus.lowcarbon.gui;

import com.campus.lowcarbon.gui.theme.DesignMetrics;
import com.campus.lowcarbon.gui.theme.DesignTokens;
import com.campus.lowcarbon.gui.theme.ThemeAware;
import com.campus.lowcarbon.gui.ui.FormBuilder;
import com.campus.lowcarbon.gui.ui.UiComponents;
import com.campus.lowcarbon.gui.ui.UiFormat;
import com.campus.lowcarbon.gui.ui.UiKeys;
import com.campus.lowcarbon.gui.ui.VCard;
import com.campus.lowcarbon.gui.ui.VButton;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.KeyEvent;

/**
 * 评价弹窗：选择评分（1-5）并填写评语，只采集输入，不调用任何 service。
 *
 * <p>评分以 {@link UiFormat#stars(int)} 的星形文案展示、值仍为 Integer；评语长度在本弹窗内
 * 校验通过后才关闭，失败时保留已输入内容与内联错误。
 */
public final class EvaluationDialog extends JDialog {

    private static final Integer[] SCORES = {5, 4, 3, 2, 1};
    private static final int COMMENT_LIMIT = 200;
    private static final Dimension MIN_SIZE = new Dimension(440, 360);

    private final JComboBox<Integer> scoreBox = UiComponents.enumCombo(SCORES, UiFormat::stars);
    private final JTextArea commentArea = UiComponents.textArea(4);
    private final FormBuilder form = new FormBuilder();
    private final JLabel counter = UiComponents.caption("0 / " + COMMENT_LIMIT);
    private final String targetName;

    private boolean confirmed;

    public EvaluationDialog(JFrame owner, String targetName) {
        super(owner, "评价 - " + targetName, true);
        setModal(true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        this.targetName = targetName == null || targetName.isBlank() ? "该用户" : targetName;
        // 默认 5 星，但不给最高分任何额外视觉强调，所有选项使用同一下拉框样式
        scoreBox.setSelectedItem(SCORES[0]);

        form.row("评分", scoreBox, "1-5 星，默认 5 星；请按实际体验调整")
                .row("评语", commentArea, "选填，≤" + COMMENT_LIMIT + " 个字符");
        form.rule(commentArea,
                text -> (text == null ? "" : text.trim()).length() <= COMMENT_LIMIT,
                "评语不能超过 " + COMMENT_LIMIT + " 个字符");
        commentArea.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                updateCounter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                updateCounter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                updateCounter();
            }
        });
        updateCounter();

        UiKeys.describe(scoreBox, "评分下拉框，1 至 5 星以实心与空心星显示，默认 5 星");
        UiKeys.describe(commentArea, "评语文本框，选填，不超过 200 个字符，下方显示字数");
        UiKeys.describe(counter, "当前评语字数与 200 字上限");
        scoreBox.getAccessibleContext().setAccessibleName("评分");
        commentArea.getAccessibleContext().setAccessibleName("评语");
        scoreBox.setToolTipText("1-5 星，默认 5 星，可自由调整");
        commentArea.setToolTipText("评语不超过 200 个字符");

        VButton submitButton = UiComponents.primary("提交评价");
        VButton cancelButton = UiComponents.ghost("取消");
        submitButton.addActionListener(e -> submit());
        cancelButton.addActionListener(e -> requestClose());
        submitButton.setToolTipText("校验评语后提交（Enter）");
        cancelButton.setToolTipText("放弃评价并关闭（Esc）");
        UiKeys.mnemonic(submitButton, KeyEvent.VK_S, "提交评价");
        UiKeys.mnemonic(cancelButton, KeyEvent.VK_C, "取消评价");
        UiKeys.describe(submitButton, "先内联校验评语长度，通过后提交评分与评语");
        UiKeys.describe(cancelButton, "放弃评分与评语并关闭弹窗");

        VCard card = new VCard(DesignMetrics.R_XL, DesignMetrics.Elevation.OVERLAY,
                DesignMetrics.PAD_LG);
        card.setLayout(new BorderLayout(0, DesignMetrics.S16));
        card.add(UiComponents.sectionTitle("评价 " + this.targetName,
                "选择评分并填写评语，提交后计入对方信用分"), BorderLayout.NORTH);
        card.add(form.panel(), BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, DesignMetrics.S8, 0));
        buttons.setOpaque(false);
        buttons.add(cancelButton);
        buttons.add(submitButton);
        JPanel footer = new JPanel(new BorderLayout(0, DesignMetrics.S8));
        footer.setOpaque(false);
        footer.add(counter, BorderLayout.WEST);
        footer.add(buttons, BorderLayout.EAST);
        card.add(footer, BorderLayout.SOUTH);

        // JDialog 不能用 windowDefaults(JFrame)，直接给内容面板取 token 色并挂主题刷新器
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(DesignTokens.background());
        root.putClientProperty(ThemeAware.class,
                (ThemeAware) tokens -> root.setBackground(tokens.getBackground()));
        root.setBorder(BorderFactory.createEmptyBorder(DesignMetrics.S24, DesignMetrics.S24,
                DesignMetrics.S24, DesignMetrics.S24));
        root.add(card, BorderLayout.CENTER);
        setContentPane(root);

        getRootPane().setDefaultButton(submitButton);
        UiKeys.escape(this, this::requestClose);
        setMinimumSize(MIN_SIZE);
        pack();
        setSize(Math.max(getWidth(), MIN_SIZE.width), Math.max(getHeight(), MIN_SIZE.height));
        setLocationRelativeTo(owner);
    }

    private void updateCounter() {
        counter.setText(commentArea.getText().trim().length() + " / " + COMMENT_LIMIT);
    }

    /** 评语长度校验失败时弹窗保持打开、内容不丢失。 */
    private void submit() {
        if (!form.validateAll()) {
            return;
        }
        if (getComment().length() > COMMENT_LIMIT) {
            form.validateAll();
            return;
        }
        confirmed = true;
        dispose();
    }

    private void requestClose() {
        dispose();
    }

    private boolean hasUnsavedChanges() {
        return scoreBox.getSelectedIndex() != 0 || !commentArea.getText().isEmpty();
    }

    @Override
    public void dispose() {
        if (!confirmed && hasUnsavedChanges()
                && !UiComponents.confirm(this, "放弃评价",
                "对「" + targetName + "」的评分与评语尚未提交，关闭后这些内容将丢失。确定关闭吗？")) {
            return;
        }
        super.dispose();
    }

    public boolean isConfirmed() {
        return confirmed;
    }

    public int getScore() {
        return scoreBox.getSelectedItem() instanceof Integer score ? score : SCORES[0];
    }

    public String getComment() {
        return commentArea.getText().trim();
    }
}
