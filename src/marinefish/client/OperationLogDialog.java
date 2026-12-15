package marinefish.client;

import marinefish.io.OperationLogStore;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.util.List;

/** 操作记录窗口（PPT 第 10 页）：追溯本地修改动作 */
public class OperationLogDialog extends JDialog {

    private final OperationLogStore store;
    private final DefaultListModel<String> model = new DefaultListModel<>();

    public OperationLogDialog(Window owner, OperationLogStore store) {
        super(owner, "操作记录", ModalityType.APPLICATION_MODAL);
        this.store = store;

        JList<String> list = new JList<>(model);
        JScrollPane scroll = new JScrollPane(list);
        scroll.setPreferredSize(new Dimension(560, 360));

        JButton refreshBtn = new JButton("刷新");
        JButton clearBtn = new JButton("清空");
        JButton closeBtn = new JButton("关闭");
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.add(refreshBtn);
        actions.add(clearBtn);
        actions.add(closeBtn);

        JPanel content = new JPanel(new BorderLayout());
        content.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        content.add(scroll, BorderLayout.CENTER);
        content.add(actions, BorderLayout.SOUTH);

        setLayout(new BorderLayout());
        add(content, BorderLayout.CENTER);

        refreshBtn.addActionListener(e -> refresh());
        clearBtn.addActionListener(e -> {
            int c = JOptionPane.showConfirmDialog(this, "确定清空全部操作记录？", "确认", JOptionPane.YES_NO_OPTION);
            if (c == JOptionPane.YES_OPTION) {
                try {
                    store.clear();
                    refresh();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "清空失败：" + ex.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
                }
            }
        });
        closeBtn.addActionListener(e -> dispose());

        refresh();
        pack();
        setLocationRelativeTo(owner);
    }

    private void refresh() {
        model.clear();
        try {
            List<OperationLogStore.Record> records = store.listAll();
            for (OperationLogStore.Record r : records) {
                String fish = r.getFishId().isEmpty() ? "" : " [" + r.getFishId() + "]";
                model.addElement(r.getTimeText() + "  " + r.getOperation() + fish + "  " + r.getDetail());
            }
            if (records.isEmpty()) {
                model.addElement("（暂无操作记录）");
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "读取失败：" + e.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
        }
    }
}
