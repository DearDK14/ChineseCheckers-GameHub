# GameHub – Chinese Checkers

A TCP client/server multiplayer Chinese Checkers game supporting 2–6
players on a true 121-hole star board, with reconnect support,
chained multi-jumps, hashed authentication, and an automated test
suite.

## Quick start

### On Windows (CMD / PowerShell)
```cmd
build.bat                           :: compiles, runs the test suite, packages jars into dist\
java -jar dist\gamehub-server.jar   :: terminal 1
java -jar dist\gamehub-client.jar   :: terminal 2, one per player
```
`test.bat` runs just the test suite without packaging jars.

### On Linux / macOS / Git Bash
```bash
./build.sh                          # compiles, runs the test suite, packages jars into dist/
java -jar dist/gamehub-server.jar   # terminal 1
java -jar dist/gamehub-client.jar   # terminal 2, one per player
```
`./test.sh` runs just the test suite without packaging jars.

Requires a JDK (17+) with Swing/AWT support. The client is a desktop
GUI app — it needs a graphical display to run (won't render over a
plain SSH session without X forwarding).

## What's here

- **`server/`** — auth, lobby, room, and game-logic classes, plus
  the raw TCP networking (`GameServer`, `ClientHandler`,
  `ServerManager`). Protocol is line-based and pipe-delimited
  (`COMMAND|arg1|arg2|...`).
- **`client/`** — Swing GUI (`ChineseCheckersClient`, `BoardPanel`)
  covering connect → log in/register → lobby → room → live game,
  including chain-jump prompts and auto-reconnect.
- **`network/`** — `GameClient` (socket I/O) and `ServerListener`
  (callback interface).
- **`model/`** — `BoardState` (parses the server's board string) and
  `RoomInfo`.
- **`tests/`** — a dependency-free test suite (33 tests: board
  geometry, move validation, game logic, auth, rooms, and a full
  socket-level integration test). No JUnit — Maven Central wasn't
  reachable from the environment this was built in, so there's a
  ~100-line `SimpleTest` runner instead.

## Feature notes

**True 6-pointed star board.** The board is the classic 121-hole
hexagram: a 61-cell central hexagon plus six 10-cell point
triangles, built from two large overlapping triangles (verified by
simulation and by unit test to produce exactly 121 cells with 6
disjoint 10-cell corners for every player count 2–6). Win condition
checks the corner *opposite* each player's own start, not merely
"any" corner — an earlier version of this check was buggy and could
falsely declare a win on turn one.

**Chained multi-jumps.** After a jump, if another jump is available
from the landing square, the same player must either jump again with
that same piece or call `END_TURN` — matching standard Chinese
Checkers rules (only jumps chain, not simple hops; pieces you jump
over are not removed, so backtrack jumps are legitimately possible
and the game allows them).

**Reconnect.** An unexpected disconnect keeps the player's session,
lobby presence, and room membership alive for a 20-second grace
window. The client auto-retries in the background and sends
`RESUME|sessionId`; the server cancels the pending cleanup, rebinds
the session to the new connection, and re-sends current room/game
state so the UI picks up where it left off.

**Security.** Passwords are salted and SHA-256 hashed (never stored
or logged in plain text). Sessions expire after 2 hours of
inactivity. Usernames/passwords are validated server-side (also
closes a real bug: a `|` in a username would have corrupted the
wire protocol's delimiter-based framing).

## Known limitations / possible next steps

- 4- and 5-player corner assignments are a reasonable convention
  (documented in `Board.java`), not an official rule — Chinese
  Checkers doesn't have one universally agreed layout for those
  counts.
- No spectator mode, matchmaking/skill rating, or game history.
- Password hashing is single-round salted SHA-256, not
  bcrypt/argon2, since no external crypto dependency was reachable
  from this build environment — fine for a hobby project, swap it
  out before any real-world deployment.
- No TLS — traffic is plain TCP, suitable for a LAN or trusted
  network, not the public internet as-is.
