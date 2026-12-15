package marinefish.dev;

import marinefish.client.FishClient;
import marinefish.client.FishResponse;
import marinefish.model.Fish;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * 阶段 8 端到端集成测试：真实 FishClient ↔ StubServer。
 * 覆盖合同测试用例 T1/T2/T3/T4/T5/T11 + 聊天回显 + 幂等确认。
 * 需先启动 StubServer（main 方法会自行 fork 一个进程）。
 */
public class IntegrationTest {

    private static int passed = 0;
    private static FishClient client;

    public static void main(String[] args) throws Exception {
        int port = 16432;
        Path dataDir = Files.createTempDirectory("stubdata");

        // 启动测试桩进程
        String java = System.getProperty("java.home") + "/bin/java";
        ProcessBuilder pb = new ProcessBuilder(java, "-cp", "out", "marinefish.stub.StubServer",
                String.valueOf(port), dataDir.toString());
        pb.redirectErrorStream(true);
        pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
        Process process = pb.start();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> process.destroy()));
        Thread.sleep(1200);

        try {
            client = new FishClient("127.0.0.1", port);
            testT1ListEmpty();
            String reqAdd = testT2AndT3AddUpdate();
            testT4VersionConflict();
            testT5Idempotency(reqAdd);
            testT11NegativeVersion();
            testChatEcho();
            testListAfterWrites();
            System.out.println("IntegrationTest 全部通过，断言数=" + passed);
        } finally {
            process.destroy();
        }
    }

    private static void check(boolean cond, String msg) {
        passed++;
        if (!cond) {
            throw new AssertionError("断言失败：" + msg);
        }
    }

    private static FishResponse call(String raw, String cmd) {
        return FishResponse.parse(raw, cmd);
    }

    private static void testT1ListEmpty() throws Exception {
        FishResponse r = call(client.list(), FishResponse.CMD_LIST);
        check(r.isOk(), "T1 LIST 空库成功");
        check(r.getList().isEmpty(), "T1 空库返回 0 条");
    }

    private static String testT2AndT3AddUpdate() throws Exception {
        Fish f = new Fish("10001", "大黄鱼", "Larimichthys crocea", "石首鱼科", "近岸", 80.0, "备注", "来源A");
        String reqId = FishClient.newRequestId();
        FishResponse add = call(client.add(reqId, f), FishResponse.CMD_ADD);
        check(add.isOk() && add.getVersion() == 1, "ADD 成功且 version=1");

        FishResponse dup = call(client.add(FishClient.newRequestId(), f), FishResponse.CMD_ADD);
        check(!dup.isOk() && dup.getErrorCode() == FishResponse.ErrorCode.DUP_ID, "T2 重复编号 → DUP_ID");

        Fish updated = new Fish("10001", "大黄鱼", "Larimichthys crocea", "石首鱼科", "近岸", 90.0, "改", "来源A");
        FishResponse up = call(client.update(FishClient.newRequestId(), updated, 1), FishResponse.CMD_UPDATE);
        check(up.isOk() && up.getVersion() == 2, "T3 UPDATE 正确版本 → version=2");

        FishResponse get = call(client.get("10001"), FishResponse.CMD_GET);
        check(get.isOk() && get.getFish().getMaxLengthCm() == 90.0 && get.getVersion() == 2, "GET 验证更新后数据");
        return reqId;
    }

    private static void testT4VersionConflict() throws Exception {
        Fish stale = new Fish("10001", "大黄鱼", "", "石首鱼科", "近岸", 80.0, "", "");
        FishResponse r = call(client.update(FishClient.newRequestId(), stale, 1), FishResponse.CMD_UPDATE);
        check(!r.isOk() && r.getErrorCode() == FishResponse.ErrorCode.VERSION, "T4 旧版本 → VERSION");
    }

    private static void testT5Idempotency(String addRequestId) throws Exception {
        Fish f = new Fish("10002", "真鲷", "Pagrus major", "鲷科", "礁区", 100.0, "", "来源A");
        String reqId = FishClient.newRequestId();
        FishResponse first = call(client.add(reqId, f), FishResponse.CMD_ADD);
        check(first.isOk(), "T5 首次 ADD 成功");

        FishResponse second = call(client.add(reqId, f), FishResponse.CMD_ADD);
        check(second.isOk() && second.getVersion() == first.getVersion(),
                "T5 重发相同 requestId → 原回执，version 一致");

        FishResponse list = call(client.list(), FishResponse.CMD_LIST);
        long count = list.getList().stream().filter(x -> x.getFish().getId().equals("10002")).count();
        check(count == 1, "T5 幂等后数据只新增一条，业务只执行一次");
    }

    private static void testT11NegativeVersion() throws Exception {
        Fish f = new Fish("10001", "大黄鱼", "", "石首鱼科", "近岸", 80.0, "", "");
        FishResponse r = call(client.update(FishClient.newRequestId(), f, -1), FishResponse.CMD_UPDATE);
        check(!r.isOk() && r.getErrorCode() == FishResponse.ErrorCode.BAD_ARGS, "T11 version 负数 → BAD_ARGS");
    }

    private static void testChatEcho() throws Exception {
        FishResponse r = call(client.chat("组员A", "你好组员B"), FishResponse.CMD_CHAT);
        check(r.isOk() && "组员A".equals(r.getChatNick()) && "你好组员B".equals(r.getChatContent()),
                "CHAT 回显正确");
    }

    private static void testListAfterWrites() throws Exception {
        FishResponse r = call(client.list(), FishResponse.CMD_LIST);
        check(r.isOk() && r.getList().size() == 2, "最终 LIST 返回 2 条");
        check(r.getList().get(0).getVersion() == 2, "10001 版本为 2");
    }
}
