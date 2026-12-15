package marinefish.dev;

import marinefish.client.AppContext;
import marinefish.client.MainFrame;
import marinefish.io.FishFileIO;
import marinefish.model.Fish;

import javax.swing.SwingUtilities;
import java.awt.Rectangle;
import java.awt.Robot;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Paths;
import java.util.List;
import javax.imageio.ImageIO;

/** 启动界面、注入示例数据、截图，用于演示有数据时的效果。 */
public class GuiCaptureWithData {
    public static void main(String[] args) throws Exception {
        String step = args.length > 0 ? args[0] : "with-data";
        final MainFrame[] holder = new MainFrame[1];
        SwingUtilities.invokeAndWait(() -> {
            holder[0] = new MainFrame();
            holder[0].setVisible(true);
        });

        // 反射注入示例数据
        Field ctxField = MainFrame.class.getDeclaredField("ctx");
        ctxField.setAccessible(true);
        AppContext ctx = (AppContext) ctxField.get(holder[0]);
        List<Fish> fishes = FishFileIO.read(Paths.get("data/sample-fish.txt"));
        ctx.getService().setAll(fishes);
        ctx.getDocument().setPath(Paths.get("data/sample-fish.txt"));

        Method refresh = MainFrame.class.getDeclaredMethod("refreshTableFromService");
        refresh.setAccessible(true);
        SwingUtilities.invokeAndWait(() -> {
            try {
                refresh.invoke(holder[0]);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });

        Thread.sleep(1500);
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
