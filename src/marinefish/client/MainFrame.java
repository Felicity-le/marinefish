package marinefish.client;

import marinefish.io.FishFileIO;
import marinefish.io.OperationLogStore;
import marinefish.model.Fish;
import marinefish.service.FishService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;

/** 主窗口（PPT 第 7、9、12、16 页）：本地工作台 + 协作工作台 */
public class MainFrame extends JFrame {

    private final AppContext ctx = new AppContext();
    private final FishTableModel tableModel = new FishTableModel();
    private final JTable table = new JTable(tableModel);
    private final JTextField keywordField = new JTextField(14);
    private final JComboBox<String> familyCombo = new JComboBox<>();
    private final JComboBox<String> habitatCombo = new JComboBox<>();
    private final JLabel statusLabel = new JLabel("就绪");
    private final JLabel modeLabel = new JLabel("本地模式");
    private final JButton connectBtn = new JButton("连接服务器");
    private final JButton disconnectBtn = new JButton("断开协作");

    /** 当前显示的视图记录（查询/排序结果），用于表格与详情对应 */
    private List<Fish> viewRows = new ArrayList<>();
    private List<Integer> viewVersions = new ArrayList<>();

    public MainFrame() {
        super("海洋鱼类信息管理系统 - 组员A");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1360, 780);
        setLocationRelativeTo(null);
        buildUI();
        wireEvents();
        refreshTableFromService();
    }

    private void buildUI() {
        setJMenuBar(buildMenuBar());

        // 顶部工具栏
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        toolbar.add(new JButton(makeAction("打开文件", e -> openFile())));
        toolbar.add(new JButton(makeAction("保存", e -> saveFile())));
        toolbar.add(new JButton(makeAction("另存为", e -> saveAsFile())));
        toolbar.add(new JButton(makeAction("导出当前结果", e -> exportCurrent())));
        toolbar.add(new JButton(makeAction("下载完整资料", e -> downloadAll())));
        toolbar.add(connectBtn);
        toolbar.add(disconnectBtn);
        disconnectBtn.setEnabled(false);

        // 左侧：查询条件 + 表格
        JPanel queryPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        queryPanel.add(new JLabel("关键词"));
        queryPanel.add(keywordField);
        queryPanel.add(new JLabel("科"));
        queryPanel.add(familyCombo);
        queryPanel.add(new JLabel("生境"));
        queryPanel.add(habitatCombo);
        queryPanel.add(new JButton(makeAction("查询", e -> applyQuery())));
        queryPanel.add(new JButton(makeAction("重置", e -> resetQuery())));
        queryPanel.add(new JButton(makeAction("统计", e -> showStats())));

        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setPreferredSize(new Dimension(720, 480));
        table.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        table.setRowHeight(24);
        table.setAutoCreateRowSorter(true);
        alignNumberColumn();

        JPanel left = new JPanel(new BorderLayout());
        left.add(queryPanel, BorderLayout.NORTH);
        left.add(tableScroll, BorderLayout.CENTER);

        // 右侧：详情与操作
        JPanel right = buildRightPanel();

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, right);
        split.setResizeWeight(0.62);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(statusLabel, BorderLayout.WEST);
        bottom.add(modeLabel, BorderLayout.EAST);
        statusLabel.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        modeLabel.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));

        setLayout(new BorderLayout());
        add(toolbar, BorderLayout.NORTH);
        add(split, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);
    }

    private JPanel buildRightPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));

        JPanel detail = new JPanel(new GridBagLayout());
        detail.setBorder(BorderFactory.createTitledBorder("详情"));
        GridBagConstraints dc = new GridBagConstraints();
        dc.insets = new java.awt.Insets(3, 4, 3, 4);
        dc.anchor = GridBagConstraints.WEST;
        String[] labels = {"编号：", "中文名：", "拉丁名：", "所属科：", "生境：", "体长：", "备注：", "来源：", "版本："};
        JLabel[] values = {idLabel, nameLabel, latinLabel, familyLabel, habitatLabel,
                lengthLabel, noteLabel, sourceLabel, versionLabel};
        for (int i = 0; i < labels.length; i++) {
            dc.gridx = 0;
            dc.gridy = i;
            dc.weightx = 0;
            dc.fill = GridBagConstraints.NONE;
            detail.add(new JLabel(labels[i]), dc);
            dc.gridx = 1;
            dc.weightx = 1;
            dc.fill = GridBagConstraints.HORIZONTAL;
            values[i].setHorizontalAlignment(SwingConstants.LEFT);
            detail.add(values[i], dc);
        }

        JPanel actions = new JPanel(new GridLayout(0, 2, 5, 5));
        actions.setBorder(BorderFactory.createTitledBorder("操作"));
        actions.add(new JButton(makeAction("新增", e -> addFish())));
        actions.add(new JButton(makeAction("修改", e -> editFish())));
        actions.add(new JButton(makeAction("删除", e -> deleteFish())));
        actions.add(new JButton(makeAction("刷新", e -> refreshFromServer())));
        actions.add(new JButton(makeAction("批注", e -> openAnnotations())));
        actions.add(new JButton(makeAction("照片", e -> openPhotos())));
        actions.add(new JButton(makeAction("两鱼对比", e -> compareTwo())));
        actions.add(new JButton(makeAction("操作记录", e -> openOperationLog())));
        actions.add(new JButton(makeAction("聊天", e -> openChat())));

        JPanel center = new JPanel(new BorderLayout());
        center.add(detail, BorderLayout.NORTH);
        center.add(actions, BorderLayout.CENTER);
        panel.add(center, BorderLayout.NORTH);
        return panel;
    }

    private final JLabel idLabel = new JLabel("");
    private final JLabel nameLabel = new JLabel("");
    private final JLabel latinLabel = new JLabel("");
    private final JLabel familyLabel = new JLabel("");
    private final JLabel habitatLabel = new JLabel("");
    private final JLabel lengthLabel = new JLabel("");
    private final JLabel noteLabel = new JLabel("");
    private final JLabel sourceLabel = new JLabel("");
    private final JLabel versionLabel = new JLabel("");

    private JLabel labelBold(String key) {
        switch (key) {
            case "idLabel": return idLabel;
            case "nameLabel": return nameLabel;
            case "latinLabel": return latinLabel;
            case "familyLabel": return familyLabel;
            case "habitatLabel": return habitatLabel;
            case "lengthLabel": return lengthLabel;
            case "noteLabel": return noteLabel;
            case "sourceLabel": return sourceLabel;
            case "versionLabel": return versionLabel;
            default: return new JLabel("");
        }
    }

    private JMenuBar buildMenuBar() {
        JMenuBar bar = new JMenuBar();
        JMenu file = new JMenu("文件");
        file.add(new JMenuItem(makeAction("打开", e -> openFile())));
        file.add(new JMenuItem(makeAction("保存", e -> saveFile())));
        file.add(new JMenuItem(makeAction("另存为", e -> saveAsFile())));
        file.add(new JMenuItem(makeAction("导出当前结果", e -> exportCurrent())));
        file.add(new JMenuItem(makeAction("下载完整资料", e -> downloadAll())));
        JMenu collab = new JMenu("协作");
        collab.add(new JMenuItem(makeAction("连接服务器", e -> connectServer())));
        collab.add(new JMenuItem(makeAction("断开", e -> disconnectServer())));
        collab.add(new JMenuItem(makeAction("刷新", e -> refreshFromServer())));
        collab.add(new JMenuItem(makeAction("聊天", e -> openChat())));
        JMenu tools = new JMenu("工具");
        tools.add(new JMenuItem(makeAction("统计", e -> showStats())));
        tools.add(new JMenuItem(makeAction("操作记录", e -> openOperationLog())));
        bar.add(file);
        bar.add(collab);
        bar.add(tools);
        return bar;
    }

    private javax.swing.Action makeAction(String name, java.awt.event.ActionListener listener) {
        return new javax.swing.AbstractAction(name) {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                listener.actionPerformed(e);
            }
        };
    }

    private void alignNumberColumn() {
        DefaultTableCellRenderer right = new DefaultTableCellRenderer();
        right.setHorizontalAlignment(SwingConstants.RIGHT);
        table.setDefaultRenderer(Number.class, right);
    }

    private void wireEvents() {
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showSelectedDetail();
            }
        });
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    showSelectedDetail();
                }
            }
        });
        connectBtn.addActionListener(e -> connectServer());
        disconnectBtn.addActionListener(e -> disconnectServer());
        // 关键词即时查询
        keywordField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { applyQuery(); }
            public void removeUpdate(DocumentEvent e) { applyQuery(); }
            public void changedUpdate(DocumentEvent e) { applyQuery(); }
        });
    }

    // ==================== 显示与查询 ====================

    private void refreshTableFromService() {
        List<Fish> all = ctx.getService().getAll();
        viewRows = new ArrayList<>(all);
        viewVersions = new ArrayList<>();
        for (Fish f : all) {
            viewVersions.add(ctx.isCollab() ? ctx.versionOf(f.getId()) : 1);
        }
        tableModel.setData(viewRows, viewVersions);
        tableModel.setShowVersion(ctx.isCollab());
        refreshFilterOptions();
        updateModeUI();
        status(all.size() + " 条记录");
    }

    private void refreshFilterOptions() {
        String fam = (String) familyCombo.getSelectedItem();
        String hab = (String) habitatCombo.getSelectedItem();
        familyCombo.removeAllItems();
        habitatCombo.removeAllItems();
        familyCombo.addItem("");
        habitatCombo.addItem("");
        for (String f : ctx.getService().allFamilies()) {
            familyCombo.addItem(f);
        }
        for (String h : ctx.getService().allHabitats()) {
            habitatCombo.addItem(h);
        }
        if (fam != null) {
            familyCombo.setSelectedItem(fam);
        }
        if (hab != null) {
            habitatCombo.setSelectedItem(hab);
        }
    }

    private void applyQuery() {
        String kw = keywordField.getText().trim();
        String fam = (String) familyCombo.getSelectedItem();
        String hab = (String) habitatCombo.getSelectedItem();
        List<Fish> result = ctx.getService().query(kw, fam, hab);
        viewRows = result;
        viewVersions = new ArrayList<>();
        for (Fish f : result) {
            viewVersions.add(ctx.isCollab() ? ctx.versionOf(f.getId()) : 1);
        }
        tableModel.setData(viewRows, viewVersions);
        status("查询到 " + result.size() + " 条");
    }

    private void resetQuery() {
        keywordField.setText("");
        familyCombo.setSelectedIndex(0);
        habitatCombo.setSelectedIndex(0);
        refreshTableFromService();
    }

    private void showSelectedDetail() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= viewRows.size()) {
            clearDetail();
            return;
        }
        Fish f = viewRows.get(row);
        idLabel.setText(f.getId());
        nameLabel.setText(f.getNameCn());
        latinLabel.setText(f.getLatin());
        familyLabel.setText(f.getFamily());
        habitatLabel.setText(f.getHabitat());
        lengthLabel.setText(f.getMaxLengthDisplay());
        noteLabel.setText(f.getNote());
        sourceLabel.setText(f.getSource());
        versionLabel.setText(ctx.isCollab() ? String.valueOf(ctx.versionOf(f.getId())) : "—（本地模式）");
    }

    private void clearDetail() {
        idLabel.setText("");
        nameLabel.setText("");
        latinLabel.setText("");
        familyLabel.setText("");
        habitatLabel.setText("");
        lengthLabel.setText("");
        noteLabel.setText("");
        sourceLabel.setText("");
        versionLabel.setText("");
    }

    private Fish selectedFish() {
        int row = table.getSelectedRow();
        return row >= 0 && row < viewRows.size() ? viewRows.get(row) : null;
    }

    private void status(String text) {
        statusLabel.setText(text);
    }

    private void updateModeUI() {
        boolean collab = ctx.isCollab();
        modeLabel.setText("当前：" + ctx.getMode().getLabel()
                + (collab ? "  " + ctx.getNick() + "@" + ctx.getHost() + ":" + ctx.getPort() : ""));
        connectBtn.setEnabled(!collab);
        disconnectBtn.setEnabled(collab);
    }

    // ==================== 本地文件操作 ====================

    private void openFile() {
        if (ctx.isCollab()) {
            info("协作模式不支持本地文件操作，请点击“下载完整资料”获取数据。", "模式提示");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path path = chooser.getSelectedFile().toPath();
        try {
            // 最简单的重新加载逻辑：每次打开都直接读磁盘文件，完全不看旧缓存
            List<Fish> loaded = FishFileIO.read(path);
            
            // 先清空所有旧数据，再放新数据，保证100%是磁盘里最新的内容
            ctx.getService().setAll(new ArrayList<>());
            ctx.getService().setAll(loaded);
            
            ctx.getDocument().setPath(path);
            ctx.getDocument().save(loaded);
            refreshTableFromService();
            ctx.logSafe(OperationLogStore.OP_IMPORT, "", "打开文件：" + path);
            status("已打开：" + path + "（" + loaded.size() + " 条）");
        } catch (IOException e) {
            error("打开失败，当前资料未改变：" + e.getMessage(), "文件错误");
        }
    }

    private void saveFile() {
        if (ctx.isCollab()) {
            info("协作模式不支持本地文件操作。", "模式提示");
            return;
        }
        try {
            ctx.getDocument().save(ctx.getService().getAll());
            status("已保存：" + ctx.getDocument().getPath());
            ctx.logSafe(OperationLogStore.OP_SAVE, "", "保存文件");
        } catch (IOException e) {
            error("保存失败，未生效：" + e.getMessage(), "文件错误");
        }
    }

    private void saveAsFile() {
        if (ctx.isCollab()) {
            info("协作模式不支持本地文件操作。", "模式提示");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path path = chooser.getSelectedFile().toPath();
        try {
            ctx.getDocument().saveAs(path, ctx.getService().getAll());
            refreshTableFromService();
            status("已另存为：" + path);
            ctx.logSafe(OperationLogStore.OP_SAVE, "", "另存为：" + path);
        } catch (IOException e) {
            error("另存失败：" + e.getMessage(), "文件错误");
        }
    }

    private void exportCurrent() {
        if (ctx.isCollab()) {
            info("协作模式请使用“下载完整资料”。", "模式提示");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path path = chooser.getSelectedFile().toPath();
        if (path.equals(ctx.getDocument().getPath())) {
            error("导出结果不能覆盖当前正在编辑的文件，请选择其他路径。", "导出失败");
            return;
        }
        try {
            FishFileIO.write(path, viewRows);
            status("已导出当前结果：" + path + "（" + viewRows.size() + " 条）");
        } catch (IOException e) {
            error("导出失败：" + e.getMessage(), "文件错误");
        }
    }

    // ==================== 增删改（本地/协作） ====================

    private void addFish() {
        FishEditDialog dialog = new FishEditDialog(this, null);
        Fish fish = dialog.showDialog();
        if (fish == null) {
            return;
        }
        if (ctx.getService().containsId(fish.getId())) {
            error("编号已存在：" + fish.getId(), "新增失败");
            return;
        }
        if (ctx.isCollab()) {
            doWrite("ADD", () -> {
                String requestId = FishClient.newRequestId();
                return ctx.getClient().add(requestId, fish);
            }, fish.getId(), raw -> {
                FishResponse resp = FishResponse.parse(raw, FishResponse.CMD_ADD);
                if (!handleError(resp)) {
                    return false;
                }
                ctx.getService().add(fish);
                ctx.applyWriteSuccess(fish.getId(), resp.getVersion());
                ctx.logSafe(OperationLogStore.OP_ADD, fish.getId(), "新增 " + fish.getNameCn());
                return true;
            });
        } else {
            ctx.getService().add(fish);
            ctx.markLocalChanged();
            ctx.logSafe(OperationLogStore.OP_ADD, fish.getId(), "新增 " + fish.getNameCn());
            refreshTableFromService();
            status("已新增：" + fish.getId() + "（未保存）");
        }
    }

    private void editFish() {
        Fish old = selectedFish();
        if (old == null) {
            info("请先选中一条记录", "提示");
            return;
        }
        FishEditDialog dialog = new FishEditDialog(this, old);
        if (ctx.isCollab()) {
            dialog.setVersion(ctx.versionOf(old.getId()));
        }
        Fish replacement = dialog.showDialog();
        if (replacement == null) {
            return;
        }
        final Fish target = replacement;
        if (ctx.isCollab()) {
            int version = ctx.versionOf(old.getId());
            doWrite("UPDATE", () -> ctx.getClient().update(FishClient.newRequestId(), target, version),
                    old.getId(), raw -> {
                        FishResponse resp = FishResponse.parse(raw, FishResponse.CMD_UPDATE);
                        if (!handleError(resp)) {
                            return false;
                        }
                        ctx.getService().update(old.getId(), target);
                        ctx.applyWriteSuccess(old.getId(), resp.getVersion());
                        ctx.logSafe(OperationLogStore.OP_UPDATE, old.getId(), "修改为 " + target.getNameCn());
                        return true;
                    });
        } else {
            ctx.getService().update(old.getId(), replacement);
            ctx.markLocalChanged();
            ctx.logSafe(OperationLogStore.OP_UPDATE, old.getId(), "修改为 " + replacement.getNameCn());
            refreshTableFromService();
            status("已修改：" + old.getId() + "（未保存）");
        }
    }

    private void deleteFish() {
        Fish fish = selectedFish();
        if (fish == null) {
            info("请先选中一条记录", "提示");
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this,
                "确定删除 " + fish.getId() + " " + fish.getNameCn() + "？", "删除确认",
                JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        if (ctx.isCollab()) {
            int version = ctx.versionOf(fish.getId());
            String id = fish.getId();
            doWrite("DELETE", () -> ctx.getClient().delete(FishClient.newRequestId(), id, version),
                    id, raw -> {
                        FishResponse resp = FishResponse.parse(raw, FishResponse.CMD_DELETE);
                        if (!handleError(resp)) {
                            return false;
                        }
                        ctx.getService().delete(id);
                        ctx.getVersionMap().remove(id);
                        ctx.logSafe(OperationLogStore.OP_DELETE, id, "删除 " + fish.getNameCn());
                        return true;
                    });
        } else {
            ctx.getService().delete(fish.getId());
            ctx.markLocalChanged();
            ctx.logSafe(OperationLogStore.OP_DELETE, fish.getId(), "删除 " + fish.getNameCn());
            refreshTableFromService();
            status("已删除：" + fish.getId() + "（未保存）");
        }
    }

    /** 协作写操作放到 SwingWorker，捕获 IOException 并统一处理；成功后回 EDT 刷新 */
    private void doWrite(String op, IoSupplier supplier, String fishId, ResponseHandler handler) {
        status("正在提交 " + op + " ...");
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                return supplier.get();
            }

            @Override
            protected void done() {
                try {
                    String raw = get();
                    if (handler.handle(raw)) {
                        refreshTableFromService();
                        status(op + " 成功");
                    }
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    if (cause instanceof IOException) {
                        error("网络异常：" + cause.getMessage(), "提交失败");
                        status(op + " 网络失败，可重试");
                    } else {
                        error("提交异常：" + cause.getMessage(), "提交失败");
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    error("操作被中断", "提交失败");
                }
            }
        }.execute();
    }

    @FunctionalInterface
    private interface IoSupplier {
        String get() throws IOException;
    }

    @FunctionalInterface
    private interface ResponseHandler {
        boolean handle(String raw);
    }

    /** 统一错误码分支处理，返回 true 表示无错误 */
    private boolean handleError(FishResponse resp) {
        if (resp.isOk()) {
            return true;
        }
        FishResponse.ErrorCode code = resp.getErrorCode();
        String msg = FishResponse.friendlyMessage(code);
        if (resp.getMessage() != null && !resp.getMessage().isEmpty()
                && code != FishResponse.ErrorCode.BAD_ARGS && code != FishResponse.ErrorCode.BAD_CMD) {
            msg = msg + "（" + resp.getMessage() + "）";
        }
        if (code == FishResponse.ErrorCode.VERSION) {
            // 保留草稿、提示刷新，绝不自动重试
            error(msg + "\n\n你的输入已保留，请点击“刷新”后重新提交。", "版本冲突");
        } else if (code == FishResponse.ErrorCode.IO) {
            error(msg, "保存失败");
        } else if (code == FishResponse.ErrorCode.BAD_ARGS || code == FishResponse.ErrorCode.BAD_CMD) {
            System.err.println("[协议错误] " + code + " " + resp.getMessage());
            error(msg, "协议错误");
        } else {
            error(msg, "提交失败");
        }
        return false;
    }

    // ==================== 协作模式 ====================

    private void connectServer() {
        ConnectDialog dialog = new ConnectDialog(this);
        dialog.setVisible(true);
        if (!dialog.isConfirmed()) {
            return;
        }
        ctx.connect(dialog.getHost(), dialog.getPort(), dialog.getNick());
        // 立即拉取全量数据验证连通
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                return ctx.getClient().list();
            }

            @Override
            protected void done() {
                try {
                    FishResponse resp = FishResponse.parse(get(), FishResponse.CMD_LIST);
                    if (!handleError(resp)) {
                        ctx.disconnect();
                        updateModeUI();
                        return;
                    }
                    ctx.applyList(resp.getList());
                    refreshTableFromService();
                    status("已连接 " + ctx.getHost() + ":" + ctx.getPort() + "，拉取 " + resp.getList().size() + " 条");
                    ctx.logSafe(OperationLogStore.OP_IMPORT, "", "连接服务器并拉取全量");
                } catch (ExecutionException e) {
                    error("连接失败：" + e.getCause().getMessage(), "连接错误");
                    ctx.disconnect();
                    updateModeUI();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    ctx.disconnect();
                    updateModeUI();
                }
            }
        }.execute();
    }

    private void disconnectServer() {
        ctx.disconnect();
        refreshTableFromService();
        status("已断开协作，回到本地模式");
    }

    private void refreshFromServer() {
        if (!ctx.isCollab()) {
            applyQuery();
            return;
        }
        status("正在刷新 ...");
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                return ctx.getClient().list();
            }

            @Override
            protected void done() {
                try {
                    FishResponse resp = FishResponse.parse(get(), FishResponse.CMD_LIST);
                    if (!handleError(resp)) {
                        return;
                    }
                    ctx.applyList(resp.getList());
                    refreshTableFromService();
                    status("已刷新，共 " + resp.getList().size() + " 条");
                } catch (ExecutionException e) {
                    error("刷新失败：" + e.getCause().getMessage(), "网络错误");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void downloadAll() {
        if (!ctx.isCollab()) {
            info("本地模式请使用“另存为”保存完整资料。", "模式提示");
            return;
        }
        status("正在下载完整资料 ...");
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                return ctx.getClient().list();
            }

            @Override
            protected void done() {
                try {
                    FishResponse resp = FishResponse.parse(get(), FishResponse.CMD_LIST);
                    if (!handleError(resp)) {
                        return;
                    }
                    JFileChooser chooser = new JFileChooser();
                    chooser.setSelectedFile(new java.io.File("fish-download.txt"));
                    if (chooser.showSaveDialog(MainFrame.this) != JFileChooser.APPROVE_OPTION) {
                        return;
                    }
                    Path path = chooser.getSelectedFile().toPath();
                    List<Fish> fishes = new ArrayList<>();
                    for (FishResponse.FishWithVersion item : resp.getList()) {
                        fishes.add(item.getFish());
                    }
                    FishFileIO.writePlain(path, fishes); // 标准八列，不含 version
                    
                    // 下载完自动断开协作模式，回到本地模式，新手一看就懂
                    ctx.disconnect();
                    
                    ctx.logSafe(OperationLogStore.OP_DOWNLOAD, "", "下载完整资料：" + path);
                    status("已下载完整资料，已回到本地模式，可以直接打开刚下载的文件了");
                } catch (ExecutionException e) {
                    error("下载失败：" + e.getCause().getMessage(), "网络错误");
                } catch (Exception e) {
                    error("保存失败：" + e.getMessage(), "文件错误");
                }
            }
        }.execute();
    }

    // ==================== 辅助功能 ====================

    private void showStats() {
        new StatsDialog(this, ctx.getService()).setVisible(true);
    }

    private void openOperationLog() {
        new OperationLogDialog(this, ctx.getOperationLogStore()).setVisible(true);
    }

    private void openAnnotations() {
        Fish fish = selectedFish();
        if (fish == null) {
            info("请先选中一条记录", "提示");
            return;
        }
        new AnnotationDialog(this, ctx.getAnnotationStore(), fish.getId(), ctx.getNick()).setVisible(true);
    }

    private void openPhotos() {
        Fish fish = selectedFish();
        if (fish == null) {
            info("请先选中一条记录", "提示");
            return;
        }
        new PhotoDialog(this, ctx.getPhotoStore(), fish.getId(), fish.getNameCn()).setVisible(true);
    }

    private void compareTwo() {
        if (table.getSelectedRowCount() != 2) {
            info("请按住 Ctrl 选中两条记录再对比", "提示");
            return;
        }
        int[] rows = table.getSelectedRows();
        Fish a = viewRows.get(rows[0]);
        Fish b = viewRows.get(rows[1]);
        new CompareDialog(this, a, b).setVisible(true);
    }

    private void openChat() {
        if (!ctx.isCollab()) {
            info("请先连接协作服务器再使用聊天", "提示");
            return;
        }
        new ChatDialog(this, ctx).setVisible(true);
    }

    private void info(String msg, String title) {
        JOptionPane.showMessageDialog(this, msg, title, JOptionPane.INFORMATION_MESSAGE);
    }

    private void error(String msg, String title) {
        JOptionPane.showMessageDialog(this, msg, title, JOptionPane.ERROR_MESSAGE);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new MainFrame().setVisible(true));
    }
}
