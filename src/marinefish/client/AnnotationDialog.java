package marinefish.client;

import marinefish.io.AnnotationStore;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** 批注窗口（PPT 第 10 页）：按鱼类 id 查看与新增批注 */
public class AnnotationDialog extends JDialog {

    private final AnnotationStore store;
    private final String fishId;
    private final String author;
    private final DefaultListModel<String> model = new DefaultListModel<>();
    private final JList<String> list = new JList<>(model);
    private final JTextArea input = new JTextArea(3, 30);

    public AnnotationDialog(Window owner, AnnotationStore store, String fishId, String author) {
        super(owner, "批注 - " + fishId, ModalityType.APPLICATION_MODAL);
        this.store = store;
        this.fishId = fishId;
        this.author = author;

        input.setLineWrap(true);
        input.setWrapStyleWord(true);
        JScrollPane inputScroll = new JScrollPane(input);
        inputScroll.setPreferredSize(new Dimension(380, 70));

        JButton addBtn = new JButton("添加批注");
        JButton clearBtn = new JButton("清空批注");
        JButton closeBtn = new JButton("关闭");
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.add(addBtn);
        actions.add(clearBtn);
        actions.add(closeBtn);

        JPanel top = new JPanel(new BorderLayout());
        top.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        top.add(new JLabel("已有批注："), BorderLayout.NORTH);
        top.add(new JScrollPane(list), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        bottom.add(new JLabel("新批注："), BorderLayout.NORTH);
        bottom.add(inputScroll, BorderLayout.CENTER);
        bottom.add(actions, BorderLayout.SOUTH);

        setLayout(new BorderLayout());
        add(top, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        addBtn.addActionListener(e -> addAnnotation());
        clearBtn.addActionListener(e -> clearAnnotations());
        closeBtn.addActionListener(e -> dispose());

        refresh();
        pack();
        setLocationRelativeTo(owner);
    }

    private void refresh() {
        model.clear();
        try {
            List<AnnotationStore.Annotation> anns = store.listByFish(fishId);
            SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA);
            for (AnnotationStore.Annotation a : anns) {
                model.addElement("[" + fmt.format(new Date(a.getTimestamp())) + "] "
                        + a.getAuthor() + "：" + a.getContent());
            }
            if (anns.isEmpty()) {
                model.addElement("（暂无批注）");
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "读取批注失败：" + e.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void addAnnotation() {
        String text = input.getText().trim();
        if (text.isEmpty()) {
            JOptionPane.showMessageDialog(this, "批注内容不能为空", "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            store.add(fishId, author, text);
            input.setText("");
            refresh();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "保存批注失败：" + e.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void clearAnnotations() {
        int confirm = JOptionPane.showConfirmDialog(this, "确定清空该鱼的全部批注？", "确认",
                JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            store.clearFish(fishId);
            refresh();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "清空失败：" + e.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
        }
    }
}
