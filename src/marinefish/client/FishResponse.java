package marinefish.client;

import marinefish.model.Fish;

import java.util.ArrayList;
import java.util.List;

/**
 * 响应结构化解析（合同 §4.2）。
 * FishClient 返回原始文本，本类负责拆分成结果对象，界面据此按 code 分支处理。
 */
public final class FishResponse {

    /** 错误码枚举，对应合同错误码表 */
    public enum ErrorCode {
        VERSION, DUP_ID, NOT_FOUND, BAD_DATA, BAD_ARGS, BAD_CMD, IO, INTERNAL, UNKNOWN
    }

    /** 一条记录及其版本（LIST/GET 用） */
    public static final class FishWithVersion {
        private final Fish fish;
        private final int version;

        public FishWithVersion(Fish fish, int version) {
            this.fish = fish;
            this.version = version;
        }

        public Fish getFish() {
            return fish;
        }

        public int getVersion() {
            return version;
        }
    }

    public static final String CMD_LIST = "LIST";
    public static final String CMD_GET = "GET";
    public static final String CMD_ADD = "ADD";
    public static final String CMD_UPDATE = "UPDATE";
    public static final String CMD_DELETE = "DELETE";
    public static final String CMD_CHAT = "CHAT";

    private final boolean ok;
    private final ErrorCode errorCode;
    private final String message;
    private final String id;
    private final Integer version;
    private final Fish fish;
    private final List<FishWithVersion> list;
    private final String chatNick;
    private final String chatContent;

    private FishResponse(boolean ok, ErrorCode errorCode, String message, String id,
                         Integer version, Fish fish, List<FishWithVersion> list,
                         String chatNick, String chatContent) {
        this.ok = ok;
        this.errorCode = errorCode;
        this.message = message;
        this.id = id;
        this.version = version;
        this.fish = fish;
        this.list = list;
        this.chatNick = chatNick;
        this.chatContent = chatContent;
    }

    public boolean isOk() {
        return ok;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    public String getMessage() {
        return message;
    }

    public String getId() {
        return id;
    }

    public Integer getVersion() {
        return version;
    }

    public Fish getFish() {
        return fish;
    }

    public List<FishWithVersion> getList() {
        return list;
    }

    public String getChatNick() {
        return chatNick;
    }

    public String getChatContent() {
        return chatContent;
    }

    /**
     * 按命令类型解析原始响应。
     *
     * @param raw     客户端收到的原始响应正文
     * @param command 触发该响应的命令（LIST/GET/ADD/UPDATE/DELETE/CHAT）
     */
    public static FishResponse parse(String raw, String command) {
        if (raw == null || raw.isEmpty()) {
            return error(ErrorCode.INTERNAL, "空响应");
        }
        String firstLine = raw.lines().findFirst().orElse("");
        String[] head = firstLine.split("\\|", -1);

        if ("ERR".equals(head[0])) {
            ErrorCode code = head.length > 1 ? toErrorCode(head[1]) : ErrorCode.UNKNOWN;
            String msg = head.length > 2 ? head[2] : "";
            return error(code, msg);
        }
        if (!"OK".equals(head[0])) {
            return error(ErrorCode.INTERNAL, "无法识别的响应：" + firstLine);
        }

        switch (command) {
            case CMD_LIST:
                return parseList(raw);
            case CMD_GET:
                return parseGet(head);
            case CMD_ADD:
            case CMD_UPDATE:
                return parseWriteResult(head);
            case CMD_DELETE:
                return parseDelete(head);
            case CMD_CHAT:
                return parseChat(head);
            default:
                return error(ErrorCode.BAD_CMD, "未知命令：" + command);
        }
    }

    private static FishResponse parseList(String raw) {
        List<FishWithVersion> list = new ArrayList<>();
        String[] lines = raw.lines().toArray(String[]::new);
        for (int i = 1; i < lines.length; i++) {
            String line = lines[i].strip();
            if (line.isEmpty()) {
                continue;
            }
            String[] cols = line.split("\\|", -1);
            if (cols.length != 9) {
                return error(ErrorCode.BAD_DATA, "LIST 第 " + (i + 1) + " 行应为 9 列，实际 " + cols.length);
            }
            try {
                String[] eight = new String[8];
                System.arraycopy(cols, 0, eight, 0, 8);
                Fish fish = Fish.fromColumns(eight);
                int version = Integer.parseInt(cols[8]);
                list.add(new FishWithVersion(fish, version));
            } catch (RuntimeException e) {
                return error(ErrorCode.BAD_DATA, "LIST 第 " + (i + 1) + " 行解析失败：" + e.getMessage());
            }
        }
        return new FishResponse(true, null, null, null, null, null, list, null, null);
    }

    private static FishResponse parseGet(String[] head) {
        // OK|八列|version → 共 10 段
        if (head.length != 10) {
            return error(ErrorCode.BAD_DATA, "GET 响应应为 10 段，实际 " + head.length);
        }
        try {
            String[] eight = new String[8];
            System.arraycopy(head, 1, eight, 0, 8);
            Fish fish = Fish.fromColumns(eight);
            int version = Integer.parseInt(head[9]);
            return new FishResponse(true, null, null, fish.getId(), version, fish, null, null, null);
        } catch (RuntimeException e) {
            return error(ErrorCode.BAD_DATA, "GET 响应解析失败：" + e.getMessage());
        }
    }

    private static FishResponse parseWriteResult(String[] head) {
        // OK|id|version
        if (head.length != 3) {
            return error(ErrorCode.BAD_DATA, "写响应应为 3 段，实际 " + head.length);
        }
        try {
            int version = Integer.parseInt(head[2]);
            return new FishResponse(true, null, null, head[1], version, null, null, null, null);
        } catch (NumberFormatException e) {
            return error(ErrorCode.BAD_DATA, "版本号非法：" + head[2]);
        }
    }

    private static FishResponse parseDelete(String[] head) {
        // OK|id|DELETED
        if (head.length != 3 || !"DELETED".equals(head[2])) {
            return error(ErrorCode.BAD_DATA, "DELETE 响应格式错误");
        }
        return new FishResponse(true, null, null, head[1], null, null, null, null, null);
    }

    private static FishResponse parseChat(String[] head) {
        // OK|昵称|内容
        if (head.length != 3) {
            return error(ErrorCode.BAD_DATA, "CHAT 响应格式错误");
        }
        return new FishResponse(true, null, null, null, null, null, null, head[1], head[2]);
    }

    private static ErrorCode toErrorCode(String code) {
        try {
            return ErrorCode.valueOf(code.trim().toUpperCase());
        } catch (RuntimeException e) {
            return ErrorCode.UNKNOWN;
        }
    }

    private static FishResponse error(ErrorCode code, String message) {
        return new FishResponse(false, code, message, null, null, null, null, null, null);
    }

    /** 把错误码映射为用户可读提示（合同 §4.3 错误码表 A 的界面行为） */
    public static String friendlyMessage(ErrorCode code) {
        if (code == null) {
            return "未知错误";
        }
        switch (code) {
            case VERSION:
                return "该记录已被他人修改，请刷新后重新提交（你的输入已保留）";
            case DUP_ID:
                return "编号重复，请更换编号";
            case NOT_FOUND:
                return "记录不存在，请刷新列表";
            case BAD_DATA:
                return "数据校验失败，请检查输入";
            case BAD_ARGS:
            case BAD_CMD:
                return "协议错误（请记录日志并联系开发）";
            case IO:
                return "保存失败，未生效";
            case INTERNAL:
            default:
                return "服务端错误";
        }
    }
}
