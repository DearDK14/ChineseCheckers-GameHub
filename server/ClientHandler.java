package server;

import java.io.*;
import java.net.Socket;

public class ClientHandler implements Runnable {

    private final Socket socket;
    private final ServerManager serverManager;

    private BufferedReader input;
    private PrintWriter output;

    public ClientHandler(
            Socket socket,
            ServerManager serverManager) {

        this.socket = socket;
        this.serverManager = serverManager;

        try {
            input = new BufferedReader(
                    new InputStreamReader(
                            socket.getInputStream()
                    )
            );

            output = new PrintWriter(
                    socket.getOutputStream(),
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
                        "Client: " + message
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

    private void closeConnection() {

        try {
            socket.close();

        } catch (IOException e) {
            // Connection already closed
        }
    }
}