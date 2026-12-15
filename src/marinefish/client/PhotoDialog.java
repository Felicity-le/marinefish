package marinefish.client;

import marinefish.io.PhotoStore;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** 照片窗口（PPT 第 10 页）：为已收录物种关联本地照片并查看 */
public class PhotoDialog extends JDialog {

    private final PhotoStore store;
    private final String fishId;
    private final String fishName;
    private final DefaultListModel<Path> model = new DefaultListModel<>();
    private final JList<Path> list = new JList<>(model);

    public PhotoDialog(Window owner, PhotoStore store, String fishId, String fishName) {
        super(owner, "照片与来源 - " + fishName, ModalityType.APPLICATION_MODAL);
        this.store = store;
        this.fishId = fishId;
        this.fishName = fishName;

        JLabel hint = new JLabel("照片仅覆盖已收录物种；关联的是本地图片文件。");
        hint.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JScrollPane scroll = new JScrollPane(list);
        scroll.setPreferredSize(new Dimension(460, 220));

        JButton addBtn = new JButton("添加照片");
        JButton openBtn = new JButton("打开选中照片");
        JButton removeBtn = new JButton("移除选中");
        JButton closeBtn = new JButton("关闭");
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.add(addBtn);
        actions.add(openBtn);
        actions.add(removeBtn);
        actions.add(closeBtn);

        JPanel content = new JPanel(new BorderLayout());
        content.add(hint, BorderLayout.NORTH);
        content.add(scroll, BorderLayout.CENTER);
        content.add(actions, BorderLayout.SOUTH);

        setLayout(new BorderLayout());
        add(content, BorderLayout.CENTER);

        addBtn.addActionListener(e -> addPhoto());
        openBtn.addActionListener(e -> openSelected());
        removeBtn.addActionListener(e -> removeSelected());
        closeBtn.addActionListener(e -> dispose());

        refresh();
        pack();
        setLocationRelativeTo(owner);
    }

    private void refresh() {
        model.clear();
        try {
            for (Path p : store.listByFish(fishId)) {
                model.addElement(p);
            }
            if (model.isEmpty()) {
                JOptionPane.showMessageDialog(this, "该物种暂无关联照片", "提示", JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "读取照片失败：" + e.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void addPhoto() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("选择图片文件");
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path selected = chooser.getSelectedFile().toPath().toAbsolutePath();
        if (!Files.exists(selected)) {
            JOptionPane.showMessageDialog(this, "文件不存在", "错误", JOptionPane.ERROR_MESSAGE);
            return;
        }
        try {
            List<Path> photos = new ArrayList<>(store.listByFish(fishId));
            if (!photos.contains(selected)) {
                photos.add(selected);
            }
            store.setPhotos(fishId, photos);
            refresh();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "保存关联失败：" + e.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void openSelected() {
        Path p = list.getSelectedValue();
        if (p == null) {
            JOptionPane.showMessageDialog(this, "请先选中一张照片", "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            java.awt.Desktop.getDesktop().open(p.toFile());
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "无法打开图片：" + e.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void removeSelected() {
        Path p = list.getSelectedValue();
        if (p == null) {
            return;
        }
        try {
            List<Path> photos = new ArrayList<>(store.listByFish(fishId));
            photos.remove(p);
            store.setPhotos(fishId, photos);
            refresh();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "移除失败：" + e.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
        }
    }
}
