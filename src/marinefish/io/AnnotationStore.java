package marinefish.io;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 批注（PPT 第 10 页）：按鱼类 id 写批注，可追溯作者与时间。
 * A 侧本地持久化，不改 Fish 八字段、不占用网络命令。
 * 记录格式：id \t base64(作者) \t base64(内容) \t 时间戳(ms)
 */
public class AnnotationStore extends ExtStoreBase {

    public static final class Annotation {
        private final String fishId;
        private final String author;
        private final String content;
        private final long timestamp;

        public Annotation(String fishId, String author, String content, long timestamp) {
            this.fishId = fishId;
            this.author = author;
            this.content = content;
            this.timestamp = timestamp;
        }

        public String getFishId() {
            return fishId;
        }

        public String getAuthor() {
            return author;
        }

        public String getContent() {
            return content;
        }

        public long getTimestamp() {
            return timestamp;
        }
    }

    public AnnotationStore(Path file) {
        super(file);
    }

    /** 读取全部批注 */
    public List<Annotation> listAll() throws IOException {
        List<Annotation> result = new ArrayList<>();
        for (String line : readLines()) {
            String[] p = line.split("\\t", -1);
            if (p.length >= 4) {
                long ts;
                try {
                    ts = Long.parseLong(p[3]);
                } catch (NumberFormatException e) {
                    continue;
                }
                result.add(new Annotation(dec(p[0]), dec(p[1]), dec(p[2]), ts));
            }
        }
        return result;
    }

    /** 某条鱼的批注，按时间升序 */
    public List<Annotation> listByFish(String fishId) throws IOException {
        List<Annotation> result = new ArrayList<>();
        for (Annotation a : listAll()) {
            if (a.getFishId().equals(fishId)) {
                result.add(a);
            }
        }
        result.sort((a, b) -> Long.compare(a.getTimestamp(), b.getTimestamp()));
        return result;
    }

    /** 新增一条批注 */
    public void add(String fishId, String author, String content) throws IOException {
        if (fishId == null || fishId.isBlank()) {
            throw new IllegalArgumentException("批注必须关联鱼类编号");
        }
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("批注内容不能为空");
        }
        List<String> lines = new ArrayList<>(readLines());
        lines.add(enc(fishId) + "\t" + enc(author) + "\t" + enc(content) + "\t" + System.currentTimeMillis());
        writeLines(lines);
    }

    /** 删除某条鱼的全部批注 */
    public void clearFish(String fishId) throws IOException {
        List<String> kept = new ArrayList<>();
        for (String line : readLines()) {
            String[] p = line.split("\\t", -1);
            if (p.length >= 1 && !dec(p[0]).equals(fishId)) {
                kept.add(line);
            }
        }
        writeLines(kept);
    }

    /** 批注总数 */
    public int count() throws IOException {
        return listAll().size();
    }

    public List<Annotation> unmodifiable(List<Annotation> list) {
        return Collections.unmodifiableList(list);
    }
}
