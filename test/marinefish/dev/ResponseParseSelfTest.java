package marinefish.dev;

import marinefish.client.FishResponse;

/** 阶段 3 自检：响应解析器对 LIST/GET/ADD/UPDATE/DELETE/CHAT 及全部错误码分支。 */
public class ResponseParseSelfTest {

    private static int passed = 0;

    public static void main(String[] args) {
        // LIST 多行（含 CRLF）
        String listRaw = "OK\r\n"
                + "F0001|大黄鱼|Larimichthys crocea|石首鱼科|近岸|80.0|||1\r\n"
                + "F0002|真鲷|Pagrus major|鲷科|礁区|100.0|||2\r\n";
        FishResponse lr = FishResponse.parse(listRaw, FishResponse.CMD_LIST);
        check(lr.isOk() && lr.getList().size() == 2, "LIST 行数");
        check(lr.getList().get(0).getFish().getId().equals("F0001"), "LIST 首条 id");
        check(lr.getList().get(1).getVersion() == 2, "LIST 第二版本");

        // GET 八列 + version = 10 段
        FishResponse gr = FishResponse.parse("OK|F0001|大黄鱼|Larimichthys crocea|石首鱼科|近岸|80.0|||3", FishResponse.CMD_GET);
        check(gr.isOk() && gr.getFish().getNameCn().equals("大黄鱼") && gr.getVersion() == 3, "GET 解析");

        // ADD / UPDATE
        FishResponse ar = FishResponse.parse("OK|F0001|1", FishResponse.CMD_ADD);
        check(ar.isOk() && ar.getVersion() == 1, "ADD 解析");
        FishResponse ur = FishResponse.parse("OK|F0001|4", FishResponse.CMD_UPDATE);
        check(ur.isOk() && ur.getVersion() == 4, "UPDATE 解析");

        // DELETE
        FishResponse dr = FishResponse.parse("OK|F0001|DELETED", FishResponse.CMD_DELETE);
        check(dr.isOk() && "F0001".equals(dr.getId()), "DELETE 解析");

        // CHAT
        FishResponse cr = FishResponse.parse("OK|组员B|你好", FishResponse.CMD_CHAT);
        check(cr.isOk() && "组员B".equals(cr.getChatNick()) && "你好".equals(cr.getChatContent()), "CHAT 解析");

        // 错误码全分支
        checkCode("ERR|VERSION|过期", FishResponse.ErrorCode.VERSION);
        checkCode("ERR|DUP_ID|重复", FishResponse.ErrorCode.DUP_ID);
        checkCode("ERR|NOT_FOUND|无", FishResponse.ErrorCode.NOT_FOUND);
        checkCode("ERR|BAD_DATA|字段", FishResponse.ErrorCode.BAD_DATA);
        checkCode("ERR|BAD_ARGS|参数", FishResponse.ErrorCode.BAD_ARGS);
        checkCode("ERR|BAD_CMD|命令", FishResponse.ErrorCode.BAD_CMD);
        checkCode("ERR|IO|写盘", FishResponse.ErrorCode.IO);
        checkCode("ERR|INTERNAL|异常", FishResponse.ErrorCode.INTERNAL);

        System.out.println("ResponseParseSelfTest 全部通过，断言数=" + passed);
    }

    private static void checkCode(String raw, FishResponse.ErrorCode expected) {
        FishResponse r = FishResponse.parse(raw, FishResponse.CMD_ADD);
        check(!r.isOk() && r.getErrorCode() == expected, "错误码 " + expected + " 解析");
    }

    private static void check(boolean cond, String msg) {
        passed++;
        if (!cond) {
            throw new AssertionError("断言失败：" + msg);
        }
    }
}
