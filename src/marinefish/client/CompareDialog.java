package marinefish.client;

import marinefish.model.Fish;

import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Window;
import java.util.Arrays;
import java.util.List;

/** 两鱼对比（PPT 第 10 页）：选择两条资料，逐字段对照 */
public class CompareDialog extends JDialog {

    private static final String[] FIELDS = {
            "编号", "中文名", "拉丁名", "所属科", "生境", "体长(cm)", "备注", "来源"
    };

    public CompareDialog(Window owner, Fish a, Fish b) {
        super(owner, "两鱼对比", ModalityType.APPLICATION_MODAL);
        String[] ca = a.toColumns();
        String[] cb = b.toColumns();

        String[][] data = new String[FIELDS.length][3];
        for (int i = 0; i < FIELDS.length; i++) {
            data[i][0] = FIELDS[i];
            data[i][1] = ca[i].isEmpty() ? "（空）" : ca[i];
            data[i][2] = cb[i].isEmpty() ? "（空）" : cb[i];
        }

        JTable table = new JTable(data, new String[]{"字段", a.getNameCn(), b.getNameCn()});
        table.setRowHeight(26);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setPreferredSize(new Dimension(560, 320));

        JPanel top = new JPanel(new BorderLayout());
        top.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        top.add(new JLabel("逐字段对比两条资料："), BorderLayout.NORTH);
        top.add(scroll, BorderLayout.CENTER);

        setLayout(new BorderLayout());
        add(top, BorderLayout.CENTER);
        pack();
        setLocationRelativeTo(owner);
    }
}
