package marinefish.client;

import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.FlowLayout;
import javax.swing.JButton;

/** 协作连接设置：服务器地址、端口、课堂昵称（PPT 第 9 页） */
public class ConnectDialog extends JDialog {

    private final JTextField hostField = new JTextField("127.0.0.1", 16);
    private final JTextField portField = new JTextField("63042", 8);
    private final JTextField nickField = new JTextField("组员A", 16);

    private boolean confirmed = false;

    public ConnectDialog(Window owner) {
        super(owner, "连接协作服务器", ModalityType.APPLICATION_MODAL);
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 6, 6, 6);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;

        c.gridx = 0; c.gridy = 0; form.add(new JLabel("服务器地址"), c);
        c.gridx = 1; form.add(hostField, c);
        c.gridx = 0; c.gridy = 1; form.add(new JLabel("端口"), c);
        c.gridx = 1; form.add(portField, c);
        c.gridx = 0; c.gridy = 2; form.add(new JLabel("课堂昵称"), c);
        c.gridx = 1; form.add(nickField, c);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton ok = new JButton("连接");
        JButton cancel = new JButton("取消");
        buttons.add(ok);
        buttons.add(cancel);

        setLayout(new BorderLayout());
        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);

        ok.addActionListener(e -> {
            try {
                int port;
                try {
                    port = Integer.parseInt(portField.getText().trim());
                } catch (NumberFormatException ex) {
                    throw new IllegalArgumentException("端口必须是整数", ex);
                }
                if (port < 1 || port > 65535) {
                    throw new IllegalArgumentException("端口范围应为 1～65535 的整数");
                }
                String host = hostField.getText().trim();
                String nick = nickField.getText().trim();
                if (host.isEmpty() || nick.isEmpty()) {
                    throw new IllegalArgumentException("地址和昵称不能为空");
                }
                if (nick.contains("|")) {
                    throw new IllegalArgumentException("昵称不能包含竖线 '|' 字符（服务端协议分隔符）");
                }
                confirmed = true;
                dispose();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "端口必须是 1～65535 的整数", "输入错误", JOptionPane.WARNING_MESSAGE);
            } catch (IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "输入错误", JOptionPane.WARNING_MESSAGE);
            }
        });
        cancel.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(ok);
        pack();
        setLocationRelativeTo(owner);
    }

    public boolean isConfirmed() {
        return confirmed;
    }

    public String getHost() {
        return hostField.getText().trim();
    }

    public int getPort() {
        return Integer.parseInt(portField.getText().trim());
    }

    public String getNick() {
        return nickField.getText().trim();
    }
}
