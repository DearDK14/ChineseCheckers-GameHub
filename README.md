# GameHub – Chinese Checkers

A TLS-encrypted TCP client/server multiplayer and VS Computer Chinese Checkers game supporting 2–6 players on a true 121-hole star board, featuring Natural Water Swing UI, avatar customization, match statistics, leaderboard rankings, synthesized sound effects, reconnect recovery, and an automated test suite.

## Quick start

### On Windows (CMD / PowerShell)
```cmd
build.bat                           :: compiles, runs the test suite, packages jars into dist\
java -jar dist\gamehub-server.jar   :: terminal 1 (starts TLS server on port 6000)
java -jar dist\gamehub-client.jar   :: terminal 2, one per player
```
`test.bat` runs just the automated test suite without packaging JARs.

### On Linux / macOS / Git Bash
```bash
./build.sh                          # compiles, runs the test suite, packages jars into dist/
java -jar dist/gamehub-server.jar   # terminal 1
java -jar dist/gamehub-client.jar   # terminal 2, one per player
```
`./test.sh` runs just the automated test suite without packaging JARs.

Requires **JDK 17+** (includes `keytool` and Swing/AWT). The client is a desktop GUI application and requires a graphical display.

## Multi-Computer / LAN Setup

1. Run `build.bat` (or `./build.sh`) to produce `dist/gamehub-server.jar` and `dist/gamehub-client.jar`.
2. On the host machine, start the server (`java -jar dist/gamehub-server.jar`) and ensure TCP port `6000` is allowed through the host firewall.
3. Distribute only `dist/gamehub-client.jar` to other players (do not copy `data/`, `out/`, or `.git/`).
4. On each client machine, launch `java -jar dist/gamehub-client.jar` — it connects by default to the live online server (`zephyr.proxy.rlwy.net:55486`), or you can open **Settings -> Server & Network** to switch to a local/LAN server and click **SAVE SETTINGS**.

## Cloud Hosting 24/7 (Docker PaaS with TCP Proxy)

Because `GameServer` speaks a raw **TLS TCP** socket protocol (not HTTP), deploy the server using the included `Dockerfile`, `railway.json`, or `fly.toml`:

### Option A — Railway (Web Browser URL + Desktop TCP Proxy)
1. In [Railway](https://railway.com/), click **New Project -> Deploy from GitHub Repo** and select `DearDK14/ChineseCheckers-GameHub` (uses `Dockerfile` & `railway.json`).
2. Add a **Volume** mounted at `/app/data` so `accounts.db`, `stats.db`, and `server-keystore.p12` persist across redeploys.
3. **Browser Play (No downloads / `.jar` needed):** Under **Settings -> Networking -> Public Networking**, click **Generate Domain** and target port **`8080`**. Open the generated `https://...up.railway.app` URL in Chrome, Edge, or any mobile browser to play both **VS Computer** and **Online Multiplayer**!
4. **Desktop Client Play:** Under **Settings -> Networking -> TCP Proxy**, expose port **`6000`**. Desktop clients share the exact same accounts, rooms, matches, and leaderboard as Web Browser players.

### Option B — Fly.io (`fly.toml` Raw TCP Service)
```bash
fly auth login
fly apps create chinesecheckers-gamehub   # edit app name in fly.toml if taken
fly volumes create gamehub_data --region sin --size 1
fly deploy
fly ips allocate-v4 --shared             # or dedicated IPv4 for raw TCP
```
Once deployed, players connect using `<your-app>.fly.dev` on port `6000`.

### Option C — Generic Docker Host / Cloud VM
```bash
docker build -t gamehub-server .
docker run -d --name gamehub --restart unless-stopped -p 6000:6000 -v gamehub_data:/app/data gamehub-server
```
Server configuration overrides: `GAMEHUB_PORT` (or `PORT`), `GAMEHUB_DATA_DIR`, and `-Dgamehub.tls=false` (debug only). Client default startup overrides: `-Dgamehub.defaultHost=<host> -Dgamehub.defaultPort=<port>`.

## Architecture

- **`server/`** — Bounded thread-pool TCP/TLS server (`GameServer`), connection I/O with credential-masked logging (`ClientHandler`), routing (`ServerManager`), auth (`AuthManager`), match stats & leaderboard (`StatsManager`), lobby (`LobbyManager`), rooms (`RoomManager`), and Chinese Checkers engine (`Board`, `ChineseCheckersGame`, `MoveValidator`, `BotMoveHelper`).
- **`network/`** — `TlsSupport` (auto-generated PKCS12 server keystore + client TOFU certificate fingerprint verification on `TLSv1.3`/`TLSv1.2`), `GameClient`, and `ServerListener`.
- **`client/`** — Swing GUI (`ChineseCheckersClient`, `BoardPanel`, `AvatarRenderer`, `SoundEngine`) supporting Offline VS Computer, Online Multiplayer, Avatar DPs, Chat with context-aware AI replies, Leaderboard, and synthesized Web/JavaSound effects.
- **`model/`** — `BoardState` and `RoomInfo`.
- **`tests/`** — Dependency-free automated test suite (`81` tests covering board geometry, move validation, rules, PBKDF2 authentication & persistence, log sanitization, stats/leaderboard, rooms, TLS sockets, and WebSocket gateway integration).

## Feature notes

**True 6-pointed star board.** The board is the classic 121-hole hexagram (61-cell central hexagon plus six 10-cell point triangles). Winning requires filling all 10 holes of the corner directly opposite a player's starting corner.

**Single-Turn Multi-Jumps.** `MoveValidator` computes both adjacent 1-step hops and complete reachable jump chains (including multi-hop zig-zag jumps over any players' marbles without capturing/removing jumped marbles). Selecting any valid hop or multi-jump destination executes the full move (animating through each intermediate landing point) and immediately advances the turn to the next player — matching both `ChineseCheckersGame` and the automated test suite.

**Reconnect & Grace Window.** An unexpected disconnect keeps the player's session, lobby presence, and room membership alive for a 20-second grace window. The client automatically retries in the background and sends `RESUME|sessionId`, allowing `ServerManager` to rebind the session and resend room/game state.

**Security & Persistence.**
- **Log Sanitization:** `ClientHandler.sanitizeForLog` masks passwords in `LOGIN`/`REGISTER` commands and session tokens in `RESUME` commands before writing server logs.
- **Strong Password Hashing:** `AuthManager` uses salted **`PBKDF2WithHmacSHA256`** (65,536 iterations, 256-bit derived key, per-user 16-byte `SecureRandom` salt) with temporary failed-login throttling and transparent upgrade for legacy hashes.
- **TLS Encryption:** Connections default to `TLSv1.3` / `TLSv1.2` (`SSLSocket` / `SSLServerSocket`). The server auto-generates `data/server-keystore.p12` on first startup via JDK `keytool`. (Plain TCP debugging can be opted into with `-Dgamehub.tls=false` on both server and client.)
- **Data Storage:** Verified accounts (`data/accounts.db`), ranked online stats (`data/stats.db`), and server keys live under `data/` (excluded from Git via `.gitignore`).
