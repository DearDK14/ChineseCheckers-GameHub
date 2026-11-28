package server.web;

import server.ClientHandler;
import server.ServerManager;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Lightweight embedded HTTP + RFC-6455 WebSocket server so browser clients
 * can play directly via URL while sharing the exact same ServerManager,
 * accounts, rooms, matches, and leaderboard as desktop Swing clients.
 */
public class WebGatewayServer {

    private static final String WS_MAGIC = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11";
    private static final int MAX_FRAME_BYTES = 1024 * 1024; // 1 MB safety limit

    private final int port;
    private final ServerManager serverManager;
    private final Path webRoot;
    private final ExecutorService pool;

    private volatile boolean running;
    private ServerSocket serverSocket;

    public WebGatewayServer(int port, ServerManager serverManager, Path webRoot) {
        this.port = port;
        this.serverManager = serverManager;
        this.webRoot = webRoot;

        AtomicInteger counter = new AtomicInteger(1);
        this.pool = new ThreadPoolExecutor(
                4,
                64,
                60L,
                TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(48),
                r -> {
                    Thread t = new Thread(r, "gamehub-web-" + counter.getAndIncrement());
                    t.setDaemon(true);
                    return t;
                }
        );
    }

    public int getBoundPort() {
        return serverSocket != null ? serverSocket.getLocalPort() : port;
    }

    public void startAsync() {
        Thread acceptThread = new Thread(this::runAcceptLoop, "gamehub-web-acceptor");
        acceptThread.setDaemon(true);
        acceptThread.start();
    }

    public void runAcceptLoop() {
        try (ServerSocket ss = new ServerSocket(port)) {
            this.serverSocket = ss;
            this.running = true;
            System.out.println("Web gateway listening on HTTP/WS port: " + ss.getLocalPort());

            while (running) {
                Socket clientSocket;
                try {
                    clientSocket = ss.accept();
                } catch (IOException e) {
                    if (!running) {
                        break;
                    }
                    throw e;
                }

                try {
                    pool.execute(() -> handleConnection(clientSocket));
                } catch (RejectedExecutionException full) {
                    closeQuietly(clientSocket);
                }
            }
        } catch (IOException e) {
            if (running) {
                System.err.println("Web gateway error: " + e.getMessage());
            }
        } finally {
            stop();
        }
    }

    public void stop() {
        running = false;
        if (serverSocket != null && !serverSocket.isClosed()) {
            try {
                serverSocket.close();
            } catch (IOException ignored) {}
        }
        pool.shutdownNow();
    }

    private void handleConnection(Socket socket) {
        try {
            BufferedInputStream in = new BufferedInputStream(socket.getInputStream());
            OutputStream out = socket.getOutputStream();

            String requestLine = readHttpLine(in);
            if (requestLine == null || requestLine.isBlank()) {
                return;
            }

            Map<String, String> headers = new HashMap<>();
            String line;
            while ((line = readHttpLine(in)) != null && !line.isEmpty()) {
                int idx = line.indexOf(':');
                if (idx > 0) {
                    headers.put(line.substring(0, idx).trim().toLowerCase(), line.substring(idx + 1).trim());
                }
            }

            String[] reqParts = requestLine.split(" ");
            String method = reqParts.length > 0 ? reqParts[0].toUpperCase() : "GET";
            String rawPath = reqParts.length > 1 ? reqParts[1] : "/";
            int qIdx = rawPath.indexOf('?');
            String path = qIdx >= 0 ? rawPath.substring(0, qIdx) : rawPath;

            String upgrade = headers.getOrDefault("upgrade", "");
            String wsKey = headers.get("sec-websocket-key");
            if ("websocket".equalsIgnoreCase(upgrade) && wsKey != null && !wsKey.isBlank()) {
                handleWebSocket(socket, in, out, wsKey);
                return;
            }

            if (!"GET".equals(method) && !"HEAD".equals(method)) {
                sendHttpBytes(out, "405 Method Not Allowed", "text/plain; charset=utf-8",
                        "Method Not Allowed".getBytes(StandardCharsets.UTF_8));
                return;
            }

            if ("/health".equals(path)) {
                sendHttpBytes(out, "200 OK", "application/json; charset=utf-8",
                        "{\"status\":\"ok\"}".getBytes(StandardCharsets.UTF_8));
                return;
            }

            if ("/api/metrics".equals(path)) {
                byte[] json = serverManager.getMonitoringSnapshotJson().getBytes(StandardCharsets.UTF_8);
                sendHttpHeaders(out, "200 OK", "application/json; charset=utf-8", json.length);
                if (!"HEAD".equals(method)) {
                    out.write(json);
                }
                out.flush();
                return;
            }

            if ("/dashboard".equals(path)) {
                serveStaticFile(out, "/dashboard.html", "HEAD".equals(method));
                return;
            }

            serveStaticFile(out, path, "HEAD".equals(method));
        } catch (IOException ignored) {
        } finally {
            closeQuietly(socket);
        }
    }

    private void serveStaticFile(OutputStream out, String requestPath, boolean headOnly) throws IOException {
        String clean;
        if ("/".equals(requestPath) || requestPath.isEmpty()) {
            clean = "index.html";
        } else {
            clean = requestPath.startsWith("/") ? requestPath.substring(1) : requestPath;
        }

        if (clean.contains("..") || clean.contains("\\") || clean.startsWith("/")) {
            sendHttpBytes(out, "403 Forbidden", "text/plain; charset=utf-8",
                    "Forbidden".getBytes(StandardCharsets.UTF_8));
            return;
        }

        byte[] content = loadAssetBytes(clean);
        if (content == null) {
            // SPA fallback for top-level routes
            if (!clean.contains(".")) {
                clean = "index.html";
                content = loadAssetBytes(clean);
            }
        }
        if (content == null) {
            sendHttpBytes(out, "404 Not Found", "text/plain; charset=utf-8",
                    "Not Found".getBytes(StandardCharsets.UTF_8));
            return;
        }

        String contentType = guessContentType(clean);
        sendHttpHeaders(out, "200 OK", contentType, content.length);
        if (!headOnly) {
            out.write(content);
        }
        out.flush();
    }

    private byte[] loadAssetBytes(String relativePath) throws IOException {
        if (webRoot != null) {
            Path diskFile = webRoot.resolve(relativePath).normalize();
            if (diskFile.startsWith(webRoot.normalize()) && Files.isRegularFile(diskFile)) {
                return Files.readAllBytes(diskFile);
            }
        }
        try (InputStream cp = WebGatewayServer.class.getResourceAsStream("/web/" + relativePath)) {
            if (cp != null) {
                return cp.readAllBytes();
            }
        }
        return null;
    }

    private static String guessContentType(String name) {
        if (name.endsWith(".html")) return "text/html; charset=utf-8";
        if (name.endsWith(".css")) return "text/css; charset=utf-8";
        if (name.endsWith(".js")) return "application/javascript; charset=utf-8";
        if (name.endsWith(".svg")) return "image/svg+xml";
        if (name.endsWith(".png")) return "image/png";
        if (name.endsWith(".json")) return "application/json; charset=utf-8";
        return "application/octet-stream";
    }

    private void sendHttpHeaders(OutputStream out, String status, String contentType, int contentLength) throws IOException {
        String headers = "HTTP/1.1 " + status + "\r\n"
                + "Content-Type: " + contentType + "\r\n"
                + "Content-Length: " + contentLength + "\r\n"
                + "Cache-Control: no-cache\r\n"
                + "Connection: close\r\n\r\n";
        out.write(headers.getBytes(StandardCharsets.US_ASCII));
    }

    private void sendHttpBytes(OutputStream out, String status, String contentType, byte[] body) throws IOException {
        sendHttpHeaders(out, status, contentType, body.length);
        out.write(body);
        out.flush();
    }

    private void handleWebSocket(Socket socket, InputStream in, OutputStream out, String wsKey) throws IOException {
        String acceptKey;
        try {
            MessageDigest sha1 = MessageDigest.getInstance("SHA-1");
            byte[] digest = sha1.digest((wsKey.trim() + WS_MAGIC).getBytes(StandardCharsets.US_ASCII));
            acceptKey = Base64.getEncoder().encodeToString(digest);
        } catch (Exception e) {
            throw new IOException("SHA-1 unavailable", e);
        }

        String handshake = "HTTP/1.1 101 Switching Protocols\r\n"
                + "Upgrade: websocket\r\n"
                + "Connection: Upgrade\r\n"
                + "Sec-WebSocket-Accept: " + acceptKey + "\r\n\r\n";
        out.write(handshake.getBytes(StandardCharsets.US_ASCII));
        out.flush();

        WebSocketClientHandler clientHandler = new WebSocketClientHandler(serverManager, out);
        serverManager.addClient(clientHandler);
        clientHandler.sendMessage("Welcome to GameHub Server!");

        ByteArrayOutputStream fragmentBuffer = new ByteArrayOutputStream();
        int currentOpcode = -1;

        try {
            while (running && !socket.isClosed()) {
                int b1 = in.read();
                if (b1 == -1) {
                    break;
                }
                int b2 = in.read();
                if (b2 == -1) {
                    break;
                }

                boolean fin = (b1 & 0x80) != 0;
                int opcode = b1 & 0x0F;
                boolean masked = (b2 & 0x80) != 0;
                long len = b2 & 0x7F;

                if (len == 126) {
                    int hi = readByteOrEof(in);
                    int lo = readByteOrEof(in);
                    len = ((hi << 8) | lo);
                } else if (len == 127) {
                    len = 0;
                    for (int i = 0; i < 8; i++) {
                        len = (len << 8) | readByteOrEof(in);
                    }
                }

                if (len < 0 || len > MAX_FRAME_BYTES) {
                    clientHandler.sendCloseFrame();
                    break;
                }

                byte[] maskKey = null;
                if (masked) {
                    maskKey = readExact(in, 4);
                }
                byte[] payload = readExact(in, (int) len);
                if (masked && maskKey != null) {
                    for (int i = 0; i < payload.length; i++) {
                        payload[i] = (byte) (payload[i] ^ maskKey[i % 4]);
                    }
                }

                if (opcode == 0x8) { // Close
                    clientHandler.sendCloseFrame();
                    break;
                } else if (opcode == 0x9) { // Ping -> Pong
                    clientHandler.sendPongFrame(payload);
                    continue;
                } else if (opcode == 0xA) { // Pong
                    continue;
                } else if (opcode == 0x1 || opcode == 0x0) { // Text or Continuation
                    if (opcode == 0x1) {
                        fragmentBuffer.reset();
                        currentOpcode = 0x1;
                    }
                    if (currentOpcode != 0x1) {
                        continue;
                    }
                    fragmentBuffer.write(payload);
                    if (fin) {
                        String message = fragmentBuffer.toString(StandardCharsets.UTF_8);
                        fragmentBuffer.reset();
                        currentOpcode = -1;
                        if (!message.isBlank()) {
                            System.out.println("WebClient: " + ClientHandler.sanitizeForLog(message));
                            serverManager.handleMessage(clientHandler, message);
                        }
                    }
                }
            }
        } catch (IOException ignored) {
        } finally {
            serverManager.removeClient(clientHandler);
        }
    }

    private static String readHttpLine(InputStream in) throws IOException {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        int prev = -1;
        int cur;
        while ((cur = in.read()) != -1) {
            if (cur == '\n') {
                byte[] bytes = buf.toByteArray();
                int end = bytes.length;
                if (prev == '\r' && end > 0) {
                    end--;
                }
                return new String(bytes, 0, end, StandardCharsets.US_ASCII);
            }
            buf.write(cur);
            prev = cur;
            if (buf.size() > 16384) {
                throw new IOException("HTTP header line too long");
            }
        }
        return buf.size() == 0 ? null : buf.toString(StandardCharsets.US_ASCII);
    }

    private static int readByteOrEof(InputStream in) throws IOException {
        int b = in.read();
        if (b == -1) {
            throw new EOFException("Unexpected end of WebSocket stream");
        }
        return b;
    }

    private static byte[] readExact(InputStream in, int length) throws IOException {
        byte[] data = new byte[length];
        int offset = 0;
        while (offset < length) {
            int read = in.read(data, offset, length - offset);
            if (read == -1) {
                throw new EOFException("Unexpected end of WebSocket frame");
            }
            offset += read;
        }
        return data;
    }

    private static void closeQuietly(Socket socket) {
        if (socket != null) {
            try {
                socket.close();
            } catch (IOException ignored) {}
        }
    }

    private static final class WebSocketClientHandler extends ClientHandler {
        private final OutputStream out;
        private final Object sendLock = new Object();

        WebSocketClientHandler(ServerManager manager, OutputStream out) {
            super(manager);
            this.out = out;
        }

        @Override
        public void sendMessage(String message) {
            if (message == null) {
                return;
            }
            sendFrame(0x81, message.getBytes(StandardCharsets.UTF_8));
        }

        void sendPongFrame(byte[] payload) {
            sendFrame(0x8A, payload != null ? payload : new byte[0]);
        }

        void sendCloseFrame() {
            sendFrame(0x88, new byte[0]);
        }

        private void sendFrame(int firstByte, byte[] payload) {
            synchronized (sendLock) {
                try {
                    out.write(firstByte);
                    int len = payload.length;
                    if (len <= 125) {
                        out.write(len);
                    } else if (len <= 65535) {
                        out.write(126);
                        out.write((len >> 8) & 0xFF);
                        out.write(len & 0xFF);
                    } else {
                        out.write(127);
                        long l = len;
                        for (int shift = 56; shift >= 0; shift -= 8) {
                            out.write((int) ((l >> shift) & 0xFF));
                        }
                    }
                    if (len > 0) {
                        out.write(payload);
                    }
                    out.flush();
                } catch (IOException ignored) {}
            }
        }
    }
}
