package marinefish.client;

import marinefish.model.Fish;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

/**
 * 把 Fish 列表映射到 JTable（PPT 第 16 页）。
 * 展示 8 列业务字段 + 1 个版本列；版本列可通过 setShowVersion 隐藏（本地模式）。
 */
public class FishTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {
            "编号", "中文名", "拉丁名", "所属科", "生境", "体长(cm)", "备注", "来源", "版本"
    };

    private final List<Fish> rows = new ArrayList<>();
    private final List<Integer> versions = new ArrayList<>();
    private boolean showVersion = true;

    public void setShowVersion(boolean showVersion) {
        this.showVersion = showVersion;
        fireTableStructureChanged();
    }

    /** 用记录+版本整体替换（协作模式 LIST 返回） */
    public void setData(List<Fish> data, List<Integer> vers) {
        rows.clear();
        versions.clear();
        rows.addAll(data);
        if (vers != null) {
            versions.addAll(vers);
        }
        while (versions.size() < rows.size()) {
            versions.add(1);
        }
        fireTableDataChanged();
    }

    /** 仅记录（本地模式） */
    public void setData(List<Fish> data) {
        List<Integer> vers = new ArrayList<>();
        for (int i = 0; i < data.size(); i++) {
            vers.add(1);
        }
        setData(data, vers);
    }

    public Fish getFishAt(int rowIndex) {
        return rows.get(rowIndex);
    }

    public int getVersionAt(int rowIndex) {
        return rowIndex < versions.size() ? versions.get(rowIndex) : 1;
    }

    @Override
    public int getRowCount() {
        return rows.size();
    }

    @Override
    public int getColumnCount() {
        return showVersion ? COLUMNS.length : COLUMNS.length - 1;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMNS[column];
    }

    @Override
    public Class<?> getColumnClass(int columnIndex) {
        return columnIndex == 5 ? Number.class : String.class;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Fish f = rows.get(rowIndex);
        switch (columnIndex) {
            case 0: return f.getId();
            case 1: return f.getNameCn();
            case 2: return f.getLatin();
            case 3: return f.getFamily();
            case 4: return f.getHabitat();
            case 5: return f.getMaxLengthCm(); // null 显示为空白（未知）
            case 6: return f.getNote();
            case 7: return f.getSource();
            case 8: return versions.get(rowIndex);
            default: return null;
        }
    }
}
