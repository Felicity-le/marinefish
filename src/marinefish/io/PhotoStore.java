package marinefish.io;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * 照片（PPT 第 10 页）：查看照片与来源，照片仅覆盖已收录物种。
 * A 侧本地维护"鱼类 id → 本地图片路径列表"的关联，不改 Fish 八字段、不加网络命令。
 * 记录格式：id \t base64(路径1) \t base64(路径2) ...
 */
public class PhotoStore extends ExtStoreBase {

    public PhotoStore(Path file) {
        super(file);
    }

    /** 某条鱼的照片路径列表 */
    public List<Path> listByFish(String fishId) throws IOException {
        List<Path> result = new ArrayList<>();
        for (String line : readLines()) {
            String[] p = line.split("\\t", -1);
            if (p.length >= 1 && dec(p[0]).equals(fishId)) {
                for (int i = 1; i < p.length; i++) {
                    String path = dec(p[i]);
                    if (!path.isBlank()) {
                        result.add(Paths.get(path));
                    }
                }
            }
        }
        return result;
    }

    /** 替换某条鱼的照片路径列表（先移除旧记录，再写入） */
    public void setPhotos(String fishId, List<Path> photos) throws IOException {
        if (fishId == null || fishId.isBlank()) {
            throw new IllegalArgumentException("照片必须关联鱼类编号");
        }
        List<String> lines = new ArrayList<>();
        for (String line : readLines()) {
            String[] p = line.split("\\t", -1);
            if (p.length >= 1 && dec(p[0]).equals(fishId)) {
                continue;
            }
            lines.add(line);
        }
        StringBuilder sb = new StringBuilder(enc(fishId));
        if (photos != null) {
            for (Path photo : photos) {
                if (photo != null) {
                    sb.append('\t').append(enc(photo.toString()));
                }
            }
        }
        lines.add(sb.toString());
        writeLines(lines);
    }

    /** 删除某条鱼的照片关联 */
    public void clearFish(String fishId) throws IOException {
        setPhotos(fishId, null);
    }

    /** 是否有关联照片 */
    public boolean hasPhoto(String fishId) throws IOException {
        return !listByFish(fishId).isEmpty();
    }
}
