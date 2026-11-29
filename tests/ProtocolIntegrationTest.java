package tests;

import network.GameClient;
import network.ServerListener;
import server.GameServer;
import server.ServerManager;
import server.web.WebGatewayServer;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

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

    public void testGuestAutoRegistrationAndRoomCodeJoining() throws Exception {
        TestServer server = new TestServer();
        try {
            String hostGuestId = "Guest_" + java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
            String friendGuestId = "Guest_" + java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
            assertFalse("Guest IDs must be non-repeating and unique", hostGuestId.equals(friendGuestId));

            // Host connects and auto-authenticates as guest
            TestClient host = new TestClient(server.port());
            host.await("CONNECTED");
            host.send("REGISTER|" + hostGuestId + "|pass_" + hostGuestId);
            host.await("REGISTER_SUCCESS");
            host.send("LOGIN|" + hostGuestId + "|pass_" + hostGuestId);
            String hostLogin = host.await("LOGIN_SUCCESS");
            assertTrue("Host should log in as guest", hostLogin.contains(hostGuestId));

            // Host creates a room with code
            host.send("CREATE_ROOM|CHINESE_CHECKERS|6|" + hostGuestId + "'s Room");
            String created = host.await("CREATE_ROOM_SUCCESS");
            String roomCode = created.split("\\|")[1];
            assertTrue("Room code should not be empty", roomCode != null && !roomCode.isEmpty());
            host.await("ROOM_UPDATE"); // Consume initial room update for host alone

            // Friend connects and auto-authenticates as another unique guest
            TestClient friend = new TestClient(server.port());
            friend.await("CONNECTED");
            friend.send("REGISTER|" + friendGuestId + "|pass_" + friendGuestId);
            friend.await("REGISTER_SUCCESS");
            friend.send("LOGIN|" + friendGuestId + "|pass_" + friendGuestId);
            String friendLogin = friend.await("LOGIN_SUCCESS");
            assertTrue("Friend should log in as unique guest", friendLogin.contains(friendGuestId));

            // Friend joins using room code
            friend.send("JOIN_ROOM|" + roomCode);
            String joined = friend.await("JOIN_ROOM_SUCCESS");
            assertTrue("Friend should join room with code", joined.contains(roomCode));

            // Host receives room update showing both players in room
            String hostRoomUpdate = host.await("ROOM_UPDATE");
            assertTrue("Host update should include host name", hostRoomUpdate.contains(hostGuestId));
            assertTrue("Host update should include joined friend", hostRoomUpdate.contains(friendGuestId));

            // Host clicks PLAY (START_ROOM) -> GAME_STARTED broadcast
            host.send("START_ROOM|" + roomCode);
            String hostGameStart = host.await("GAME_STARTED");
            String friendGameStart = friend.await("GAME_STARTED");
            assertTrue("Host should receive game start", hostGameStart.contains(roomCode));
            assertTrue("Friend should receive game start", friendGameStart.contains(roomCode));

            host.close();
            friend.close();
        } finally {
            server.stop();
        }
    }

    public void testRoomChatBroadcastBetweenPlayers() throws Exception {
        TestServer server = new TestServer();
        try {
            TestClient alice = new TestClient(server.port());
            TestClient bob = new TestClient(server.port());

            alice.await("CONNECTED");
            bob.await("CONNECTED");

            alice.send("REGISTER|chat_alice|pass123");
            alice.await("REGISTER_SUCCESS");
            alice.send("LOGIN|chat_alice|pass123");
            alice.await("LOGIN_SUCCESS");

            bob.send("REGISTER|chat_bob|pass123");
            bob.await("REGISTER_SUCCESS");
            bob.send("LOGIN|chat_bob|pass123");
            bob.await("LOGIN_SUCCESS");

            alice.send("CREATE_ROOM|ChatRoom|2");
            String created = alice.await("CREATE_ROOM_SUCCESS");
            String roomId = created.split("\\|")[1];

            bob.send("JOIN_ROOM|" + roomId);
            bob.await("JOIN_ROOM_SUCCESS");

            // Alice sends a CHAT message
            alice.send("CHAT|" + roomId + "|Hello Bob!");

            // Both Alice and Bob receive broadcast CHAT
            String aliceChat = alice.await("CHAT");
            String bobChat = bob.await("CHAT");

            assertTrue("Alice should receive CHAT broadcast", aliceChat.contains("CHAT|" + roomId + "|chat_alice|Hello Bob!"));
            assertTrue("Bob should receive CHAT broadcast", bobChat.contains("CHAT|" + roomId + "|chat_alice|Hello Bob!"));

            // Bob replies with an emote
            bob.send("CHAT|" + roomId + "|Good luck!");
            String aliceEmote = alice.await("CHAT");
            String bobEmote = bob.await("CHAT");

            assertTrue("Alice should receive Bob's reply", aliceEmote.contains("CHAT|" + roomId + "|chat_bob|Good luck!"));
            assertTrue("Bob should receive own reply", bobEmote.contains("CHAT|" + roomId + "|chat_bob|Good luck!"));

            alice.close();
            bob.close();
        } finally {
            server.stop();
        }
    }

    public void testTlsEncryptedGameServerAndClientFlow() throws Exception {
        Path accTemp = Files.createTempFile("cc-tls-acc-", ".db");
        Path statsTemp = Files.createTempFile("cc-tls-stats-", ".db");
        Path ksTemp = Files.createTempDirectory("cc-tls-ks-").resolve("server-keystore.p12");

        GameServer server = new GameServer(0, true, accTemp, statsTemp, ksTemp);
        Thread serverThread = new Thread(server::start, "test-tls-server");
        serverThread.setDaemon(true);
        serverThread.start();

        int port = 0;
        for (int i = 0; i < 160; i++) {
            port = server.getBoundPort();
            if (port > 0) break;
            Thread.sleep(50);
        }
        assertTrue("TLS GameServer should bind ephemeral port", port > 0);

        BlockingQueue<String> inbox = new LinkedBlockingQueue<>();
        GameClient client = new GameClient("localhost", port, true);
        client.setListener(new ServerListener() {
            @Override
            public void onServerMessage(String message) {
                inbox.offer(message);
            }

            @Override
            public void onDisconnected() {
                inbox.offer("DISCONNECTED");
            }
        });

        try {
            client.connect();
            assertTrue("GameClient should use TLS encryption", client.isEncrypted());

            assertTrue("should receive CONNECTED", awaitQueuePrefix(inbox, "CONNECTED") != null);
            client.send("REGISTER", "tls_alice", "SecretPass1");
            assertEquals("TLS registration should succeed", "REGISTER_SUCCESS", awaitQueuePrefix(inbox, "REGISTER_SUCCESS"));

            client.send("LOGIN", "tls_alice", "SecretPass1");
            String loginResp = awaitQueuePrefix(inbox, "LOGIN_SUCCESS");
            assertTrue("LOGIN_SUCCESS should include username", loginResp != null && loginResp.contains("tls_alice"));

            String statsResp = awaitQueuePrefix(inbox, "PLAYER_STATS");
            assertTrue("should receive PLAYER_STATS on login", statsResp != null && statsResp.startsWith("PLAYER_STATS|tls_alice|0|0"));

            client.send("LEADERBOARD");
            String lbResp = awaitQueuePrefix(inbox, "LEADERBOARD");
            assertTrue("should receive LEADERBOARD response", lbResp != null && lbResp.startsWith("LEADERBOARD|"));
        } finally {
            client.disconnect();
            server.stop();
            Files.deleteIfExists(accTemp);
            Files.deleteIfExists(statsTemp);
            Files.deleteIfExists(ksTemp);
            Files.deleteIfExists(ksTemp.getParent());
        }
    }

    public void testGameServerPortAndDataDirConfigOverrides() {
        String prevPort = System.getProperty("gamehub.port");
        String prevDir = System.getProperty("gamehub.dataDir");
        try {
            System.setProperty("gamehub.port", "7123");
            System.setProperty("gamehub.dataDir", "custom_data");
            assertEquals("configured port property should resolve", 7123, GameServer.resolveConfiguredPort());
            assertEquals("configured dataDir property should resolve", "custom_data", GameServer.resolveDataDir().toString());
        } finally {
            if (prevPort == null) System.clearProperty("gamehub.port");
            else System.setProperty("gamehub.port", prevPort);
            if (prevDir == null) System.clearProperty("gamehub.dataDir");
            else System.setProperty("gamehub.dataDir", prevDir);
        }
    }

    public void testWebGatewayHttpAndWebSocketFlow() throws Exception {
        ServerManager manager = new ServerManager();
        WebGatewayServer webServer = new WebGatewayServer(0, manager, Path.of("web"));
        webServer.startAsync();

        int webPort = 0;
        for (int i = 0; i < 60; i++) {
            webPort = webServer.getBoundPort();
            if (webPort > 0) break;
            Thread.sleep(30);
        }
        assertTrue("WebGatewayServer should bind ephemeral port", webPort > 0);

        HttpClient http = HttpClient.newHttpClient();
        try {
            HttpResponse<String> indexRes = http.send(
                    HttpRequest.newBuilder(URI.create("http://localhost:" + webPort + "/")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals("GET / should return 200", 200, indexRes.statusCode());
            assertTrue("HTML should contain game title", indexRes.body().contains("CHINESE CHECKERS"));

            HttpResponse<String> healthRes = http.send(
                    HttpRequest.newBuilder(URI.create("http://localhost:" + webPort + "/health")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals("GET /health should return 200", 200, healthRes.statusCode());
            assertTrue("health response should contain ok", healthRes.body().contains("ok"));

            BlockingQueue<String> wsInbox = new LinkedBlockingQueue<>();
            StringBuilder frameBuf = new StringBuilder();
            WebSocket ws = http.newWebSocketBuilder()
                    .buildAsync(URI.create("ws://localhost:" + webPort + "/ws"), new WebSocket.Listener() {
                        @Override
                        public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
                            frameBuf.append(data);
                            if (last) {
                                wsInbox.offer(frameBuf.toString());
                                frameBuf.setLength(0);
                            }
                            webSocket.request(1);
                            return null;
                        }
                    }).get(5, TimeUnit.SECONDS);

            assertTrue("WebSocket should receive CONNECTED", awaitQueuePrefix(wsInbox, "CONNECTED") != null);
            ws.sendText("REGISTER|ws_alice|Secret123", true).get(3, TimeUnit.SECONDS);
            assertEquals("WebSocket registration should succeed", "REGISTER_SUCCESS",
                    awaitQueuePrefix(wsInbox, "REGISTER_SUCCESS"));

            ws.sendText("LOGIN|ws_alice|Secret123", true).get(3, TimeUnit.SECONDS);
            String loginOk = awaitQueuePrefix(wsInbox, "LOGIN_SUCCESS");
            assertTrue("WebSocket login should succeed", loginOk != null && loginOk.contains("ws_alice"));

            ws.sendText("PING|1700000", true).get(3, TimeUnit.SECONDS);
            String pongOk = awaitQueuePrefix(wsInbox, "PONG|1700000");
            assertEquals("PING timestamp should echo back", "PONG|1700000", pongOk);

            ws.sendText("CREATE_ROOM|CHINESE_CHECKERS|2|WebRoom|15", true).get(3, TimeUnit.SECONDS);
            String roomOk = awaitQueuePrefix(wsInbox, "CREATE_ROOM_SUCCESS");
            assertTrue("WebSocket create room should succeed", roomOk != null && roomOk.contains("WebRoom"));
            String webRoomId = roomOk.split("\\|")[1];

            HttpResponse<String> metricsRes = http.send(
                    HttpRequest.newBuilder(URI.create("http://localhost:" + webPort + "/api/metrics")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals("GET /api/metrics should return 200", 200, metricsRes.statusCode());
            assertTrue("metrics should include active rooms", metricsRes.body().contains("\"rooms\":1"));

            HttpResponse<String> dashRes = http.send(
                    HttpRequest.newBuilder(URI.create("http://localhost:" + webPort + "/dashboard")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals("GET /dashboard should return 200", 200, dashRes.statusCode());
            assertTrue("dashboard should contain monitoring title", dashRes.body().contains("SERVER MONITORING DASHBOARD"));

            // Invite, Quick Match, Reaction, and Rematch flow via second WebSocket client
            BlockingQueue<String> ws2Inbox = new LinkedBlockingQueue<>();
            StringBuilder frame2Buf = new StringBuilder();
            WebSocket ws2 = http.newWebSocketBuilder()
                    .buildAsync(URI.create("ws://localhost:" + webPort + "/ws"), new WebSocket.Listener() {
                        @Override
                        public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
                            frame2Buf.append(data);
                            if (last) {
                                ws2Inbox.offer(frame2Buf.toString());
                                frame2Buf.setLength(0);
                            }
                            webSocket.request(1);
                            return null;
                        }
                    }).get(5, TimeUnit.SECONDS);
            awaitQueuePrefix(ws2Inbox, "CONNECTED");
            ws2.sendText("REGISTER|ws_bob|Secret123", true).get(3, TimeUnit.SECONDS);
            awaitQueuePrefix(ws2Inbox, "REGISTER_SUCCESS");
            ws2.sendText("LOGIN|ws_bob|Secret123", true).get(3, TimeUnit.SECONDS);
            awaitQueuePrefix(ws2Inbox, "LOGIN_SUCCESS");

            ws.sendText("INVITE|ws_bob|" + webRoomId, true).get(3, TimeUnit.SECONDS);
            String invMsg = awaitQueuePrefix(ws2Inbox, "ROOM_INVITE|ws_alice|" + webRoomId);
            assertTrue("ws_bob should receive direct ROOM_INVITE", invMsg != null);

            ws2.sendText("QUICK_MATCH", true).get(3, TimeUnit.SECONDS);
            String quickOk = awaitQueuePrefix(ws2Inbox, "JOIN_ROOM_SUCCESS|" + webRoomId);
            assertTrue("QUICK_MATCH should join open WebRoom", quickOk != null);

            ws.sendText("START_ROOM|" + webRoomId, true).get(3, TimeUnit.SECONDS);
            String startedMsg = awaitQueuePrefix(wsInbox, "GAME_STARTED|" + webRoomId + "|15");
            assertEquals("GAME_STARTED should preserve custom 15s turn timer", "GAME_STARTED|" + webRoomId + "|15", startedMsg);

            ws.sendText("REACTION|" + webRoomId + "|🔥", true).get(3, TimeUnit.SECONDS);
            String reactMsg = awaitQueuePrefix(ws2Inbox, "REACTION|" + webRoomId + "|ws_alice|🔥");
            assertTrue("Reaction should broadcast to room members", reactMsg != null);

            ws.sendText("REMATCH|" + webRoomId, true).get(3, TimeUnit.SECONDS);
            String rematchStarted = awaitQueuePrefix(wsInbox, "GAME_STARTED|" + webRoomId + "|15");
            assertEquals("REMATCH should restart game with same room and timer", "GAME_STARTED|" + webRoomId + "|15", rematchStarted);

            // Account & password recovery over WebSocket
            ws2.sendText("REGISTER|rec_web|InitPass1|What city were you born in?|Chennai", true).get(3, TimeUnit.SECONDS);
            assertEquals("Recovery registration should succeed", "REGISTER_SUCCESS",
                    awaitQueuePrefix(ws2Inbox, "REGISTER_SUCCESS"));

            ws2.sendText("GET_RECOVERY_QUESTION|rec_web", true).get(3, TimeUnit.SECONDS);
            assertEquals("Should receive saved security question",
                    "RECOVERY_QUESTION|rec_web|What city were you born in?",
                    awaitQueuePrefix(ws2Inbox, "RECOVERY_QUESTION|rec_web|"));

            ws2.sendText("RECOVER_ACCOUNT|What city were you born in?|chennai", true).get(3, TimeUnit.SECONDS);
            assertEquals("Should recover username via question and answer",
                    "RECOVER_ACCOUNT_SUCCESS|rec_web",
                    awaitQueuePrefix(ws2Inbox, "RECOVER_ACCOUNT_SUCCESS|"));

            ws2.sendText("RECOVER_PASSWORD|rec_web|wrong|NextPass2", true).get(3, TimeUnit.SECONDS);
            assertTrue("Wrong security answer should fail reset",
                    awaitQueuePrefix(ws2Inbox, "RECOVER_PASSWORD_FAILED|") != null);

            ws2.sendText("RECOVER_PASSWORD|rec_web|CHENNAI|NextPass2", true).get(3, TimeUnit.SECONDS);
            assertEquals("Correct security answer should reset password",
                    "RECOVER_PASSWORD_SUCCESS|rec_web",
                    awaitQueuePrefix(ws2Inbox, "RECOVER_PASSWORD_SUCCESS|"));

            ws2.sendText("LOGOUT", true).get(3, TimeUnit.SECONDS);
            awaitQueuePrefix(ws2Inbox, "LOGOUT_SUCCESS");
            ws2.sendText("LOGIN|rec_web|NextPass2", true).get(3, TimeUnit.SECONDS);
            String recLoginOk = awaitQueuePrefix(ws2Inbox, "LOGIN_SUCCESS");
            assertTrue("Should log in with newly recovered password", recLoginOk != null && recLoginOk.contains("rec_web"));

            ws2.sendText("SET_RECOVERY|What is your favorite food?|Dosa", true).get(3, TimeUnit.SECONDS);
            assertEquals("Logged-in user should update recovery question",
                    "SET_RECOVERY_SUCCESS|What is your favorite food?",
                    awaitQueuePrefix(ws2Inbox, "SET_RECOVERY_SUCCESS|"));

            ws2.sendClose(WebSocket.NORMAL_CLOSURE, "done").get(3, TimeUnit.SECONDS);
            ws.sendClose(WebSocket.NORMAL_CLOSURE, "done").get(3, TimeUnit.SECONDS);
        } finally {
            webServer.stop();
            manager.shutdown();
        }
    }

    private String awaitQueuePrefix(BlockingQueue<String> queue, String prefix) throws InterruptedException {
        long deadline = System.currentTimeMillis() + 4000;
        while (System.currentTimeMillis() < deadline) {
            String msg = queue.poll(150, TimeUnit.MILLISECONDS);
            if (msg != null && msg.startsWith(prefix)) {
                return msg;
            }
        }
        return null;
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
