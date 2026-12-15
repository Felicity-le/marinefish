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
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;

/** 聊天窗口（PPT 第 10 页）：CHAT 提交 + 长连接广播接收 */
public class ChatDialog extends JDialog {

    private final AppContext ctx;
    private final DefaultListModel<String> model = new DefaultListModel<>();
    private final JTextField input = new JTextField(28);
    private ChatPushReceiver receiver;

    public ChatDialog(Window owner, AppContext ctx) {
        super(owner, "小组聊天", ModalityType.MODELESS);
        this.ctx = ctx;

        JList<String> list = new JList<>(model);
        JScrollPane listScroll = new JScrollPane(list);
        listScroll.setPreferredSize(new Dimension(440, 300));

        JTextArea tip = new JTextArea("连接协作服务器后可收发聊天。消息通过长连接自动收取。");
        tip.setEditable(false);
        tip.setLineWrap(true);
        tip.setWrapStyleWord(true);
        tip.setBackground(listScroll.getBackground());

        JButton sendBtn = new JButton("发送");
        input.addActionListener(e -> send());
        sendBtn.addActionListener(e -> send());
        JPanel inputPanel = new JPanel(new BorderLayout(6, 6));
        inputPanel.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        inputPanel.add(input, BorderLayout.CENTER);
        inputPanel.add(sendBtn, BorderLayout.EAST);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, listScroll, tip);
        split.setResizeWeight(0.85);

        setLayout(new BorderLayout());
        add(split, BorderLayout.CENTER);
        add(inputPanel, BorderLayout.SOUTH);

        startReceiver();
        pack();
        setLocationRelativeTo(owner);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
    }

    private void startReceiver() {
        if (!ctx.isCollab()) {
            append("（未连接协作服务器，无法收发聊天）");
            return;
        }
        receiver = new ChatPushReceiver(ctx.getHost(), ctx.getPort(), new ChatPushReceiver.Listener() {
            @Override
            public void onChat(String nick, String content) {
                SwingUtilities.invokeLater(() -> {
                    append("【" + nick + "】" + content);
                    ctx.logSafe(OperationLogStore.OP_CHAT, "", "收到来自 " + nick + " 的消息");
                });
            }

            @Override
            public void onDisconnected(String reason) {
                SwingUtilities.invokeLater(() -> append("系统：" + reason + "，2 秒后自动重连"));
            }
        });
        ctx.setChatReceiver(receiver);
        receiver.start();
        append("已连接聊天长连接（昵称：" + ctx.getNick() + "）");
    }

    private void send() {
        String content = input.getText().trim();
        if (content.isEmpty()) {
            return;
        }
        if (!ctx.isCollab() || ctx.getClient() == null) {
            JOptionPane.showMessageDialog(this, "请先连接协作服务器", "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (content.indexOf('|') >= 0 || content.contains("\n") || content.contains("\r")) {
            JOptionPane.showMessageDialog(this, "聊天内容不能包含竖线或换行", "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            String raw = ctx.getClient().chat(ctx.getNick(), content);
            FishResponse resp = FishResponse.parse(raw, FishResponse.CMD_CHAT);
            if (resp.isOk()) {
                append("【我】" + content);
                ctx.logSafe(OperationLogStore.OP_CHAT, "", "发送消息：" + content);
                input.setText("");
            } else {
                JOptionPane.showMessageDialog(this, FishResponse.friendlyMessage(resp.getErrorCode()),
                        "发送失败", JOptionPane.WARNING_MESSAGE);
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "网络异常：" + e.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void append(String text) {
        model.addElement(text);
        model.ensureCapacity(model.size() + 1);
    }

    @Override
    public void dispose() {
        if (receiver != null) {
            receiver.shutdown();
            if (ctx.getChatReceiver() == receiver) {
                ctx.setChatReceiver(null);
            }
            receiver = null;
        }
        super.dispose();
    }
}
