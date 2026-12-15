package marinefish.dev;

import marinefish.client.FishClient;
import marinefish.client.FishResponse;
import marinefish.model.Fish;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * T6：重启服务端后鱼类数据、每条记录 version 完整磁盘恢复。
 */
public class RestartRecoveryTest {

    private static int passed = 0;

    public static void main(String[] args) throws Exception {
        int port = 16433;
        Path dataDir = Files.createTempDirectory("recovery");
        String java = System.getProperty("java.home") + "/bin/java";

        Process p1 = start(java, port, dataDir);
        Thread.sleep(1200);
        try {
            FishClient c = new FishClient("127.0.0.1", port);
            Fish f1 = new Fish("F0001", "大黄鱼", "", "石首鱼科", "近岸", 80.0, "", "来源A");
            Fish f2 = new Fish("F0002", "真鲷", "", "鲷科", "礁区", 100.0, "", "来源A");
            check(call(c.add(FishClient.newRequestId(), f1), "ADD").isOk(), "写入 F0001");
            check(call(c.add(FishClient.newRequestId(), f2), "ADD").isOk(), "写入 F0002");
            Fish up = new Fish("F0001", "大黄鱼", "", "石首鱼科", "近岸", 85.0, "", "来源A");
            check(call(c.update(FishClient.newRequestId(), up, 1), "UPDATE").getVersion() == 2, "F0001 改到 version=2");
        } finally {
            p1.destroy();
            p1.waitFor();
        }

        Process p2 = start(java, port, dataDir);
        Thread.sleep(1200);
        try {
            FishClient c = new FishClient("127.0.0.1", port);
            FishResponse list = call(c.list(), "LIST");
            check(list.isOk() && list.getList().size() == 2, "T6 重启后 2 条记录恢复");
            FishResponse.FishWithVersion r1 = list.getList().stream()
                    .filter(x -> x.getFish().getId().equals("F0001")).findFirst().orElse(null);
            check(r1 != null && r1.getVersion() == 2, "T6 F0001 version=2 恢复");
            check(r1 != null && r1.getFish().getMaxLengthCm() == 85.0, "T6 F0001 数据恢复");
            FishResponse.FishWithVersion r2 = list.getList().stream()
                    .filter(x -> x.getFish().getId().equals("F0002")).findFirst().orElse(null);
            check(r2 != null && r2.getVersion() == 1, "T6 F0002 version=1 恢复");
            System.out.println("RestartRecoveryTest 全部通过，断言数=" + passed);
        } finally {
            p2.destroy();
        }
    }

    private static Process start(String java, int port, Path dataDir) throws Exception {
        ProcessBuilder pb = new ProcessBuilder(java, "-cp", "out", "marinefish.stub.StubServer",
                String.valueOf(port), dataDir.toString());
        pb.redirectErrorStream(true);
        pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
        return pb.start();
    }

    private static FishResponse call(String raw, String cmd) {
        return FishResponse.parse(raw, cmd);
    }

    private static void check(boolean cond, String msg) {
        passed++;
        if (!cond) {
            throw new AssertionError("断言失败：" + msg);
        }
    }
}
