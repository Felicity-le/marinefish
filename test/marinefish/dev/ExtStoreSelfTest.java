package marinefish.dev;

import marinefish.io.AnnotationStore;
import marinefish.io.OperationLogStore;
import marinefish.io.PhotoStore;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** 阶段 8 自检：批注/操作记录/照片本地存储 + 特殊字符转义 + 磁盘恢复 */
public class ExtStoreSelfTest {

    private static int passed = 0;

    public static void main(String[] args) throws Exception {
        Path dir = Files.createTempDirectory("extstore");

        // 批注：含 | 与换行的特殊字符也要正确往返
        AnnotationStore ann = new AnnotationStore(dir.resolve("ann.txt"));
        ann.add("10001", "组员A", "含|竖线与\n换行的批注");
        ann.add("10001", "组员B", "第二条批注");
        ann.add("10002", "组员A", "别的鱼");
        check(ann.listByFish("10001").size() == 2, "按鱼查批注条数");
        check(ann.listByFish("10001").get(0).getContent().equals("含|竖线与\n换行的批注"), "批注特殊字符往返");
        ann.clearFish("10001");
        check(ann.listByFish("10001").isEmpty(), "清空批注");
        check(ann.count() == 1, "清空后其余保留");

        // 操作记录
        OperationLogStore log = new OperationLogStore(dir.resolve("log.txt"));
        log.log(OperationLogStore.OP_ADD, "10001", "新增 大黄鱼");
        log.log(OperationLogStore.OP_UPDATE, "10001", "修改体长");
        check(log.listAll().size() == 2, "操作记录条数");
        check(log.listAll().get(0).getOperation().equals(OperationLogStore.OP_UPDATE), "最近记录在前");

        // 照片
        PhotoStore photos = new PhotoStore(dir.resolve("photos.txt"));
        Path p1 = dir.resolve("a.png");
        Path p2 = dir.resolve("b.jpg");
        photos.setPhotos("10001", Arrays.asList(p1, p2));
        check(photos.hasPhoto("10001"), "有照片");
        check(photos.listByFish("10001").size() == 2, "照片路径条数");
        photos.setPhotos("10001", new ArrayList<>(Arrays.asList(p1)));
        check(photos.listByFish("10001").size() == 1, "替换照片列表");
        photos.clearFish("10001");
        check(!photos.hasPhoto("10001"), "清空照片");

        System.out.println("ExtStoreSelfTest 全部通过，断言数=" + passed);
    }

    private static void check(boolean cond, String msg) {
        passed++;
        if (!cond) {
            throw new AssertionError("断言失败：" + msg);
        }
    }
}
