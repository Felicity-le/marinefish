package marinefish;

import marinefish.client.MainFrame;

import javax.swing.SwingUtilities;

/**
 * 本地入口（PPT 第 12 页）： marinefish.Main
 * 服务端入口为 marinefish.ServerMain（由组员 B 负责，不在 A 侧代码内）。
 */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new MainFrame().setVisible(true));
    }
}
