package marinefish.client;

import marinefish.model.Fish;
import marinefish.model.FishRules;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;

/** 新增/修改表单：负责收集输入并本地校验（合同 §2 字段约束） */
public class FishEditDialog extends JDialog {

    private final boolean creating;
    private final JTextField idField = new JTextField(18);
    private final JTextField nameField = new JTextField(18);
    private final JTextField latinField = new JTextField(18);
    private final JTextField familyField = new JTextField(18);
    private final JTextField habitatField = new JTextField(18);
    private final JTextField lengthField = new JTextField(18);
    private final JTextField noteField = new JTextField(18);
    private final JTextField sourceField = new JTextField(18);
    private final JLabel versionLabel = new JLabel("");

    private Fish result;
    private int version = 1;

    public FishEditDialog(Window owner, Fish existing) {
        super(owner, existing == null ? "新增资料" : "修改资料", ModalityType.APPLICATION_MODAL);
        this.creating = existing == null;
        if (existing != null) {
            idField.setText(existing.getId());
            idField.setEditable(false); // 编号修改时不可变
            nameField.setText(existing.getNameCn());
            latinField.setText(existing.getLatin());
            familyField.setText(existing.getFamily());
            habitatField.setText(existing.getHabitat());
            lengthField.setText(FishRules.formatMaxLengthCm(existing.getMaxLengthCm()));
            noteField.setText(existing.getNote());
            sourceField.setText(existing.getSource());
        }
        buildUI();
        pack();
        setLocationRelativeTo(owner);
    }

    private void buildUI() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 5, 5, 5);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;

        int row = 0;
        row = addRow(form, c, row, "编号 *", idField);
        row = addRow(form, c, row, "中文名 *", nameField);
        row = addRow(form, c, row, "拉丁名", latinField);
        row = addRow(form, c, row, "所属科", familyField);
        row = addRow(form, c, row, "生境", habitatField);
        row = addRow(form, c, row, "体长(cm)", lengthField);
        row = addRow(form, c, row, "备注", noteField);
        row = addRow(form, c, row, "来源", sourceField);
        c.gridx = 0;
        c.gridy = row;
        c.weightx = 0;
        form.add(new JLabel("当前版本"), c);
        c.gridx = 1;
        c.weightx = 1;
        form.add(versionLabel, c);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton ok = new JButton("确定");
        JButton cancel = new JButton("取消");
        buttons.add(ok);
        buttons.add(cancel);

        setLayout(new BorderLayout());
        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);

        ok.addActionListener(e -> onOk());
        cancel.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(ok);
    }

    private int addRow(JPanel form, GridBagConstraints c, int row, String label, JTextField field) {
        c.gridx = 0;
        c.gridy = row;
        c.weightx = 0;
        form.add(new JLabel(label), c);
        c.gridx = 1;
        c.weightx = 1;
        form.add(field, c);
        return row + 1;
    }

    public void setVersion(int version) {
        this.version = version;
        versionLabel.setText(String.valueOf(version));
    }

    private void onOk() {
        try {
            String id = idField.getText().trim();
            String name = nameField.getText().trim();
            Double length = FishRules.parseMaxLengthCm(lengthField.getText().trim());
            Fish f = new Fish(id, name,
                    latinField.getText().trim(), familyField.getText().trim(),
                    habitatField.getText().trim(), length,
                    noteField.getText().trim(), sourceField.getText().trim());
            this.result = f;
            dispose();
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "输入校验失败", JOptionPane.WARNING_MESSAGE);
        }
    }

    /** 返回用户确认的表单结果；取消返回 null */
    public Fish showDialog() {
        setVisible(true);
        return result;
    }

    public boolean isCreating() {
        return creating;
    }

    public int getVersion() {
        return version;
    }
}
