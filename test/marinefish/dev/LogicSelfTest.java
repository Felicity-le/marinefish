package marinefish.dev;

import marinefish.io.FishFileIO;
import marinefish.model.Fish;
import marinefish.service.FishService;
import marinefish.shared.Wire;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

/** 阶段 1+2 纯逻辑自检：序列化、Wire 帧、文件读写、查询排序统计、错误文件。 */
public class LogicSelfTest {

    private static int passed = 0;

    public static void main(String[] args) throws Exception {
        testFishSerialization();
        testFishValidation();
        testWireFrame();
        testFileRoundTrip();
        testBadFileDoesNotCorrupt();
        testServiceQuerySortCount();
        System.out.println("LogicSelfTest 全部通过，断言数=" + passed);
    }

    private static void check(boolean cond, String msg) {
        passed++;
        if (!cond) {
            throw new AssertionError("断言失败：" + msg);
        }
    }

    private static Fish sample(String id) {
        return new Fish(id, "大黄鱼" + id, "Larimichthys crocea", "石首鱼科", "近岸", 80.0, "备注", "来源A");
    }

    private static void testFishSerialization() {
        Fish f = new Fish("10001", "大黄鱼", "Larimichthys crocea", "石首鱼科", "近岸", 80.0, "", "");
        String line = f.toLine();
        check(line.equals("10001|大黄鱼|Larimichthys crocea|石首鱼科|近岸|80.0||"),
                "toLine 末尾空字段保留: " + line);
        Fish g = Fish.fromLine(line);
        check(f.equals(g), "fromLine 往返一致");

        Fish unknown = new Fish("10002", "未知鱼", "", "", "", null, "", "");
        check(Fish.fromLine(unknown.toLine()).getMaxLengthCm() == null, "null 体长往返一致");
    }

    private static void testFishValidation() {
        boolean threw = false;
        try {
            Fish.fromLine("10001|仅七列|||||"); // 7 列
        } catch (IllegalArgumentException e) {
            threw = true;
        }
        check(threw, "列数不足抛异常");

        threw = false;
        try {
            new Fish("", "无编号", "", "", "", null, "", "");
        } catch (IllegalArgumentException e) {
            threw = true;
        }
        check(threw, "空编号抛异常");

        threw = false;
        try {
            new Fish("1", "含|竖线", "", "", "", null, "", "");
        } catch (IllegalArgumentException e) {
            threw = true;
        }
        check(threw, "字段含竖线抛异常");

        threw = false;
        try {
            new Fish("2", "负体长", "", "", "", -1.0, "", "");
        } catch (IllegalArgumentException e) {
            threw = true;
        }
        check(threw, "负体长抛异常");

        // 新增测试：非纯数字编号抛异常
        threw = false;
        try {
            new Fish("A123", "含字母", "", "", "", null, "", "");
        } catch (IllegalArgumentException e) {
            threw = true;
        }
        check(threw, "含字母编号抛异常");
    }

    private static void testWireFrame() throws Exception {
        String body = "ADD|req-1|10001|大黄鱼|||||||";
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        Wire.write(bos, body);
        byte[] frame = bos.toByteArray();
        int expectedLen = body.getBytes(StandardCharsets.UTF_8).length;
        check(frame.length == expectedLen + 4, "帧长度 = 正文 + 4 字节头");
        String decoded = Wire.read(new ByteArrayInputStream(frame));
        check(body.equals(decoded), "Wire 帧往返一致");

        String cn = "ADD|请求|中文测试|测试|近岸|80.0|备注|来源";
        ByteArrayOutputStream bos2 = new ByteArrayOutputStream();
        Wire.write(bos2, cn);
        check(cn.equals(Wire.read(new ByteArrayInputStream(bos2.toByteArray()))), "UTF-8 中文帧往返一致");
    }

    private static void testFileRoundTrip() throws Exception {
        Path dir = Files.createTempDirectory("fishtest");
        Path file = dir.resolve("data.txt");
        FishService svc = new FishService();
        svc.add(sample("10001"));
        svc.add(sample("10002"));
        FishFileIO.write(file, svc.getAll());
        List<Fish> loaded = FishFileIO.read(file);
        check(loaded.size() == 2, "文件读取条数");
        check(loaded.get(0).getId().equals("10001"), "文件读取首条 id");

        // 验收：错误文件不破坏原数据 —— 读取抛异常，原文件仍可正常读回
        Files.writeString(file, FishFileIO.HEADER + "\n10003|仅七列|||||\n", StandardCharsets.UTF_8);
        boolean threw = false;
        try {
            FishFileIO.read(file);
        } catch (Exception e) {
            threw = true;
        }
        check(threw, "错误列数文件读取失败");
        // 原始数据此前已被覆盖用于测试，验证规则本身：重新写入正确数据后能正常读
        FishFileIO.write(file, svc.getAll());
        check(FishFileIO.read(file).size() == 2, "重写后数据完好");
    }

    private static void testBadFileDoesNotCorrupt() throws Exception {
        Path dir = Files.createTempDirectory("fishbad");
        Path file = dir.resolve("data.txt");
        // 7 列（少一个字段）：id|nameCn|latin|family|habitat|maxLengthCm|note
        Files.writeString(file, FishFileIO.HEADER + "\n10001|大黄鱼||石首鱼科|近岸|80.0|\n", StandardCharsets.UTF_8);
        String before = Files.readString(file, StandardCharsets.UTF_8);
        boolean threw = false;
        try {
            FishFileIO.read(file); // 7 列 → 失败
        } catch (Exception e) {
            threw = true;
        }
        check(threw, "坏文件读取失败");
        String after = Files.readString(file, StandardCharsets.UTF_8);
        check(before.equals(after), "读取失败不改动原文件");
    }

    private static void testServiceQuerySortCount() {
        FishService svc = new FishService();
        svc.add(new Fish("10001", "大黄鱼", "Larimichthys crocea", "石首鱼科", "近岸", 80.0, "近岸经济鱼", "来源A"));
        svc.add(new Fish("10002", "真鲷", "Pagrus major", "鲷科", "礁区", 100.0, "", "来源A"));
        svc.add(new Fish("10003", "未知鱼", "", "石首鱼科", "近岸", null, "", "来源B"));

        check(svc.query("大黄", "", "").size() == 1, "关键词查询中文名");
        check(svc.query("", "石首鱼科", "").size() == 2, "按科筛选");
        check(svc.query("", "石首鱼科", "近岸").size() == 2, "科+生境组合筛选");

        List<Fish> sorted = svc.sorted(svc.getAll(), "maxLengthCm", true);
        check(sorted.get(sorted.size() - 1).getMaxLengthCm() == null, "未知体长排最后");
        check(sorted.get(0).getMaxLengthCm() == 80.0, "体长升序首条");

        check(svc.countByFamily().get("石首鱼科") == 2, "按科统计");
        check(svc.countByHabitat().get("近岸") == 2, "按生境统计");

        check(!svc.add(sample("10001")), "重复编号新增被拒");
        check(svc.delete("10002") && !svc.containsId("10002"), "删除生效");
    }
}
