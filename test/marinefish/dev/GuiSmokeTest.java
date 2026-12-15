package marinefish.dev;

import marinefish.client.MainFrame;

import javax.swing.SwingUtilities;

/** GUI 冒烟测试：在显示环境中构造主窗口并显示后立刻关闭，验证无运行时构造异常。 */
public class GuiSmokeTest {
    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            MainFrame frame = new MainFrame();
            frame.pack();
            frame.dispose();
        });
        System.out.println("GuiSmokeTest 通过：主窗口构造与布局无异常");
    }
}
