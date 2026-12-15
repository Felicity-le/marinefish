package marinefish.client;

import marinefish.service.FishService;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Window;
import java.util.Map;

/** 统计窗口（PPT 第 8 页）：总条目数、按科与生境分组数量，基于完整工作数据 */
public class StatsDialog extends JDialog {

    public StatsDialog(Window owner, FishService service) {
        super(owner, "分类统计", ModalityType.APPLICATION_MODAL);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("按科", buildList(service.countByFamily()));
        tabs.addTab("按生境", buildList(service.countByHabitat()));

        JPanel top = new JPanel(new BorderLayout());
        top.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        top.add(new JLabel("总条目数：" + service.size() + "（统计基于完整工作数据，不受查询筛选影响）"), BorderLayout.NORTH);
        top.add(tabs, BorderLayout.CENTER);

        setLayout(new BorderLayout());
        add(top, BorderLayout.CENTER);
        pack();
        setSize(new Dimension(420, 420));
        setLocationRelativeTo(owner);
    }

    private JScrollPane buildList(Map<String, Integer> map) {
        DefaultListModel<String> model = new DefaultListModel<>();
        for (Map.Entry<String, Integer> e : map.entrySet()) {
            model.addElement(e.getKey() + "：" + e.getValue() + " 条");
        }
        if (model.isEmpty()) {
            model.addElement("（暂无数据）");
        }
        JList<String> list = new JList<>(model);
        return new JScrollPane(list);
    }
}
