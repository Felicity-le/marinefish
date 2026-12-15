package marinefish.client;

import marinefish.model.Fish;
import marinefish.shared.Wire;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * 客户端网络请求（合同 §7）。
 * 每次 request() 新建连接，一问一答，处理完关闭；统一 Wire.write → Wire.read，超时 5s。
 * 所有方法抛 IOException（连接失败/超时/服务端断开）。
 */
public class FishClient {

    private final String host;
    private final int port;
    private final int timeoutMs;

    public FishClient(String host, int port) {
        this(host, port, Wire.TIMEOUT_MS);
    }

    public FishClient(String host, int port, int timeoutMs) {
        this.host = host;
        this.port = port;
        this.timeoutMs = timeoutMs;
    }

    /** 生成一次用户操作对应的 requestId（断线重试复用同一个） */
    public static String newRequestId() {
        return UUID.randomUUID().toString();
    }

    public String list() throws IOException {
        return request("LIST");
    }

    public String get(String id) throws IOException {
        return request(join("GET", id));
    }

    public String add(String requestId, Fish f) throws IOException {
        return request(join("ADD", requestId, f.getId(), f.getNameCn(), f.getLatin(),
                f.getFamily(), f.getHabitat(), col(f.getMaxLengthCm()), f.getNote(), f.getSource()));
    }

    public String update(String requestId, Fish f, int version) throws IOException {
        return request(join("UPDATE", requestId, f.getId(), String.valueOf(version),
                f.getId(), f.getNameCn(), f.getLatin(), f.getFamily(), f.getHabitat(),
                col(f.getMaxLengthCm()), f.getNote(), f.getSource()));
    }

    public String delete(String requestId, String id, int version) throws IOException {
        return request(join("DELETE", requestId, id, String.valueOf(version)));
    }

    public String chat(String nick, String content) throws IOException {
        return request(join("CHAT", nick, content));
    }

    /** 原始请求/响应：新建连接 → 写 → 读 → 关闭 */
    private String request(String body) throws IOException {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), timeoutMs);
            socket.setSoTimeout(timeoutMs);
            OutputStream out = socket.getOutputStream();
            InputStream in = socket.getInputStream();
            Wire.write(out, body);
            return Wire.read(in);
        }
    }

    private static String col(Double d) {
        return d == null ? "" : Double.toString(d);
    }

    /** 用 | 拼接；每个参数非空且不得含 | 或换行（本地再拦一道） */
    private static String join(String... parts) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) {
                sb.append('|');
            }
            String p = parts[i] == null ? "" : parts[i];
            if (p.indexOf('|') >= 0 || p.indexOf('\n') >= 0 || p.indexOf('\r') >= 0) {
                throw new IllegalArgumentException("命令字段含非法字符（| 或换行）");
            }
            sb.append(p);
        }
        return sb.toString();
    }
}
