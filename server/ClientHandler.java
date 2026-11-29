package server;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class ClientHandler implements Runnable {

    private final Socket socket;
    private final ServerManager serverManager;

    private BufferedReader input;
    private PrintWriter output;

    protected ClientHandler(ServerManager serverManager) {
        this.socket = null;
        this.serverManager = serverManager;
    }

    public ClientHandler(
            Socket socket,
            ServerManager serverManager) {

        this.socket = socket;
        this.serverManager = serverManager;

        try {
            input = new BufferedReader(
                    new InputStreamReader(
                            socket.getInputStream(),
                            StandardCharsets.UTF_8
                    )
            );

            output = new PrintWriter(
                    new OutputStreamWriter(
                            socket.getOutputStream(),
                            StandardCharsets.UTF_8
                    ),
                    true
            );

        } catch (IOException e) {
            System.out.println(
                    "Error creating client handler: "
                    + e.getMessage()
            );
        }
    }

    @Override
    public void run() {

        try {
            serverManager.addClient(this);

            sendMessage(
                    "Welcome to GameHub Server!"
            );

            String message;

            while ((message = input.readLine()) != null) {

                if (message.isBlank()) {
                    continue;
                }

                System.out.println(
                        "Client: " + sanitizeForLog(message)
                );

                serverManager.handleMessage(
                        this,
                        message
                );
            }

        } catch (IOException e) {

            System.out.println(
                    "Client connection lost."
            );

        } finally {

            serverManager.removeClient(this);
            closeConnection();
        }
    }

    public void sendMessage(String message) {

        if (output != null) {
            output.println(message);
        }
    }

    public Socket getSocket() {
        return socket;
    }

    /**
     * Masks sensitive fields (passwords in LOGIN/REGISTER and session tokens in RESUME)
     * before printing incoming wire messages to server logs.
     */
    public static String sanitizeForLog(String message) {
        if (message == null || message.isEmpty()) {
            return "";
        }
        String[] parts = message.split("\\|", 4);
        String cmd = parts[0].toUpperCase();
        if ("LOGIN".equals(cmd) || "REGISTER".equals(cmd) || "RECOVER_PASSWORD".equals(cmd)) {
            String user = parts.length >= 2 ? parts[1] : "";
            return parts[0] + "|" + user + "|***";
        }
        if ("RESUME".equals(cmd) || "SET_RECOVERY".equals(cmd) || "RECOVER_ACCOUNT".equals(cmd)) {
            return parts[0] + "|***";
        }
        return message;
    }

    private void closeConnection() {

        try {
            socket.close();

        } catch (IOException e) {
            // Connection already closed
        }
    }
}