package marinefish.io;

import marinefish.model.Fish;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * 文本与对象之间的转换（PPT 第 15 页）：UTF-8 八列格式。
 * 读取：校验表头 → 逐行 split("\\|",-1) → 必须八列 → 构造 Fish，错误指出行号。
 * 保存：先写临时文件，再备份与原文件替换，失败保留原状态。
 */
public final class FishFileIO {

    /** 标准八列表头 */
    public static final String HEADER = "id|nameCn|latin|family|habitat|maxLengthCm|note|source";

    private FishFileIO() {
    }

    /**
     * 读取全部记录。任何一行出错即抛 IOException（不返回部分数据），
     * 调用方据此保证"全部读取成功后才替换当前资料"（PPT 第 11 页）。
     */
    public static List<Fish> read(Path path) throws IOException {
        List<Fish> result = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String header = reader.readLine();
            if (header != null) {
                String normalized = header.strip().replace("\uFEFF", "");
                if (!normalized.isEmpty() && !normalized.equals(HEADER)) {
                    throw new IOException("第 1 行表头不合法，应为：" + HEADER + "，实际：" + header);
                }
            }
            String line;
            int lineNo = 1;
            while ((line = reader.readLine()) != null) {
                lineNo++;
                if (line.isBlank()) {
                    continue;
                }
                String[] fields = line.split("\\|", -1);
                try {
                    result.add(Fish.fromColumns(fields));
                } catch (IllegalArgumentException e) {
                    throw new IOException("第 " + lineNo + " 行数据错误：" + e.getMessage(), e);
                }
            }
        }
        return result;
    }

    /** 写入全部记录（原子替换：临时文件 → 备份 → 移动） */
    public static void write(Path path, List<Fish> fishes) throws IOException {
        Path parent = path.toAbsolutePath().getParent();
        if (parent == null || !Files.exists(parent)) {
            throw new IOException("目标目录不存在：" + parent);
        }
        Path tmp = parent.resolve(path.getFileName() + ".tmp");
        try (BufferedWriter writer = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
            writer.write(HEADER);
            writer.newLine();
            for (Fish f : fishes) {
                writer.write(f.toLine());
                writer.newLine();
            }
        }
        if (Files.exists(path)) {
            Path bak = parent.resolve(path.getFileName() + ".bak");
            Files.move(path, bak, StandardCopyOption.REPLACE_EXISTING);
        }
        Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING);
    }

    /** 写出"下载完整资料"：标准八列文件（不含 version），可回到本地窗口打开 */
    public static void writePlain(Path path, List<Fish> fishes) throws IOException {
        write(path, fishes);
    }
}
