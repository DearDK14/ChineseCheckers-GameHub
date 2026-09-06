package tests;

import server.rooms.GameRoom;
import server.rooms.RoomManager;

import static tests.SimpleTest.*;

public class RoomManagerTest {

    public void testCreateRoomHappyPath() {

        RoomManager manager = new RoomManager();

        GameRoom room = manager.createRoom("host1", "CHINESE_CHECKERS", 4);

        assertNotNull("room should be created", room);
        assertTrue("host should be in the room", room.containsPlayer("host1"));
        assertTrue("room should exist in the manager", manager.roomExists(room.getRoomId()));
    }

    public void testCreateRoomRejectsOutOfRangePlayerCounts() {

        RoomManager manager = new RoomManager();

        assertNull("1 max player should be rejected", manager.createRoom("host1", "CHINESE_CHECKERS", 1));
        assertNull("7 max players should be rejected", manager.createRoom("host1", "CHINESE_CHECKERS", 7));
        assertNotNull("6 max players should now be accepted (star board supports it)",
                manager.createRoom("host1", "CHINESE_CHECKERS", 6));
    }

    public void testJoinAndLeaveRoom() {

        RoomManager manager = new RoomManager();

        GameRoom room = manager.createRoom("host1", "CHINESE_CHECKERS", 4);
        String roomId = room.getRoomId();

        assertTrue("second player should be able to join", manager.joinRoom(roomId, "guest1"));
        assertEquals("room should have 2 players", 2, manager.getRoom(roomId).getPlayerCount());

        assertTrue("guest should be able to leave", manager.leaveRoom(roomId, "guest1"));
        assertEquals("room should have 1 player left", 1, manager.getRoom(roomId).getPlayerCount());
    }

    public void testRoomIsRemovedWhenLastPlayerLeaves() {

        RoomManager manager = new RoomManager();

        GameRoom room = manager.createRoom("host1", "CHINESE_CHECKERS", 2);
        String roomId = room.getRoomId();

        manager.leaveRoom(roomId, "host1");

        assertFalse("room should be removed once empty", manager.roomExists(roomId));
    }

    public void testCannotJoinFullRoom() {

        RoomManager manager = new RoomManager();

        GameRoom room = manager.createRoom("host1", "CHINESE_CHECKERS", 2);
        String roomId = room.getRoomId();

        manager.joinRoom(roomId, "guest1");

        assertFalse("a 3rd player should not be able to join a 2-max room",
                manager.joinRoom(roomId, "guest2"));
    }

    public void testGetRoomsContainingFindsAllOfAPlayersRooms() {

        RoomManager manager = new RoomManager();

        GameRoom room1 = manager.createRoom("multi_user", "CHINESE_CHECKERS", 4);
        GameRoom room2 = manager.createRoom("other_host", "CHINESE_CHECKERS", 4);
        manager.joinRoom(room2.getRoomId(), "multi_user");

        assertEquals("multi_user should be found in exactly 2 rooms",
                2, manager.getRoomsContaining("multi_user").size());
    }

    public void testCreateRoomWithCustomNameAndGetAllRooms() {
        RoomManager manager = new RoomManager();
        GameRoom room1 = manager.createRoom("alice", "CHINESE_CHECKERS", 4, "Alice's Fun Room");
        assertNotNull("room with custom name should be created", room1);
        assertEquals("room name should match", "Alice's Fun Room", room1.getRoomName());
        assertEquals("getAllRooms should contain 1 room", 1, manager.getAllRooms().size());

        GameRoom room2 = manager.createRoom("bob", "CHINESE_CHECKERS", 6, "Bob's Championship");
        assertEquals("getAllRooms should contain 2 rooms", 2, manager.getAllRooms().size());
    }

    public void testRoomInfoParsing() {
        String wire = "ABC12345;My Custom Arena;dinesh;3;6;WAITING;CHINESE_CHECKERS";
        model.RoomInfo info = model.RoomInfo.parse(wire);
        assertNotNull("info should parse", info);
        assertEquals("room ID should match", "ABC12345", info.getRoomId());
        assertEquals("room name should match", "My Custom Arena", info.getRoomName());
        assertEquals("host should match", "dinesh", info.getHost());
        assertEquals("player count should be 3", 3, info.getPlayerCount());
        assertEquals("max players should be 6", 6, info.getMaxPlayers());
        assertEquals("status should be WAITING", "WAITING", info.getStatus());
        assertEquals("gameType should be CHINESE_CHECKERS", "CHINESE_CHECKERS", info.getGameType());
    }
}
