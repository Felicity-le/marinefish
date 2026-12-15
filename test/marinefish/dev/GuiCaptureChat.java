package marinefish.dev;

import marinefish.client.AppContext;
import marinefish.client.ChatDialog;
import marinefish.client.FishClient;
import marinefish.client.MainFrame;

import javax.swing.SwingUtilities;
import java.awt.Rectangle;
import java.awt.Robot;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Field;
import javax.imageio.ImageIO;

/** 演示聊天：打开聊天窗口，由"组员B"发消息，长连接接收后截图。 */
public class GuiCaptureChat {
    public static void main(String[] args) throws Exception {
        final MainFrame[] holder = new MainFrame[1];
        SwingUtilities.invokeAndWait(() -> {
            holder[0] = new MainFrame();
            holder[0].setVisible(true);
        });

        Field ctxField = MainFrame.class.getDeclaredField("ctx");
        ctxField.setAccessible(true);
        AppContext ctx = (AppContext) ctxField.get(holder[0]);
        ctx.connect("127.0.0.1", 63042, "组员A");

        final ChatDialog[] chat = new ChatDialog[1];
        SwingUtilities.invokeAndWait(() -> {
            chat[0] = new ChatDialog(holder[0], ctx);
            chat[0].setVisible(true);
        });

        // 让长连接建立（测试桩需 1500ms 超时判定，留足时间）
        Thread.sleep(2500);
        // 模拟组员B从另一个客户端发送消息
        FishClient b = new FishClient("127.0.0.1", 63042);
        b.chat("组员B", "组员A你好，我来更新这条鱼的资料了");
        b.chat("组员B", "收到后请刷新看看版本变化");
        Thread.sleep(1500);

        Robot robot = new Robot();
        BufferedImage img = robot.createScreenCapture(new Rectangle(0, 0, 1440, 900));
        File out = new File("/workspace/marinefish/docs/screenshots/chat.png");
        if (out.getParentFile() != null) {
            out.getParentFile().mkdirs();
        }
        ImageIO.write(img, "PNG", out);
        System.out.println("聊天截图已保存");
        System.exit(0);
    }
}
