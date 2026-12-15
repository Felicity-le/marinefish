package marinefish.shared;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;

/**
 * 传输层工具（合同 §3，双方共用）：
 * 帧格式 = int32(正文 UTF-8 字节长度) + 正文。
 * 正文上限 16MB（不含 4 字节长度头）；读写超时 5 秒（由 Socket.setSoTimeout 实现）。
 */
public final class Wire {

    /** UTF-8 正文最大字节数，不含长度头 */
    public static final int MAX_BODY_BYTES = 16 * 1024 * 1024;
    /** 读写超时（毫秒） */
    public static final int TIMEOUT_MS = 5000;

    private Wire() {
    }

    /** 为 Socket 应用统一的 5 秒读写超时 */
    public static void applyTimeout(Socket socket) throws SocketException {
        socket.setSoTimeout(TIMEOUT_MS);
    }

    /**
     * 写入一帧。超出 16MB 抛 IOException。
     * 调用方负责 flush；本方法会 flush 一次以确保及时送达。
     */
    public static void write(OutputStream out, String body) throws IOException {
        if (body == null) {
            body = "";
        }
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        if (bytes.length > MAX_BODY_BYTES) {
            throw new IOException("正文超过 " + MAX_BODY_BYTES + " 字节上限");
        }
        DataOutputStream dos = (out instanceof DataOutputStream)
                ? (DataOutputStream) out : new DataOutputStream(out);
        dos.writeInt(bytes.length);
        dos.write(bytes);
        dos.flush();
    }

    /** 读取一帧。长度非法（<0 或 >16MB）抛 IOException；超时由底层 Socket 抛出 SocketTimeoutException。 */
    public static String read(InputStream in) throws IOException {
        DataInputStream dis = (in instanceof DataInputStream)
                ? (DataInputStream) in : new DataInputStream(in);
        int length = dis.readInt();
        if (length < 0 || length > MAX_BODY_BYTES) {
            throw new IOException("非法正文长度: " + length);
        }
        byte[] buffer = new byte[length];
        dis.readFully(buffer);
        return new String(buffer, StandardCharsets.UTF_8);
    }
}
