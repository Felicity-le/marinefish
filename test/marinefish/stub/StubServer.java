package marinefish.stub;

import marinefish.io.FishFileIO;
import marinefish.model.Fish;
import marinefish.model.FishRules;
import marinefish.shared.Wire;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 临时测试桩服务端（仅用于 A 侧独立联调，不属于正式交付的组员 B 代码）。
 * 严格按接口合同 v1.1 实现：普通命令会话（一问一答）、聊天长连接广播、
 * 版本校验、requestId 幂等、错误码、磁盘持久化。
 *
 * 启动：java marinefish.stub.StubServer 63042 ./server-data
 */
public class StubServer {

    /** 一条记录及其版本 */
    private static final class Record {
        Fish fish;
        int version;

        Record(Fish fish, int version) {
            this.fish = fish;
            this.version = version;
        }
    }

    private final int port;
    private final Path dataDir;
    private final Map<String, Record> store = new ConcurrentHashMap<>();
    /** requestId → 原始成功回执（写操作幂等） */
    private final Map<String, String> idempotency = new ConcurrentHashMap<>();
    /** 聊天长连接 */
    private final List<Socket> broadcastSockets = new CopyOnWriteArrayList<>();
    private final ExecutorService pool = Executors.newCachedThreadPool();
    private volatile boolean running = true;
    private volatile boolean diskReadOnly = false;

    public StubServer(int port, Path dataDir) {
        this.port = port;
        this.dataDir = dataDir;
    }

    /** 模拟写盘失败（用于 T8） */
    public void setDiskReadOnly(boolean readOnly) {
        this.diskReadOnly = readOnly;
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.err.println("用法：java marinefish.stub.StubServer <port> <dataDir> [--readonly]");
            System.exit(1);
        }
        int port = Integer.parseInt(args[0]);
        Path dataDir = Paths.get(args[1]);
        StubServer server = new StubServer(port, dataDir);
        if (args.length >= 3 && "--readonly".equals(args[2])) {
            server.setDiskReadOnly(true);
        }
        server.start();
    }

    public void start() throws IOException {
        Files.createDirectories(dataDir);
        loadFromDisk();
        try (ServerSocket serverSocket = new ServerSocket()) {
            serverSocket.bind(new InetSocketAddress(port));
            System.out.println("[StubServer] 监听 " + port + "，数据目录 " + dataDir.toAbsolutePath());
            while (running) {
                try {
                    Socket client = serverSocket.accept();
                    pool.execute(() -> handleConnection(client));
                } catch (IOException e) {
                    if (running) {
                        System.err.println("[StubServer] accept 失败：" + e.getMessage());
                    }
                }
            }
        }
    }

    private void handleConnection(Socket socket) {
        try {
            socket.setSoTimeout(1500); // 短超时识别长连接
            InputStream in = socket.getInputStream();
            OutputStream out = socket.getOutputStream();

            String request;
            try {
                request = Wire.read(in);
            } catch (SocketTimeoutException e) {
                // 超时未发请求 → 判定为聊天长连接，登记并等待推送
                registerBroadcast(socket);
                return;
            }
            if (request == null || request.isEmpty()) {
                socket.close();
                return;
            }

            String response = dispatch(request);
            Wire.write(out, response);
        } catch (Exception e) {
            System.err.println("[StubServer] 处理连接异常：" + e.getMessage());
            try {
                Wire.write(socket.getOutputStream(), "ERR|INTERNAL|" + safe(e.getMessage()));
            } catch (Exception ignored) {
                // 忽略二次异常
            }
        } finally {
            try {
                socket.close();
            } catch (IOException ignored) {
                // 忽略
            }
        }
    }

    /** 长连接：保持打开，推送失败时移除 */
    private void registerBroadcast(Socket socket) {
        broadcastSockets.add(socket);
        try {
            socket.setSoTimeout(0);
            // 保持线程存活，直到连接断开或服务端关闭
            while (running && !socket.isClosed()) {
                Thread.sleep(500);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception ignored) {
            // 忽略
        } finally {
            broadcastSockets.remove(socket);
            try {
                socket.close();
            } catch (IOException ignored) {
                // 忽略
            }
        }
    }

    private String dispatch(String request) {
        String[] parts = request.split("\\|", -1);
        String cmd = parts[0];
        try {
            switch (cmd) {
                case "LIST": return doList();
                case "GET": return doGet(parts);
                case "ADD": return doAdd(parts);
                case "UPDATE": return doUpdate(parts);
                case "DELETE": return doDelete(parts);
                case "CHAT": return doChat(parts);
                default: return "ERR|BAD_CMD|未知命令";
            }
        } catch (RuntimeException e) {
            return "ERR|INTERNAL|" + safe(e.getMessage());
        }
    }

    private String doList() {
        StringBuilder sb = new StringBuilder("OK");
        for (Map.Entry<String, Record> e : sortedEntries()) {
            sb.append('\n').append(e.getValue().fish.toLine())
                    .append('|').append(e.getValue().version);
        }
        return sb.toString();
    }

    private String doGet(String[] parts) {
        if (parts.length != 2) {
            return "ERR|BAD_ARGS|GET 参数错误";
        }
        Record r = store.get(parts[1]);
        if (r == null) {
            return "ERR|NOT_FOUND|记录不存在";
        }
        return "OK|" + r.fish.toLine() + "|" + r.version;
    }

    private String doAdd(String[] parts) {
        // ADD|requestId|id|nameCn|latin|family|habitat|maxLengthCm|note|source  = 10 段
        if (parts.length != 10) {
            return "ERR|BAD_ARGS|ADD 参数应为 10 段";
        }
        String requestId = parts[1];
        String cached = idempotency.get(requestId);
        if (cached != null) {
            return cached;
        }
        String fishId = parts[2];
        if (store.containsKey(fishId)) {
            return "ERR|DUP_ID|编号已存在";
        }
        Fish fish;
        try {
            fish = Fish.fromColumns(new String[]{
                    parts[2], parts[3], parts[4], parts[5], parts[6], parts[7], parts[8], parts[9]
            });
        } catch (IllegalArgumentException e) {
            return "ERR|BAD_DATA|" + safe(e.getMessage());
        }
        store.put(fishId, new Record(fish, 1));
        if (!persist()) {
            store.remove(fishId);
            return "ERR|IO|写盘失败";
        }
        String response = "OK|" + fishId + "|1";
        idempotency.put(requestId, response);
        return response;
    }

    private String doUpdate(String[] parts) {
        // UPDATE|requestId|locId|version|id|nameCn|latin|family|habitat|maxLengthCm|note|source = 12 段
        if (parts.length != 12) {
            return "ERR|BAD_ARGS|UPDATE 参数应为 12 段";
        }
        String requestId = parts[1];
        String cached = idempotency.get(requestId);
        if (cached != null) {
            return cached;
        }
        String locId = parts[2];
        int submittedVersion;
        try {
            submittedVersion = Integer.parseInt(parts[3]);
        } catch (NumberFormatException e) {
            return "ERR|BAD_ARGS|version 非法";
        }
        if (submittedVersion < 0) {
            return "ERR|BAD_ARGS|version 不能为负数";
        }
        // 双 id 校验
        if (!locId.equals(parts[4])) {
            return "ERR|BAD_ARGS|定位 id 与记录 id 不一致";
        }
        Record existing = store.get(locId);
        if (existing == null) {
            return "ERR|NOT_FOUND|记录不存在";
        }
        if (submittedVersion != existing.version) {
            return "ERR|VERSION|版本不一致";
        }
        Fish fish;
        try {
            fish = Fish.fromColumns(new String[]{
                    parts[4], parts[5], parts[6], parts[7], parts[8], parts[9], parts[10], parts[11]
            });
        } catch (IllegalArgumentException e) {
            return "ERR|BAD_DATA|" + safe(e.getMessage());
        }
        int newVersion = existing.version + 1;
        Fish oldFish = existing.fish;
        existing.fish = fish;
        existing.version = newVersion;
        if (!persist()) {
            existing.fish = oldFish;
            existing.version = newVersion - 1;
            return "ERR|IO|写盘失败";
        }
        String response = "OK|" + locId + "|" + newVersion;
        idempotency.put(requestId, response);
        return response;
    }

    private String doDelete(String[] parts) {
        // DELETE|requestId|id|version = 4 段
        if (parts.length != 4) {
            return "ERR|BAD_ARGS|DELETE 参数应为 4 段";
        }
        String requestId = parts[1];
        String cached = idempotency.get(requestId);
        if (cached != null) {
            return cached;
        }
        String id = parts[2];
        int submittedVersion;
        try {
            submittedVersion = Integer.parseInt(parts[3]);
        } catch (NumberFormatException e) {
            return "ERR|BAD_ARGS|version 非法";
        }
        if (submittedVersion < 0) {
            return "ERR|BAD_ARGS|version 不能为负数";
        }
        Record existing = store.get(id);
        if (existing == null) {
            return "ERR|NOT_FOUND|记录不存在";
        }
        if (submittedVersion != existing.version) {
            return "ERR|VERSION|版本不一致";
        }
        store.remove(id);
        if (!persist()) {
            store.put(id, existing);
            return "ERR|IO|写盘失败";
        }
        String response = "OK|" + id + "|DELETED";
        idempotency.put(requestId, response);
        return response;
    }

    private String doChat(String[] parts) {
        // CHAT|昵称|内容 = 3 段
        if (parts.length != 3) {
            return "ERR|BAD_ARGS|CHAT 参数错误";
        }
        String nick = parts[1];
        String content = parts[2];
        // 广播给所有长连接（推送失败不影响主业务）
        for (Socket s : broadcastSockets) {
            try {
                Wire.write(s.getOutputStream(), "CHAT_PUSH|" + nick + "|" + content);
            } catch (Exception e) {
                broadcastSockets.remove(s);
                try {
                    s.close();
                } catch (IOException ignored) {
                    // 忽略
                }
            }
        }
        return "OK|" + nick + "|" + content;
    }

    private List<Map.Entry<String, Record>> sortedEntries() {
        List<Map.Entry<String, Record>> list = new ArrayList<>(store.entrySet());
        list.sort((a, b) -> a.getKey().compareTo(b.getKey()));
        return list;
    }

    // ==================== 磁盘持久化 ====================

    private void loadFromDisk() {
        Path fishFile = dataDir.resolve("fish.txt");
        Path versionFile = dataDir.resolve("versions.txt");
        try {
            List<Fish> fishes = Files.exists(fishFile) ? FishFileIO.read(fishFile) : new ArrayList<>();
            Map<String, Integer> versions = new LinkedHashMap<>();
            if (Files.exists(versionFile)) {
                for (String line : Files.readAllLines(versionFile, StandardCharsets.UTF_8)) {
                    String[] p = line.split("\\|", -1);
                    if (p.length == 2) {
                        try {
                            versions.put(p[0], Integer.parseInt(p[1]));
                        } catch (NumberFormatException ignored) {
                            // 忽略坏行
                        }
                    }
                }
            }
            for (Fish f : fishes) {
                store.put(f.getId(), new Record(f, versions.getOrDefault(f.getId(), 1)));
            }
            System.out.println("[StubServer] 从磁盘恢复 " + store.size() + " 条记录");
        } catch (Exception e) {
            System.err.println("[StubServer] 加载磁盘失败：" + e.getMessage());
        }
    }

    /** 持久化成功返回 true；写盘失败返回 false（用于 T8） */
    private boolean persist() {
        if (diskReadOnly) {
            return false;
        }
        try {
            List<Fish> fishes = new ArrayList<>();
            StringBuilder versions = new StringBuilder();
            for (Map.Entry<String, Record> e : sortedEntries()) {
                fishes.add(e.getValue().fish);
                versions.append(e.getKey()).append('|').append(e.getValue().version).append('\n');
            }
            FishFileIO.write(dataDir.resolve("fish.txt"), fishes);
            Files.writeString(dataDir.resolve("versions.txt"), versions.toString(), StandardCharsets.UTF_8);
            return true;
        } catch (IOException e) {
            System.err.println("[StubServer] 写盘失败：" + e.getMessage());
            return false;
        }
    }

    private static String safe(String msg) {
        if (msg == null) {
            return "未知异常";
        }
        return msg.replace("|", " ").replace("\n", " ").replace("\r", " ");
    }
}
