package server;


import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

public class GameServer {

    private static final int PORT = 6000;

    private final ServerManager serverManager;

    public GameServer() {
        serverManager = new ServerManager();
    }

    public void start() {

        System.out.println("=================================");
        System.out.println("        GAMEHUB SERVER");
        System.out.println("=================================");

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {

            System.out.println("Server started successfully!");
            System.out.println("Waiting for players...");
            System.out.println("Port: " + PORT);

            while (true) {

                Socket clientSocket = serverSocket.accept();

                System.out.println(
                        "New client connected: "
                        + clientSocket.getInetAddress()
                );

                ClientHandler clientHandler =
                        new ClientHandler(
                                clientSocket,
                                serverManager
                        );

                Thread clientThread =
                        new Thread(clientHandler);

                clientThread.start();
            }

        } catch (IOException e) {

            System.out.println(
                    "Server error: " + e.getMessage()
            );
        }
    }

    public static void main(String[] args) {

        GameServer server = new GameServer();
        server.start();
    }
}