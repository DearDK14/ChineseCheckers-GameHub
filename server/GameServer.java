package server;

import network.TlsSupport;
import server.web.WebGatewayServer;

import java.io.IOException;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class GameServer {

    private static final int DEFAULT_PORT = 6000;
    private static final int DEFAULT_WEB_PORT = 8080;
    private static final int CORE_THREADS = 4;
    private static final int MAX_CLIENTS = 64;
    private static final int QUEUE_CAPACITY = 32;

    private final int port;
    private final int webPort;
    private final boolean useTls;
    private final Path keystorePath;
    private final ServerManager serverManager;
    private final ExecutorService clientPool;

    private volatile boolean running;
    private ServerSocket serverSocket;
    private WebGatewayServer webGateway;

    public GameServer() {
        this(resolveConfiguredPort(),
                TlsSupport.isTlsEnabledByDefault(),
                resolveDataDir().resolve("accounts.db"),
                resolveDataDir().resolve("stats.db"),
                resolveDataDir().resolve("server-keystore.p12"),
                resolveWebPort(resolveConfiguredPort()));
    }

    public static int resolveWebPort(int tcpPort) {
        String raw = System.getProperty("gamehub.webPort");
        if (raw == null || raw.isBlank()) {
            raw = System.getenv("GAMEHUB_WEB_PORT");
        }
        if (raw == null || raw.isBlank()) {
            String envPort = System.getenv("PORT");
            if (envPort != null && !envPort.isBlank()) {
                raw = envPort;
            }
        }
        if (raw != null && !raw.isBlank()) {
            try {
                int parsed = Integer.parseInt(raw.trim());
                if (parsed >= 0 && parsed <= 65535 && parsed != tcpPort) {
                    return parsed;
                }
            } catch (NumberFormatException ignored) {}
        }
        return DEFAULT_WEB_PORT != tcpPort ? DEFAULT_WEB_PORT : 8081;
    }

    public static int resolveConfiguredPort() {
        String raw = System.getProperty("gamehub.port");
        if (raw == null || raw.isBlank()) {
            raw = System.getenv("GAMEHUB_PORT");
        }
        if (raw == null || raw.isBlank()) {
            raw = System.getenv("PORT");
        }
        if (raw != null && !raw.isBlank()) {
            try {
                int parsed = Integer.parseInt(raw.trim());
                if (parsed > 0 && parsed <= 65535) {
                    return parsed;
                }
            } catch (NumberFormatException ignored) {}
        }
        return DEFAULT_PORT;
    }

    public static Path resolveDataDir() {
        String raw = System.getProperty("gamehub.dataDir");
        if (raw == null || raw.isBlank()) {
            raw = System.getenv("GAMEHUB_DATA_DIR");
        }
        if (raw != null && !raw.isBlank()) {
            return Path.of(raw.trim());
        }
        return Path.of("data");
    }

    public GameServer(int port, boolean useTls, Path accountsFile, Path statsFile, Path keystorePath) {
        this(port, useTls, accountsFile, statsFile, keystorePath, -1);
    }

    public GameServer(int port, boolean useTls, Path accountsFile, Path statsFile, Path keystorePath, int webPort) {
        this.port = port;
        this.webPort = webPort;
        this.useTls = useTls;
        this.keystorePath = keystorePath;
        this.serverManager = new ServerManager(accountsFile, statsFile);

        AtomicInteger threadCounter = new AtomicInteger(1);
        ThreadFactory factory = runnable -> {
            Thread thread = new Thread(runnable, "gamehub-client-" + threadCounter.getAndIncrement());
            thread.setDaemon(true);
            return thread;
        };
        this.clientPool = new ThreadPoolExecutor(
                CORE_THREADS,
                MAX_CLIENTS,
                60L,
                TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(QUEUE_CAPACITY),
                factory
        );
    }

    public int getBoundPort() {
        return serverSocket != null ? serverSocket.getLocalPort() : port;
    }

    public ServerManager getServerManager() {
        return serverManager;
    }

    public void start() {

        System.out.println("=================================");
        System.out.println("        GAMEHUB SERVER");
        System.out.println("=================================");

        try (ServerSocket socket = openServerSocket()) {
            this.serverSocket = socket;
            this.running = true;

            if (webPort >= 0) {
                webGateway = new WebGatewayServer(webPort, serverManager, Path.of("web"));
                webGateway.startAsync();
            }

            System.out.println("Server started successfully!");
            System.out.println("Waiting for players...");
            System.out.println("Port: " + socket.getLocalPort()
                    + (useTls ? " (TLSv1.3/TLSv1.2 enabled)" : " (Plain TCP mode)"));

            while (running) {
                Socket clientSocket;
                try {
                    clientSocket = socket.accept();
                } catch (IOException acceptErr) {
                    if (!running) {
                        break;
                    }
                    throw acceptErr;
                }

                System.out.println("New client connected: " + clientSocket.getInetAddress());

                ClientHandler clientHandler = new ClientHandler(clientSocket, serverManager);
                try {
                    clientPool.execute(clientHandler);
                } catch (RejectedExecutionException full) {
                    System.err.println("Client capacity reached; rejecting connection from "
                            + clientSocket.getInetAddress());
                    rejectBusyClient(clientSocket);
                }
            }

        } catch (IOException e) {
            if (running) {
                System.out.println("Server error: " + e.getMessage());
            }
        } finally {
            stop();
        }
    }

    private ServerSocket openServerSocket() throws IOException {
        return useTls ? TlsSupport.createServerSocket(port, keystorePath) : new ServerSocket(port);
    }

    private void rejectBusyClient(Socket clientSocket) {
        try (Socket s = clientSocket;
             PrintWriter pw = new PrintWriter(s.getOutputStream(), true, StandardCharsets.UTF_8)) {
            pw.println("ERROR|Server is at capacity. Please try again later.");
        } catch (IOException ignored) {}
    }

    public void stop() {
        running = false;
        if (webGateway != null) {
            webGateway.stop();
        }
        if (serverSocket != null && !serverSocket.isClosed()) {
            try {
                serverSocket.close();
            } catch (IOException ignored) {}
        }
        clientPool.shutdownNow();
        serverManager.shutdown();
    }

    public static void main(String[] args) {

        GameServer server = new GameServer();
        Runtime.getRuntime().addShutdownHook(new Thread(server::stop, "gamehub-shutdown"));
        server.start();
    }
}