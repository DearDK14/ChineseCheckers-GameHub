package tests;

import server.ServerManager;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

import static tests.SimpleTest.*;

/**
 * Drives the real server over real TCP sockets (no mocking) through
 * register -> login -> create room -> join -> start -> move -> game
 * state, on a fresh in-process server bound to an ephemeral port so
 * tests never collide with each other or a real running instance.
 */
public class ProtocolIntegrationTest {

    /** Minimal test double of ClientHandler's socket-facing behavior, reusing the real ServerManager. */
    private static class TestServer {

        final ServerSocket serverSocket;
        final ServerManager manager;
        final ExecutorService pool = Executors.newCachedThreadPool();
        volatile boolean running = true;

        TestServer() throws IOException {
            serverSocket = new ServerSocket(0); // ephemeral free port
            manager = new ServerManager();
            pool.submit(this::acceptLoop);
        }

        int port() {
            return serverSocket.getLocalPort();
        }

        private void acceptLoop() {
            while (running) {
                try {
                    Socket socket = serverSocket.accept();
                    pool.submit(() -> handleClient(socket));
                } catch (IOException e) {
                    if (running) {
                        // unexpected; ignore for test purposes
                    }
                }
            }
        }

        private void handleClient(Socket socket) {

            try {
                server.ClientHandler handler = new server.ClientHandler(socket, manager);
                handler.run();
            } catch (Exception e) {
                // connection closed; fine for tests
            }
        }

        void stop() {
            running = false;
            try {
                serverSocket.close();
            } catch (IOException e) {
                // ignore
            }
            pool.shutdownNow();
        }
    }

    /** Tiny blocking line-based client used only by these tests. */
    private static class TestClient {

        final Socket socket;
        final BufferedReader in;
        final PrintWriter out;

        TestClient(int port) throws IOException {
            socket = new Socket("localhost", port);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            out = new PrintWriter(
                    new java.io.OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
        }

        void send(String message) {
            out.println(message);
        }

        /** Reads lines until one starts with any of the given prefixes, or times out. */
        String await(String... prefixes) throws IOException {

            long deadline = System.currentTimeMillis() + 3000;

            while (System.currentTimeMillis() < deadline) {

                try {
                    socket.setSoTimeout(200);
                    String line = in.readLine();

                    if (line == null) {
                        continue;
                    }

                    for (String prefix : prefixes) {
                        if (line.startsWith(prefix)) {
                            return line;
                        }
                    }

                } catch (java.net.SocketTimeoutException e) {
                    // keep polling until deadline
                }
            }

            throw new IOException("Timed out waiting for one of " + List.of(prefixes));
        }

        void close() throws IOException {
            socket.close();
        }
    }

    public void testFullTwoPlayerHappyPath() throws Exception {

        TestServer server = new TestServer();

        try {

            TestClient alice = new TestClient(server.port());
            TestClient bob = new TestClient(server.port());

            alice.await("CONNECTED");
            bob.await("CONNECTED");

            alice.send("REGISTER|itest_alice|password1");
            assertEquals("alice register", "REGISTER_SUCCESS", alice.await("REGISTER_SUCCESS", "REGISTER_FAILED"));

            bob.send("REGISTER|itest_bob|password1");
            assertEquals("bob register", "REGISTER_SUCCESS", bob.await("REGISTER_SUCCESS", "REGISTER_FAILED"));

            alice.send("LOGIN|itest_alice|password1");
            String aliceLogin = alice.await("LOGIN_SUCCESS", "LOGIN_FAILED");
            assertTrue("alice should log in successfully", aliceLogin.startsWith("LOGIN_SUCCESS"));

            bob.send("LOGIN|itest_bob|password1");
            String bobLogin = bob.await("LOGIN_SUCCESS", "LOGIN_FAILED");
            assertTrue("bob should log in successfully", bobLogin.startsWith("LOGIN_SUCCESS"));

            alice.send("CREATE_ROOM|CHINESE_CHECKERS|2");
            String created = alice.await("CREATE_ROOM_SUCCESS", "CREATE_ROOM_FAILED");
            assertTrue("room creation should succeed", created.startsWith("CREATE_ROOM_SUCCESS"));
            String roomId = created.split("\\|")[1];

            bob.send("JOIN_ROOM|" + roomId);
            String joined = bob.await("JOIN_ROOM_SUCCESS", "JOIN_ROOM_FAILED");
            assertTrue("bob should join the room", joined.startsWith("JOIN_ROOM_SUCCESS"));

            alice.send("START_ROOM|" + roomId);
            String started = alice.await("GAME_STARTED", "START_ROOM_FAILED");
            assertTrue("game should start", started.startsWith("GAME_STARTED"));

            alice.send("GAME_STATE|" + roomId);
            String state = alice.await("GAME_STATE");
            assertTrue("initial game state should report 20 pieces for 2 players",
                    countOccurrences(state, "=itest_alice") + countOccurrences(state, "=itest_bob") == 20);

            alice.send("MOVE|" + roomId + "|3|9|4|10");
            String moveResult = alice.await("GAME_STATE", "MOVE_FAILED");
            assertTrue("alice's legal opening move should succeed", moveResult.startsWith("GAME_STATE"));

            alice.close();
        } finally {
            server.stop();
        }
    }

    public void testRoomsListBroadcastAndCustomName() throws Exception {
        TestServer server = new TestServer();
        try {
            TestClient alice = new TestClient(server.port());
            alice.await("CONNECTED");

            alice.send("REGISTER|rl_alice|pass123");
            alice.await("REGISTER_SUCCESS");

            alice.send("LOGIN|rl_alice|pass123");
            alice.await("LOGIN_SUCCESS");

            // Alice creates a room with custom name
            alice.send("CREATE_ROOM|CHINESE_CHECKERS|4|Wonderland Room");
            String created = alice.await("CREATE_ROOM_SUCCESS");
            assertTrue("should create room with custom name", created.contains("Wonderland Room"));
            String roomId = created.split("\\|")[1];

            // Now Bob connects and logs in
            TestClient bob = new TestClient(server.port());
            bob.await("CONNECTED");
            bob.send("REGISTER|rl_bob|pass123");
            bob.await("REGISTER_SUCCESS");
            bob.send("LOGIN|rl_bob|pass123");
            bob.await("LOGIN_SUCCESS");

            // Bob requests rooms list
            bob.send("LIST_ROOMS");
            String roomsList = bob.await("ROOMS_LIST");
            assertTrue("rooms list should contain roomId", roomsList.contains(roomId));
            assertTrue("rooms list should contain custom room name", roomsList.contains("Wonderland Room"));

            // Bob joins room
            bob.send("JOIN_ROOM|" + roomId);
            String joined = bob.await("JOIN_ROOM_SUCCESS");
            assertTrue("join room should succeed and contain room name", joined.contains("Wonderland Room"));

            alice.close();
            bob.close();
        } finally {
            server.stop();
        }
    }

    private int countOccurrences(String haystack, String needle) {
        int count = 0;
        int index = 0;
        while ((index = haystack.indexOf(needle, index)) != -1) {
            count++;
            index += needle.length();
        }
        return count;
    }
}
