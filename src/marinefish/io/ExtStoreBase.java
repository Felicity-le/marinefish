package marinefish.io;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/**
 * 本地扩展存储基类（批注/操作记录/照片共用）。
 * 每行以 TAB 分隔，文本字段用 Base64 编码，规避 | 与换行冲突。
 * 写入采用临时文件→备份→替换，失败保留原状态（与 FishFileIO 一致）。
 */
abstract class ExtStoreBase {

    protected static final Base64.Encoder ENC = Base64.getEncoder();
    protected static final Base64.Decoder DEC = Base64.getDecoder();

    private final Path file;

    protected ExtStoreBase(Path file) {
        this.file = file;
    }

    protected Path getFile() {
        return file;
    }

    /** 读取所有原始行（跳过空行），失败抛 IOException */
    protected List<String> readLines() throws IOException {
        List<String> lines = new ArrayList<>();
        if (!Files.exists(file)) {
            return lines;
        }
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.isBlank()) {
                    lines.add(line);
                }
            }
        }
        return lines;
    }

    /** 原子写入所有行 */
    protected void writeLines(List<String> lines) throws IOException {
        Path parent = file.toAbsolutePath().getParent();
        if (parent == null || !Files.exists(parent)) {
            Files.createDirectories(parent);
        }
        Path tmp = parent.resolve(file.getFileName() + ".tmp");
        try (BufferedWriter writer = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
            for (String line : lines) {
                writer.write(line);
                writer.newLine();
            }
        }
        if (Files.exists(file)) {
            Path bak = parent.resolve(file.getFileName() + ".bak");
            Files.move(file, bak, StandardCopyOption.REPLACE_EXISTING);
        }
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
    }

    protected static String enc(String s) {
        byte[] bytes = s == null ? new byte[0] : s.getBytes(StandardCharsets.UTF_8);
        return ENC.encodeToString(bytes);
    }

    protected static String dec(String s) {
        if (s == null || s.isEmpty()) {
            return "";
        }
        return new String(DEC.decode(s), StandardCharsets.UTF_8);
    }
}
