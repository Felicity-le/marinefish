package marinefish.io;

import marinefish.model.Fish;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/**
 * 维护当前数据文件路径与"未保存"状态（PPT 第 12 页）。
 * 写入成功后才清除未保存标记；失败时保留标记（PPT 第 20 页验收项）。
 */
public class FishDocument {

    private Path path;
    private boolean dirty;

    public Path getPath() {
        return path;
    }

    public void setPath(Path path) {
        this.path = path;
    }

    public boolean isDirty() {
        return dirty;
    }

    public void markDirty() {
        this.dirty = true;
    }

    /** 由应用主动清除未保存标记（如协作模式拉取全量后） */
    public void setDirty(boolean dirty) {
        this.dirty = dirty;
    }

    /** 写文件成功才清标记；失败时标记保持不变，并原样抛出 IOException */
    public void save(List<Fish> fishes) throws IOException {
        if (path == null) {
            throw new IOException("尚未指定保存路径，请使用“另存为”");
        }
        FishFileIO.write(path, fishes);
        this.dirty = false;
    }

    public void saveAs(Path newPath, List<Fish> fishes) throws IOException {
        FishFileIO.write(newPath, fishes);
        this.path = newPath;
        this.dirty = false;
    }
}
