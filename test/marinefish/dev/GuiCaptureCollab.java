package marinefish.dev;

import marinefish.client.AppContext;
import marinefish.client.FishResponse;
import marinefish.client.MainFrame;

import javax.swing.JTable;
import javax.swing.SwingUtilities;
import java.awt.Rectangle;
import java.awt.Robot;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Field;
import javax.imageio.ImageIO;

/** 演示协作模式：连接测试桩并拉取数据、选中首行，截图。 */
public class GuiCaptureCollab {
    public static void main(String[] args) throws Exception {
        final MainFrame[] holder = new MainFrame[1];
        SwingUtilities.invokeAndWait(() -> {
            holder[0] = new MainFrame();
            holder[0].setVisible(true);
        });

        // 反射连接协作模式并拉取数据
        Field ctxField = MainFrame.class.getDeclaredField("ctx");
        ctxField.setAccessible(true);
        AppContext ctx = (AppContext) ctxField.get(holder[0]);
        ctx.connect("127.0.0.1", 63042, "组员A");
        String raw = ctx.getClient().list();
        FishResponse resp = FishResponse.parse(raw, FishResponse.CMD_LIST);
        ctx.applyList(resp.getList());

        Field tableField = MainFrame.class.getDeclaredField("table");
        tableField.setAccessible(true);
        JTable table = (JTable) tableField.get(holder[0]);

        SwingUtilities.invokeAndWait(() -> {
            MethodHolder.invokeRefresh(holder[0]);
            if (table.getRowCount() > 0) {
                table.setRowSelectionInterval(0, 0);
            }
        });

        Thread.sleep(1500);
        Robot robot = new Robot();
        BufferedImage img = robot.createScreenCapture(new Rectangle(0, 0, 1440, 900));
        File out = new File("/workspace/marinefish/docs/screenshots/collab.png");
        if (out.getParentFile() != null) {
            out.getParentFile().mkdirs();
        }
        ImageIO.write(img, "PNG", out);
        System.out.println("协作模式截图已保存，拉取记录数=" + resp.getList().size());
        System.exit(0);
    }

    static class MethodHolder {
        static void invokeRefresh(MainFrame f) {
            try {
                java.lang.reflect.Method m = MainFrame.class.getDeclaredMethod("refreshTableFromService");
                m.setAccessible(true);
                m.invoke(f);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }
    }
}
