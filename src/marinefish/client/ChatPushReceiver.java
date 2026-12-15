package marinefish.client;

import marinefish.shared.Wire;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.Socket;

/**
 * 聊天广播长连接（合同 §3 方案 1）。
 * A 额外建立一条常驻 Socket，不发请求，只接收服务端主动推送的 CHAT_PUSH 广播：
 * 正文格式 CHAT_PUSH|昵称|内容。推送失败/断线不影响主业务。
 */
public class ChatPushReceiver extends Thread {

    /** 收到一条广播时的回调 */
    public interface Listener {
        void onChat(String nick, String content);

        void onDisconnected(String reason);
    }

    private final String host;
    private final int port;
    private final Listener listener;
    private volatile boolean running = true;
    private volatile Socket socket;

    public ChatPushReceiver(String host, int port, Listener listener) {
        super("chat-push-receiver");
        setDaemon(true);
        this.host = host;
        this.port = port;
        this.listener = listener;
    }

    @Override
    public void run() {
        while (running) {
            try (Socket s = new Socket()) {
                socket = s;
                s.connect(new InetSocketAddress(host, port), Wire.TIMEOUT_MS);
                // 长连接接收不设读超时，等待服务端推送
                s.setSoTimeout(0);
                InputStream in = s.getInputStream();
                while (running) {
                    String frame = Wire.read(in);
                    if (frame == null || frame.isEmpty()) {
                        continue;
                    }
                    String[] parts = frame.split("\\|", -1);
                    if (parts.length >= 3 && "CHAT_PUSH".equals(parts[0])) {
                        listener.onChat(parts[1], parts[2]);
                    }
                }
            } catch (IOException e) {
                if (running) {
                    listener.onDisconnected("聊天连接断开：" + e.getMessage());
                }
            } finally {
                socket = null;
            }
            if (running) {
                try {
                    Thread.sleep(2000);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
    }

    /** 停止接收线程并关闭连接 */
    public void shutdown() {
        running = false;
        Socket s = socket;
        if (s != null) {
            try {
                s.close();
            } catch (IOException ignored) {
                // 忽略关闭异常
            }
        }
        this.interrupt();
    }

    public boolean isRunning() {
        return running;
    }
}
