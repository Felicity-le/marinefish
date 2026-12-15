package marinefish.dev;

import marinefish.client.MainFrame;

import javax.swing.SwingUtilities;
import java.awt.Rectangle;
import java.awt.Robot;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** 在 Xvfb 环境下启动界面并截图，用于向用户演示运行效果。 */
public class GuiCapture {
    public static void main(String[] args) throws Exception {
        String step = args.length > 0 ? args[0] : "local";
        SwingUtilities.invokeLater(() -> new MainFrame().setVisible(true));
        Thread.sleep(2500);
        Robot robot = new Robot();
        BufferedImage img = robot.createScreenCapture(new Rectangle(0, 0, 1440, 900));
        File out = new File("/workspace/marinefish/docs/screenshots/" + step + ".png");
        if (out.getParentFile() != null) {
            out.getParentFile().mkdirs();
        }
        ImageIO.write(img, "PNG", out);
        System.out.println("截图已保存：" + out.getAbsolutePath());
        System.exit(0);
    }
}
