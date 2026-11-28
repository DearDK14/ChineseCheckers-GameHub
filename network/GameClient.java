package network;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * Handles the socket connection to GameServer and speaks its
 * line-based, "|"-delimited protocol. Mirrors ClientHandler.java
 * on the server: one line in, one line out.
 */
public class GameClient {

    private final String host;
    private final int port;
    private final boolean useTls;

    private Socket socket;
    private BufferedReader input;
    private PrintWriter output;

    private Thread listenerThread;
    private volatile boolean running;

    private ServerListener listener;

    public GameClient(String host, int port) {
        this(host, port, TlsSupport.isTlsEnabledByDefault());
    }

    public GameClient(String host, int port, boolean useTls) {
        this.host = host;
        this.port = port;
        this.useTls = useTls;
    }

    public void setListener(ServerListener listener) {
        this.listener = listener;
    }

    public boolean isEncrypted() {
        return useTls;
    }

    /** Opens the socket (TLS-encrypted by default) and starts the background reader thread. */
    public void connect() throws IOException {

        socket = useTls ? TlsSupport.createClientSocket(host, port) : new Socket(host, port);

        input = new BufferedReader(
                new InputStreamReader(
                        socket.getInputStream(),
                        StandardCharsets.UTF_8
                )
        );

        output = new PrintWriter(
                new java.io.OutputStreamWriter(
                        socket.getOutputStream(),
                        StandardCharsets.UTF_8
                ),
                true
        );

        running = true;

        listenerThread = new Thread(this::listenLoop, "server-listener");
        listenerThread.setDaemon(true);
        listenerThread.start();
    }

    private void listenLoop() {

        try {

            String line;

            while (running && (line = input.readLine()) != null) {

                if (line.isBlank()) {
                    continue;
                }

                if (listener != null) {
                    listener.onServerMessage(line);
                }
            }

        } catch (IOException e) {
            // Connection dropped; fall through to onDisconnected below.
        } finally {

            running = false;

            if (listener != null) {
                listener.onDisconnected();
            }
        }
    }

    /** Sends a raw protocol line, e.g. "LOGIN|alice|hunter2". */
    public void send(String message) {

        if (output != null) {
            output.println(message);
        }
    }

    /** Convenience helper: joins parts with "|" and sends them. */
    public void send(String... parts) {
        send(String.join("|", parts));
    }

    public boolean isConnected() {
        return running && socket != null && !socket.isClosed();
    }

    public void disconnect() {

        running = false;

        try {
            if (socket != null) {
                socket.close();
            }
        } catch (IOException e) {
            // already closed
        }
    }
}
