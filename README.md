# GameHub – Chinese Checkers

A cross-platform **online multiplayer** and **VS Computer** Chinese Checkers game supporting **2–6 players** on a classic 121-hole star board, featuring both a **responsive Web App** (HTML5 Canvas + WebSocket) and a **Java Swing Desktop Client** (TLS-encrypted TCP), sharing the exact same server, accounts, rooms, and ranked leaderboard.

## Play Online Now (Live Server)

- **Web Browser (PC & Mobile, no download required):** https://chinesecheckers-gamehub-production.up.railway.app/
- **Desktop Client (`dist/gamehub-client.jar`):** Connects automatically to `zephyr.proxy.rlwy.net:55486` over TLS.

## Quick Start (Local Build & Run)

Requires **JDK 17+** (verified on JDK 25; includes `javac`, `jar`, `keytool`, and Swing/AWT). Zero external libraries or databases are required.

### On Windows (CMD / PowerShell)
```cmd
build.bat                           :: compiles, runs all 82 tests, packages jars into dist\
java -jar dist\gamehub-server.jar   :: starts TLS TCP server (:6000) & Web HTTP/WS gateway (:8080)
java -jar dist\gamehub-client.jar   :: launches the desktop GUI client
```
Or open `http://localhost:8080/` in your browser after starting the server. `test.bat` runs only the automated test suite without packaging JARs.

### On Linux / macOS / Git Bash
```bash
./build.sh                          # compiles, runs all 82 tests, packages jars into dist/
java -jar dist/gamehub-server.jar   # starts TLS TCP server (:6000) & Web HTTP/WS gateway (:8080)
java -jar dist/gamehub-client.jar   # launches the desktop GUI client
```
`./test.sh` runs only the automated test suite without packaging JARs.

## Features

- **True 6-Pointed Star Board (121 Holes):** 61-cell central hexagon plus six 10-cell corner triangles. Winning requires moving all 10 of your marbles into the corner directly opposite your starting corner.
- **Single-Turn Multi-Jumps:** Select any marble to highlight adjacent 1-step hops and complete reachable multi-hop jump chains over any marbles (without removing jumped pieces). Moves animate step-by-step along every intermediate landing hole and advance the turn automatically.
- **2–6 Player Online & Offline VS Computer:** Play online rooms with custom room names, **Quick Match**, direct **Room Invites**, and **One-Click Rematch**, or play offline against **Easy**, **Medium**, or **Hard** AI opponents.
- **Turn Timers & Auto-Move:** Configurable **15s (Blitz)**, **30s (Classic)**, and **60s (Relaxed)** per-turn timers; if time runs out, the server automatically executes a legal move (or skips if blocked) so matches never stall.
- **45-Second Reconnect Grace Window:** Unexpected disconnects hold your session, lobby presence, and match seat for **45 seconds**. Clients reconnect in the background and send `RESUME|<sessionId>` to restore live room and board state seamlessly.
- **Account & Password Recovery:** Optional **Security Question & Answer** (preset or custom) configured during registration or anytime from your Profile card lets players **Reset Password** or **Recover Forgotten Usernames**.
- **Guest Auto-Play & Avatar DPs:** Jump straight online with automatic `Guest_XXXXXX` credentials, and pick between **Boy** and **Lady** avatars.
- **Competitive Stats & Leaderboard:** Persistent **ELO ratings** (`K = 32`), **XP & Levels**, rank tiers (**Bronze**, **Silver**, **Gold**, **Platinum**, **Diamond**), unlocked achievements, and a Top-10 ranked leaderboard (guests excluded).
- **Polish, Audio & Safety Guards:** Real-time room text chat, **Light & Deep Ocean Dark** themes, synthesized SFX & ambient music, keyboard shortcuts (`H` Hint, `P` Pause, `M` Mute, `T` Theme, `/` Chat, `Esc` Close), first-time tutorial, and active-match **Exit Confirmation** prompts.

## Multi-Computer / LAN Setup

1. Run `build.bat` (or `./build.sh`) to generate `dist/gamehub-server.jar` and `dist/gamehub-client.jar`.
2. Start `java -jar dist/gamehub-server.jar` on the host machine and allow TCP ports **`6000`** (desktop clients) and **`8080`** (web browser players) through the firewall.
3. For browser players on your LAN, open `http://<host-ip>:8080/`.
4. For desktop players, distribute `dist/gamehub-client.jar` (do not copy `data/`, `out/`, or `.git/`), open **Settings -> Server & Network**, and point it to `<host-ip>:6000`.

## Cloud Hosting (Docker PaaS)

### Option A — Railway (Web Browser URL + Desktop TCP Proxy)
1. In [Railway](https://railway.com/), choose **Deploy from GitHub Repo** (`DearDK14/ChineseCheckers-GameHub`), using `Dockerfile` and `railway.json`.
2. Attach a **Volume** mounted at `/app/data` so `accounts.db`, `stats.db`, and `server-keystore.p12` persist across redeploys.
3. Under **Networking -> Public Networking**, expose port **`8080`** for browser HTTPS/WSS play.
4. Under **Networking -> TCP Proxy**, expose port **`6000`** for desktop TLS clients.

### Option B — Fly.io (`fly.toml`)
```bash
fly auth login
fly apps create chinesecheckers-gamehub
fly volumes create gamehub_data --region sin --size 1
fly deploy
fly ips allocate-v4 --shared
```

### Option C — Generic Docker Host
```bash
docker build -t gamehub-server .
docker run -d --name gamehub --restart unless-stopped \
  -p 6000:6000 -p 8080:8080 \
  -v gamehub_data:/app/data \
  gamehub-server
```

### Configuration & System Properties
- **Server:** `GAMEHUB_PORT` / `-Dgamehub.port` (default `6000`), `GAMEHUB_WEB_PORT` / `-Dgamehub.webPort` (default `8080`), `GAMEHUB_DATA_DIR` / `-Dgamehub.dataDir` (default `data/`), `-Dgamehub.tls=false` (plain TCP debug only).
- **Desktop Client:** `-Dgamehub.defaultHost=<host> -Dgamehub.defaultPort=<port>`.

## Architecture & Project Structure

- **`server/`** — Bounded thread-pool TLS TCP server (`GameServer`), connection I/O with secret-masked logging (`ClientHandler`), protocol router & timers (`ServerManager`), PBKDF2 authentication & recovery (`AuthManager`), match stats & ELO (`StatsManager`), lobby (`LobbyManager`), rooms (`RoomManager`, `GameRoom`), Chinese Checkers rules & AI (`Board`, `MoveValidator`, `ChineseCheckersGame`, `BotMoveHelper`), and embedded HTTP/WebSocket gateway (`WebGatewayServer`).
- **`web/`** — Responsive single-page web client (`index.html`, `app.js`, `styles.css`, plus `/health` & internal `dashboard.html`).
- **`network/`** — `TlsSupport` (`TLSv1.3`/`TLSv1.2`, auto-generated PKCS12 keystore, client TOFU fingerprint verification), `GameClient`, and `ServerListener`.
- **`client/`** — Swing desktop GUI (`ChineseCheckersClient`, `BoardPanel`, `AvatarRenderer`, `SoundEngine`).
- **`model/`** — `BoardState` and `RoomInfo`.
- **`tests/`** — Dependency-free automated test suite (`82` tests across 8 suites covering board geometry, jump/hop validation, game rules, PBKDF2 auth & recovery, log sanitization, ELO/leaderboard, rooms, TLS sockets, and HTTP/WebSocket integration).

## Security & Persistence

- **Strong Hashing (`PBKDF2WithHmacSHA256`):** Passwords and normalized security recovery answers use 65,536 iterations, 256-bit keys, and per-secret 16-byte `SecureRandom` salts, with transparent upgrade for legacy hashes and an 8-attempt / 15-second brute-force lockout.
- **Log Sanitization:** `ClientHandler.sanitizeForLog` masks passwords, security answers, and session tokens (`LOGIN`, `REGISTER`, `RECOVER_PASSWORD`, `RECOVER_ACCOUNT`, `SET_RECOVERY`, `RESUME`) before printing server logs.
- **TLS Encryption:** Desktop sockets default to `TLSv1.3` / `TLSv1.2` with an auto-generated `data/server-keystore.p12`; web traffic runs over HTTPS/WSS in cloud deployments.
- **Persistent Storage:** `accounts.db`, `stats.db`, and `server-keystore.p12` live under `data/` (or `/app/data` in Docker) and are excluded from Git via `.gitignore`.
