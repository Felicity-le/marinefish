package marinefish.client;

import marinefish.io.AnnotationStore;
import marinefish.io.FishDocument;
import marinefish.io.OperationLogStore;
import marinefish.io.PhotoStore;
import marinefish.model.Fish;
import marinefish.service.FishService;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 应用状态中心：本地模式 / 协作模式共用同一份工作数据与业务服务。
 * 本地模式走 FishDocument + FishFileIO；协作模式走 FishClient + versionMap。
 */
public class AppContext {

    public enum Mode {
        LOCAL("本地模式"), COLLAB("协作模式");

        private final String label;

        Mode(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    private final FishService service = new FishService();
    private final FishDocument document = new FishDocument();
    private final Map<String, Integer> versionMap = new LinkedHashMap<>();

    private final AnnotationStore annotationStore;
    private final OperationLogStore operationLogStore;
    private final PhotoStore photoStore;

    private Mode mode = Mode.LOCAL;
    private String host = "127.0.0.1";
    private int port = 63042;
    private String nick = "组员A";
    private FishClient client;
    private ChatPushReceiver chatReceiver;

    public AppContext() {
        Path base = Paths.get("client-data");
        this.annotationStore = new AnnotationStore(base.resolve("annotations.txt"));
        this.operationLogStore = new OperationLogStore(base.resolve("operations.txt"));
        this.photoStore = new PhotoStore(base.resolve("photos.txt"));
    }

    public FishService getService() {
        return service;
    }

    public FishDocument getDocument() {
        return document;
    }

    public Map<String, Integer> getVersionMap() {
        return versionMap;
    }

    public AnnotationStore getAnnotationStore() {
        return annotationStore;
    }

    public OperationLogStore getOperationLogStore() {
        return operationLogStore;
    }

    public PhotoStore getPhotoStore() {
        return photoStore;
    }

    public Mode getMode() {
        return mode;
    }

    public boolean isCollab() {
        return mode == Mode.COLLAB;
    }

    public String getHost() {
        return host;
    }

    public int getPort() {
        return port;
    }

    public String getNick() {
        return nick;
    }

    public FishClient getClient() {
        return client;
    }

    public ChatPushReceiver getChatReceiver() {
        return chatReceiver;
    }

    /** 切换到协作模式并创建客户端（不建立长连接，由调用方决定） */
    public void connect(String host, int port, String nick) {
        this.host = host;
        this.port = port;
        this.nick = nick == null || nick.isBlank() ? "组员A" : nick;
        this.client = new FishClient(this.host, this.port);
        this.mode = Mode.COLLAB;
    }

    /** 断开协作模式，回到本地工作数据 */
    public void disconnect() {
        if (chatReceiver != null) {
            chatReceiver.shutdown();
            chatReceiver = null;
        }
        client = null;
        mode = Mode.LOCAL;
        versionMap.clear();
    }

    public void setChatReceiver(ChatPushReceiver chatReceiver) {
        this.chatReceiver = chatReceiver;
    }

    /** 用 LIST 返回的全量数据替换本地工作数据，并同步版本映射 */
    public void applyList(List<FishResponse.FishWithVersion> items) {
        List<Fish> fishes = new java.util.ArrayList<>();
        Map<String, Integer> fresh = new LinkedHashMap<>();
        for (FishResponse.FishWithVersion item : items) {
            fishes.add(item.getFish());
            fresh.put(item.getFish().getId(), item.getVersion());
        }
        service.setAll(fishes);
        versionMap.clear();
        versionMap.putAll(fresh);
        document.setDirty(false);
    }

    /** 本地新增/修改/删除后调用：标记未保存 */
    public void markLocalChanged() {
        document.markDirty();
    }

    /** 收到写操作成功回执后更新本地版本映射 */
    public void applyWriteSuccess(String id, int newVersion) {
        versionMap.put(id, newVersion);
    }

    /** 读取某条记录的当前版本（协作模式提交用） */
    public int versionOf(String id) {
        Integer v = versionMap.get(id);
        return v == null ? 1 : v;
    }

    /** 关闭时清理长连接 */
    public void shutdown() {
        if (chatReceiver != null) {
            chatReceiver.shutdown();
            chatReceiver = null;
        }
    }

    /** 日志快捷方法，写失败只打印不影响主业务 */
    public void logSafe(String op, String fishId, String detail) {
        try {
            operationLogStore.log(op, fishId, detail);
        } catch (IOException e) {
            System.err.println("操作记录写入失败：" + e.getMessage());
        }
    }
}
