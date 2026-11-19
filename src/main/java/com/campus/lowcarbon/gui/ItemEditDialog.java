package com.campus.lowcarbon.gui;

import com.campus.lowcarbon.gui.theme.DesignMetrics;
import com.campus.lowcarbon.gui.theme.DesignTokens;
import com.campus.lowcarbon.gui.theme.ThemeAware;
import com.campus.lowcarbon.gui.ui.FormBuilder;
import com.campus.lowcarbon.gui.ui.UiComponents;
import com.campus.lowcarbon.gui.ui.UiKeys;
import com.campus.lowcarbon.gui.ui.VCard;
import com.campus.lowcarbon.gui.ui.VButton;
import com.campus.lowcarbon.model.Item;
import com.campus.lowcarbon.model.ItemCategory;
import com.campus.lowcarbon.util.ValidationUtils;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.KeyEvent;

/**
 * 编辑物品弹窗：只采集输入，校验在本弹窗内完成，不调用任何 service。
 *
 * <p>价格通过 {@link FormBuilder} 内联规则与 {@link ValidationUtils} 校验后才缓存，
 * 因此 {@link #getPrice()} 不会抛异常，且校验失败时不关闭弹窗、不丢失已填内容。
 */
public final class ItemEditDialog extends JDialog {

    private static final Dimension MIN_SIZE = new Dimension(480, 560);

    private final JTextField nameField = UiComponents.input("请输入物品名称", 20);
    private final JComboBox<ItemCategory> categoryBox =
            UiComponents.enumCombo(ItemCategory.values(), ItemCategory::getLabel);
    private final JTextArea descArea = UiComponents.textArea(4);
    private final JTextField priceField = UiComponents.input("例如 12.50", 12);
    private final JTextField tagsField = UiComponents.input("教材, 九成新", 20);
    private final FormBuilder form = new FormBuilder();

    private final String targetName;
    private final String initialName;
    private final Object initialCategory;
    private final String initialDescription;
    private final String initialPrice;
    private final String initialTags;

    private boolean confirmed;
    private double price;

    public ItemEditDialog(JFrame owner, Item item) {
        super(owner, "修改物品", true);
        setModal(true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        // 与旧实现一致地预填（textArea 已由工厂设置自动换行）
        nameField.setText(item.getName());
        categoryBox.setSelectedItem(item.getCategory());
        descArea.setText(item.getDescription());
        priceField.setText(String.valueOf(item.getPrice()));
        tagsField.setText(item.getTags());
        price = item.getPrice();

        targetName = item.getName() == null || item.getName().isBlank() ? "该物品" : item.getName();
        initialName = nameField.getText();
        initialCategory = categoryBox.getSelectedItem();
        initialDescription = descArea.getText();
        initialPrice = priceField.getText();
        initialTags = tagsField.getText();

        form.row("物品名称", nameField, "必填，≤50 个字符")
                .row("分类", categoryBox, "请选择物品分类，以中文名称显示")
                .row("描述", descArea, "选填，≤500 个字符")
                .row("价格", priceField, "≥0 且为数字，留空按 0 处理")
                .row("标签", tagsField, "多个标签用英文逗号分隔");
        form.rule(nameField, text -> {
            ValidationUtils.validateItemName(text);
            return true;
        }, "物品名称须为 1-50 个字符");
        form.rule(descArea, text -> {
            ValidationUtils.validateDescription(text);
            return true;
        }, "描述不能超过 500 个字符");
        form.rule(priceField, this::validPriceText, "价格必须为不小于 0 的数字");

        UiKeys.describe(nameField, "物品名称，必填，不超过 50 个字符");
        UiKeys.describe(categoryBox, "物品分类下拉框，显示中文分类名");
        UiKeys.describe(descArea, "物品描述，选填，不超过 500 个字符");
        UiKeys.describe(priceField, "物品价格，≥0 且为数字，留空按 0 处理");
        UiKeys.describe(tagsField, "物品标签，多个标签用英文逗号分隔");
        nameField.getAccessibleContext().setAccessibleName("物品名称");
        categoryBox.getAccessibleContext().setAccessibleName("物品分类");
        descArea.getAccessibleContext().setAccessibleName("物品描述");
        priceField.getAccessibleContext().setAccessibleName("物品价格");
        tagsField.getAccessibleContext().setAccessibleName("物品标签");
        categoryBox.setToolTipText("以中文显示物品分类");
        priceField.setToolTipText("价格 ≥0 且为数字，可留空（按 0 处理）");
        tagsField.setToolTipText("多个标签请用英文逗号分隔");

        VButton saveButton = UiComponents.primary("保存修改");
        VButton cancelButton = UiComponents.ghost("取消");
        saveButton.addActionListener(e -> confirmInput());
        cancelButton.addActionListener(e -> requestClose());
        saveButton.setToolTipText("校验表单并保存（Enter）");
        cancelButton.setToolTipText("放弃修改并关闭（Esc）");
        UiKeys.mnemonic(saveButton, KeyEvent.VK_S, "保存修改");
        UiKeys.mnemonic(cancelButton, KeyEvent.VK_C, "取消修改");
        UiKeys.describe(saveButton, "先内联校验全部字段，通过后保存物品修改");
        UiKeys.describe(cancelButton, "放弃修改并关闭弹窗");

        VCard card = new VCard(DesignMetrics.R_LARGE, DesignMetrics.Elevation.LARGE,
                DesignMetrics.PAD_LG);
        card.setLayout(new BorderLayout(0, DesignMetrics.S16));
        card.add(UiComponents.sectionTitle("修改物品",
                "更新「" + targetName + "」的信息，保存后立即生效"), BorderLayout.NORTH);
        card.add(form.panel(), BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, DesignMetrics.S8, 0));
        buttons.setOpaque(false);
        buttons.add(cancelButton);
        buttons.add(saveButton);
        JPanel footer = new JPanel(new BorderLayout(0, DesignMetrics.S8));
        footer.setOpaque(false);
        footer.add(UiComponents.caption("名称 ≤50、描述 ≤500、价格 ≥0"), BorderLayout.WEST);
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

        getRootPane().setDefaultButton(saveButton);
        UiKeys.escape(this, this::requestClose);
        setMinimumSize(MIN_SIZE);
        pack();
        setSize(Math.max(getWidth(), MIN_SIZE.width), Math.max(getHeight(), MIN_SIZE.height));
        setLocationRelativeTo(owner);
    }

    /** 校验全部字段后再缓存价格、标记确认并关闭；失败时保留输入与内联错误。 */
    private void confirmInput() {
        if (!form.validateAll()) {
            return;
        }
        double parsed;
        try {
            parsed = parsePrice(priceField.getText());
            ValidationUtils.validatePrice(parsed);
        } catch (RuntimeException e) {
            form.validateAll();
            return;
        }
        price = parsed;
        confirmed = true;
        dispose();
    }

    /** 留空合法；其余交由 ValidationUtils 拒绝 NaN / Infinity / 负数，数字格式由 parseDouble 拒绝。 */
    private boolean validPriceText(String text) {
        String s = text == null ? "" : text.trim();
        if (s.isEmpty()) {
            return true;
        }
        ValidationUtils.validatePrice(Double.parseDouble(s));
        return true;
    }

    private static double parsePrice(String text) {
        String s = text == null ? "" : text.trim();
        return s.isEmpty() ? 0.0 : Double.parseDouble(s);
    }

    private void requestClose() {
        dispose();
    }

    private boolean hasUnsavedChanges() {
        return !nameField.getText().equals(initialName)
                || categoryBox.getSelectedItem() != initialCategory
                || !descArea.getText().equals(initialDescription)
                || !priceField.getText().equals(initialPrice)
                || !tagsField.getText().equals(initialTags);
    }

    @Override
    public void dispose() {
        if (!confirmed && hasUnsavedChanges()
                && !UiComponents.confirm(this, "放弃修改",
                "「" + targetName + "」的修改尚未保存，关闭后这些内容将丢失。确定关闭吗？")) {
            return;
        }
        super.dispose();
    }

    public boolean isConfirmed() {
        return confirmed;
    }

    public String getItemName() {
        return nameField.getText().trim();
    }

    public ItemCategory getCategory() {
        return (ItemCategory) categoryBox.getSelectedItem();
    }

    public String getDescription() {
        return descArea.getText().trim();
    }

    public String getTags() {
        return tagsField.getText().trim();
    }

    /** 返回确认时已校验并缓存的价格，不解析文本、不抛异常。 */
    public double getPrice() {
        return price;
    }
}
