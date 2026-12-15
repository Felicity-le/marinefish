package marinefish.io;

import java.io.IOException;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 操作记录（PPT 第 10 页）：追溯本地执行过的修改动作。
 * 记录格式：时间戳(ms) \t base64(操作) \t base64(鱼类id) \t base64(说明)
 */
public class OperationLogStore extends ExtStoreBase {

    public static final String OP_ADD = "新增";
    public static final String OP_UPDATE = "修改";
    public static final String OP_DELETE = "删除";
    public static final String OP_IMPORT = "打开";
    public static final String OP_SAVE = "保存";
    public static final String OP_DOWNLOAD = "下载";
    public static final String OP_CHAT = "聊天";

    public static final class Record {
        private final long timestamp;
        private final String operation;
        private final String fishId;
        private final String detail;

        public Record(long timestamp, String operation, String fishId, String detail) {
            this.timestamp = timestamp;
            this.operation = operation;
            this.fishId = fishId;
            this.detail = detail;
        }

        public long getTimestamp() {
            return timestamp;
        }

        public String getOperation() {
            return operation;
        }

        public String getFishId() {
            return fishId;
        }

        public String getDetail() {
            return detail;
        }

        public String getTimeText() {
            return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA).format(new Date(timestamp));
        }
    }

    public OperationLogStore(Path file) {
        super(file);
    }

    /** 读取全部记录，按时间倒序（最近在上） */
    public List<Record> listAll() throws IOException {
        List<Record> result = new ArrayList<>();
        for (String line : readLines()) {
            String[] p = line.split("\\t", -1);
            if (p.length >= 4) {
                try {
                    long ts = Long.parseLong(p[0]);
                    result.add(new Record(ts, dec(p[1]), dec(p[2]), dec(p[3])));
                } catch (NumberFormatException ignored) {
                    // 跳过坏行
                }
            }
        }
        result.sort((a, b) -> Long.compare(b.getTimestamp(), a.getTimestamp()));
        return result;
    }

    /** 追加一条记录 */
    public void log(String operation, String fishId, String detail) throws IOException {
        List<String> lines = new ArrayList<>(readLines());
        lines.add(System.currentTimeMillis() + "\t" + enc(operation) + "\t"
                + enc(fishId == null ? "" : fishId) + "\t" + enc(detail == null ? "" : detail));
        writeLines(lines);
    }

    /** 清空记录 */
    public void clear() throws IOException {
        writeLines(new ArrayList<>());
    }
}
