(() => {
  "use strict";

  const ROWS = 17;
  const COLS = 25;
  const CENTER_COL = 12;
  const DIRS = [[-1, -1], [-1, 1], [0, -2], [0, 2], [1, -1], [1, 1]];

  const PALETTE = [
    { name: "Red", fill: "#ef4444", dark: "#991b1b", light: "#fca5a5" },
    { name: "Blue", fill: "#2563eb", dark: "#1e3a8a", light: "#93c5fd" },
    { name: "Green", fill: "#10b981", dark: "#065f46", light: "#6ee7b7" },
    { name: "Yellow", fill: "#f59e0b", dark: "#92400e", light: "#fde68a" },
    { name: "Purple", fill: "#9333ea", dark: "#581c87", light: "#d8b4fe" },
    { name: "Orange", fill: "#f97316", dark: "#9a3412", light: "#fdba74" }
  ];

  const CORNERS_BY_COUNT = {
    2: [0, 3],
    3: [0, 2, 4],
    4: [0, 1, 3, 4],
    5: [0, 1, 2, 3, 4],
    6: [0, 1, 2, 3, 4, 5]
  };

  const CORNER_CELLS = {
    0: [[0,12],[1,11],[1,13],[2,10],[2,12],[2,14],[3,9],[3,11],[3,13],[3,15]],
    1: [[7,21],[6,20],[6,22],[5,19],[5,21],[5,23],[4,18],[4,20],[4,22],[4,24]],
    2: [[9,21],[10,20],[10,22],[11,19],[11,21],[11,23],[12,18],[12,20],[12,22],[12,24]],
    3: [[16,12],[15,11],[15,13],[14,10],[14,12],[14,14],[13,9],[13,11],[13,13],[13,15]],
    4: [[9,3],[10,2],[10,4],[11,1],[11,3],[11,5],[12,0],[12,2],[12,4],[12,6]],
    5: [[7,3],[6,2],[6,4],[5,1],[5,3],[5,5],[4,0],[4,2],[4,4],[4,6]]
  };

  function avatarSvg(type) {
    if (type === "LADY") {
      return `<svg viewBox="0 0 100 100"><defs><linearGradient id="gl" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stop-color="#f472b6"/><stop offset="100%" stop-color="#9333ea"/></linearGradient></defs><circle cx="50" cy="50" r="48" fill="url(#gl)" stroke="#ec4899" stroke-width="3"/><rect x="22" y="34" width="56" height="58" rx="28" fill="#4a2014"/><rect x="20" y="74" width="60" height="30" rx="18" fill="#ec4899"/><rect x="44" y="60" width="12" height="15" fill="#f3b68c"/><rect x="32" y="31" width="36" height="38" rx="18" fill="#facea8"/><circle cx="42" cy="48" r="3" fill="#1e293b"/><circle cx="58" cy="48" r="3" fill="#1e293b"/><path d="M44 57 Q50 63 56 57" stroke="#e11d48" stroke-width="2.5" fill="none" stroke-linecap="round"/><path d="M27 42 Q45 16 72 24 Q74 39 70 46 Q56 32 27 42Z" fill="#5a2717"/><circle cx="69" cy="31" r="4.5" fill="#fef08a"/><circle cx="69" cy="31" r="2" fill="#f43f5e"/></svg>`;
    }
    return `<svg viewBox="0 0 100 100"><defs><linearGradient id="gb" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stop-color="#38bdf8"/><stop offset="100%" stop-color="#026aa7"/></linearGradient></defs><circle cx="50" cy="50" r="48" fill="url(#gb)" stroke="#0284c7" stroke-width="3"/><rect x="18" y="72" width="64" height="34" rx="20" fill="#0f2a4a"/><polygon points="40,72 50,88 60,72" fill="#eef9fe"/><rect x="44" y="60" width="12" height="15" fill="#f3b68c"/><rect x="31" y="30" width="38" height="40" rx="19" fill="#facea8"/><circle cx="42" cy="48" r="3" fill="#1e293b"/><circle cx="58" cy="48" r="3" fill="#1e293b"/><path d="M44 57 Q50 63 56 57" stroke="#b91c1c" stroke-width="2.5" fill="none" stroke-linecap="round"/><path d="M27 42 Q46 16 69 21 Q74 34 71 42 Q53 28 27 42Z" fill="#3b2213"/></svg>`;
  }

  /**
   * Web Audio synthesizer featuring tactile water-drop SFX and the upgraded
   * polyphonic "Coral Breeze" ambient progression (Cmaj9 -> Gmaj7/B -> Am9 -> Fmaj7).
   */
  const Sound = (() => {
    let ctx = null;
    let sfx = localStorage.getItem("cc_sfx") !== "false";
    let ambience = localStorage.getItem("cc_ambience") === "true";
    let vol = Number(localStorage.getItem("cc_vol") ?? 80);
    let songTimer = null;
    let barIdx = 0;

    const PAD_CHORDS = [
      [130.81, 196.00, 246.94, 293.66], // Cmaj9
      [123.47, 196.00, 246.94, 369.99], // Gmaj7/B
      [110.00, 164.81, 246.94, 329.63], // Am9
      [ 87.31, 174.61, 220.00, 329.63]  // Fmaj7
    ];
    const MELODY_BARS = [
      [523.25, 587.33, 659.25, 783.99, 659.25, 587.33],
      [493.88, 587.33, 739.99, 587.33, 493.88, 392.00],
      [440.00, 523.25, 659.25, 783.99, 659.25, 523.25],
      [349.23, 440.00, 523.25, 659.25, 587.33, 523.25]
    ];

    function ensureCtx() {
      if (!ctx) {
        const AC = window.AudioContext || window.webkitAudioContext;
        if (AC) ctx = new AC();
      }
      if (ctx && ctx.state === "suspended") ctx.resume().catch(() => {});
      return ctx;
    }

    function playTone(notes, scale = 0.25, force = false, waveType = "sine") {
      if ((!force && !sfx) || vol <= 0) return;
      const ac = ensureCtx();
      if (!ac) return;
      let t = ac.currentTime;
      const master = (vol / 100) * scale;
      for (const [f0, f1, ms] of notes) {
        const osc = ac.createOscillator();
        const gain = ac.createGain();
        osc.type = waveType;
        osc.frequency.setValueAtTime(f0, t);
        osc.frequency.linearRampToValueAtTime(f1, t + ms / 1000);
        gain.gain.setValueAtTime(0.001, t);
        gain.gain.linearRampToValueAtTime(master, t + 0.012);
        gain.gain.exponentialRampToValueAtTime(0.0005, t + ms / 1000);
        osc.connect(gain);
        gain.connect(ac.destination);
        osc.start(t);
        osc.stop(t + ms / 1000 + 0.02);
        t += ms / 1000;
      }
    }

    function playCoralBreezeBar() {
      if (!ambience || vol <= 0) return;
      const ac = ensureCtx();
      if (!ac) return;
      const t0 = ac.currentTime + 0.02;
      const chord = PAD_CHORDS[barIdx % PAD_CHORDS.length];
      const melody = MELODY_BARS[barIdx % MELODY_BARS.length];
      barIdx++;
      const master = (vol / 100) * 0.075;

      chord.forEach((freq, idx) => {
        const osc = ac.createOscillator();
        const gain = ac.createGain();
        osc.type = idx === 0 ? "triangle" : "sine";
        osc.frequency.setValueAtTime(freq, t0);
        gain.gain.setValueAtTime(0.0005, t0);
        gain.gain.linearRampToValueAtTime(master * (idx === 0 ? 0.85 : 0.45), t0 + 0.45);
        gain.gain.linearRampToValueAtTime(0.0005, t0 + 2.35);
        osc.connect(gain);
        gain.connect(ac.destination);
        osc.start(t0);
        osc.stop(t0 + 2.4);
      });

      const stepSec = 2.4 / melody.length;
      melody.forEach((freq, nIdx) => {
        const nt = t0 + nIdx * stepSec;
        const osc = ac.createOscillator();
        const gain = ac.createGain();
        osc.type = "sine";
        osc.frequency.setValueAtTime(freq, nt);
        gain.gain.setValueAtTime(0.0005, nt);
        gain.gain.linearRampToValueAtTime(master * 0.9, nt + 0.025);
        gain.gain.exponentialRampToValueAtTime(0.0005, nt + stepSec * 0.95);
        osc.connect(gain);
        gain.connect(ac.destination);
        osc.start(nt);
        osc.stop(nt + stepSec);
      });
    }

    function updateAmbience() {
      if (songTimer) { clearInterval(songTimer); songTimer = null; }
      if (ambience && vol > 0) {
        playCoralBreezeBar();
        songTimer = setInterval(playCoralBreezeBar, 2400);
      }
    }

    return {
      get sfx() { return sfx; },
      get ambience() { return ambience; },
      get vol() { return vol; },
      configure(s, a, v) {
        sfx = s; ambience = a; vol = v;
        localStorage.setItem("cc_sfx", String(s));
        localStorage.setItem("cc_ambience", String(a));
        localStorage.setItem("cc_vol", String(v));
        updateAmbience();
      },
      unlock: () => { if (ambience && !songTimer) updateAmbience(); },
      select: () => playTone([[580, 740, 50]], 0.22),
      move: () => playTone([[523, 659, 90]], 0.28),
      jump: () => playTone([[587, 622, 65], [784, 880, 95]], 0.30),
      invalid: () => playTone([[210, 155, 85]], 0.24),
      chat: () => playTone([[740, 880, 70]], 0.20),
      reaction: () => playTone([[784, 1046, 70], [1175, 1318, 80]], 0.22),
      invite: () => playTone([[587, 587, 75], [880, 880, 85], [1175, 1175, 130]], 0.28),
      rematch: () => playTone([[440, 523, 80], [659, 880, 120]], 0.28),
      tickWarning: () => playTone([[660, 620, 36]], 0.14),
      win: () => playTone([[523, 523, 95], [659, 659, 95], [784, 784, 105], [1046, 1046, 220]], 0.34),
      lose: () => playTone([[392, 349, 140], [294, 261, 210]], 0.28),
      test: (v) => { const old = vol; vol = v; playTone([[523, 523, 80], [659, 659, 85], [784, 1046, 150]], 0.32, true); vol = old; }
    };
  })();

  function isValidCell(r, c) {
    if (r < 0 || r >= ROWS || c < 0 || c >= COLS || (r + c) % 2 !== 0) return false;
    const distBot = ROWS - 1 - r;
    const inUp = r <= 12 && c >= CENTER_COL - r && c <= CENTER_COL + r;
    const inDown = r >= 4 && c >= CENTER_COL - distBot && c <= CENTER_COL + distBot;
    return inUp || inDown;
  }

  const ALL_CELLS = [];
  for (let r = 0; r < ROWS; r++) {
    for (let c = 0; c < COLS; c++) {
      if (isValidCell(r, c)) ALL_CELLS.push([r, c]);
    }
  }

  function parseBoardString(raw) {
    const map = {};
    if (!raw) return map;
    const re = /(\d+),(\d+)=(null|[^,}]+?)(?=,\s*\d+,\d+=|\})/g;
    let m;
    while ((m = re.exec(raw)) !== null) {
      if (m[3] !== "null") map[`${m[1]},${m[2]}`] = m[3];
    }
    return map;
  }

  function getValidHops(board, r, c) {
    const out = [];
    for (const [dr, dc] of DIRS) {
      const nr = r + dr, nc = c + dc;
      if (isValidCell(nr, nc) && !board[`${nr},${nc}`]) out.push([nr, nc]);
    }
    return out;
  }

  function getValidJumpsWithPaths(board, startR, startC) {
    const visited = new Set([`${startR},${startC}`]);
    const queue = [{ r: startR, c: startC, path: [[startR, startC]] }];
    const destMap = new Map();
    while (queue.length > 0) {
      const cur = queue.shift();
      for (const [dr, dc] of DIRS) {
        const mr = cur.r + dr, mc = cur.c + dc;
        const lr = cur.r + dr * 2, lc = cur.c + dc * 2;
        if (!isValidCell(lr, lc)) continue;
        const midOccupied = (mr === startR && mc === startC) ? false : Boolean(board[`${mr},${mc}`]);
        const landOccupied = (lr === startR && lc === startC) ? false : Boolean(board[`${lr},${lc}`]);
        const key = `${lr},${lc}`;
        if (midOccupied && !landOccupied && !visited.has(key)) {
          visited.add(key);
          const nextPath = [...cur.path, [lr, lc]];
          destMap.set(key, nextPath);
          queue.push({ r: lr, c: lc, path: nextPath });
        }
      }
    }
    return destMap;
  }

  function targetCornerForPlayer(players, player) {
    const idx = players.indexOf(player);
    const corners = CORNERS_BY_COUNT[players.length];
    if (idx < 0 || !corners) return 0;
    return (corners[idx] + 3) % 6;
  }

  function countPiecesInTarget(board, players, player) {
    const tc = targetCornerForPlayer(players, player);
    let count = 0;
    for (const [r, c] of CORNER_CELLS[tc]) {
      if (board[`${r},${c}`] === player) count++;
    }
    return count;
  }

  function readJsonSet(key) {
    try {
      return new Set(JSON.parse(localStorage.getItem(key) || "[]"));
    } catch { return new Set(); }
  }

  function writeJsonSet(key, set) {
    localStorage.setItem(key, JSON.stringify([...set].slice(0, 30)));
  }

  const state = {
    ws: null,
    connected: false,
    sessionId: null,
    username: null,
    guestId: sessionStorage.getItem("cc_guest_id") || ("Guest_" + Math.random().toString(16).slice(2, 8).toUpperCase()),
    avatarDp: localStorage.getItem("cc_avatar_dp") || "BOY",
    theme: localStorage.getItem("cc_theme") || "light",
    aiWins: Number(localStorage.getItem("cc_ai_wins") || 0),
    aiGames: Number(localStorage.getItem("cc_ai_games") || 0),
    onlineWins: 0,
    onlineGames: 0,
    onlineElo: 1000,
    onlineXp: 0,
    onlineLevel: 1,
    onlineTier: "Silver",
    achievements: ["Rookie Explorer"],
    leaderboard: [],
    onlineUsers: [],
    friends: readJsonSet("cc_friends"),
    blocked: readJsonSet("cc_blocked"),
    recentPlayers: [...readJsonSet("cc_recent")],
    pingLatencyMs: null,
    heartbeatTimer: null,
    pendingInvite: null,
    aiPlayersCount: 2,
    aiDifficulty: "MEDIUM",
    aiTurnDuration: 30,
    onlinePlayersCount: 2,
    onlineTurnDuration: 30,
    currentRoomTurnDuration: 30,
    currentRoomId: null,
    currentRoomName: "",
    roomPlayers: [],
    isHost: false,
    pendingRoomAction: null,
    isGameActive: false,
    isAiMode: false,
    isPaused: false,
    players: [],
    board: {},
    currentPlayer: null,
    selectedCell: null,
    hops: [],
    jumpsMap: new Map(),
    totalMoves: 0,
    turnSeconds: 30,
    gameStartMs: 0,
    pauseStartMs: 0,
    turnInterval: null,
    clockInterval: null,
    aiTimeout: null,
    pendingAuthIntent: null,
    menuAngle: 0,
    activeView: "view-menu"
  };
  sessionStorage.setItem("cc_guest_id", state.guestId);

  const $ = (id) => document.getElementById(id);

  function applyTheme() {
    document.documentElement.setAttribute("data-theme", state.theme);
    $("btn-theme-toggle").textContent = state.theme === "dark" ? "☀️" : "🌙";
    $("app-shell").style.zoom = "";
  }

  function showView(viewId) {
    state.activeView = viewId;
    document.querySelectorAll(".view").forEach((el) => el.classList.remove("active"));
    $(viewId).classList.add("active");
    refreshAccountHeader();
    if (viewId === "view-game") renderGameBoard();
  }

  function openModal(modalId) {
    $("modal-backdrop").classList.remove("hidden");
    document.querySelectorAll(".modal-box").forEach((m) => m.classList.add("hidden"));
    $(modalId).classList.remove("hidden");
  }

  function closeModals() {
    $("modal-backdrop").classList.add("hidden");
    document.querySelectorAll(".modal-box").forEach((m) => m.classList.add("hidden"));
  }

  function effectiveName() {
    return state.username || state.guestId;
  }

  function recordRecentPlayers(list) {
    const me = effectiveName();
    let changed = false;
    for (const p of list || []) {
      if (!p || p === me || isBot(p)) continue;
      if (!state.recentPlayers.includes(p)) {
        state.recentPlayers.unshift(p);
        changed = true;
      }
    }
    if (changed) {
      state.recentPlayers = state.recentPlayers.slice(0, 12);
      writeJsonSet("cc_recent", new Set(state.recentPlayers));
    }
  }

  function refreshAccountHeader() {
    $("topbar-avatar").innerHTML = avatarSvg(state.avatarDp);
    const nameTag = $("topbar-name-tag");
    if (state.username) {
      nameTag.textContent = "@" + state.username;
      nameTag.classList.remove("hidden");
    } else if (state.isGameActive || state.activeView === "view-lobby" || state.activeView === "view-room" || state.activeView === "view-game") {
      nameTag.textContent = state.guestId + " (Guest Mode)";
      nameTag.classList.remove("hidden");
    } else {
      nameTag.classList.add("hidden");
    }
    document.querySelectorAll("[data-dp-icon]").forEach((el) => {
      el.innerHTML = avatarSvg(el.dataset.dpIcon);
    });
    document.querySelectorAll(".dp-choice").forEach((btn) => {
      btn.classList.toggle("active", btn.dataset.dp === state.avatarDp);
    });
  }

  function updateConnBadge() {
    const el = $("btn-conn-status");
    if (!state.connected) {
      el.textContent = "◌ Connecting...";
      el.className = "conn-badge connecting";
    } else {
      const rtt = state.pingLatencyMs != null ? ` • ${state.pingLatencyMs}ms` : "";
      el.textContent = `● ONLINE${rtt}`;
      el.className = "conn-badge online";
    }
  }

  function statsSummaryHtml() {
    const oLoss = Math.max(0, state.onlineGames - state.onlineWins);
    const oPct = state.onlineGames > 0 ? Math.round((state.onlineWins * 100) / state.onlineGames) : 0;
    const aLoss = Math.max(0, state.aiGames - state.aiWins);
    const aPct = state.aiGames > 0 ? Math.round((state.aiWins * 100) / state.aiGames) : 0;
    const favMode = state.onlineGames >= state.aiGames && state.onlineGames > 0 ? "Online Multiplayer" : "VS Computer";
    const onlineLine = state.username
      ? `<b>${state.onlineWins}W</b> - ${oLoss}L / ${state.onlineGames} Games (${oPct}%)`
      : "Sign in with Player ID to track Online Ranks";
    return `<span style="color:#0284c7;font-weight:700">Online:</span> ${onlineLine}<br>`
      + `<span style="color:#059669;font-weight:700">VS Computer:</span> <b>${state.aiWins}W</b> - ${aLoss}L / ${state.aiGames} Games (${aPct}%)<br>`
      + `<span style="color:#d97706;font-weight:700">Favorite Mode:</span> ${favMode}`;
  }

  function refreshProfileRankCard() {
    $("profile-tier-pill").textContent = state.username ? state.onlineTier : "Guest";
    $("profile-elo-val").textContent = state.username ? `ELO ${state.onlineElo}` : "Unranked";
    $("profile-level-val").textContent = `Lv. ${state.onlineLevel}`;
    const xpMod = state.onlineXp % 100;
    $("profile-xp-fill").style.width = `${xpMod}%`;
    $("profile-xp-label").textContent = `${xpMod} / 100 XP (Total ${state.onlineXp} XP)`;
    $("profile-achievements-box").innerHTML = (state.achievements || ["Rookie Explorer"])
      .map((a) => `<span class="ach-pill">🏅 ${escapeHtml(a)}</span>`).join("");
  }

  function refreshLeaderboardModal() {
    $("lb-my-stats").innerHTML = statsSummaryHtml();
    const box = $("lb-rows");
    if (!state.leaderboard.length) {
      box.innerHTML = `<div class="empty-msg">${state.connected ? "No online ranked games yet — finish a multiplayer match!" : "Connect online to load rankings."}</div>`;
      return;
    }
    box.innerHTML = state.leaderboard.map((entry, idx) => {
      const pct = entry.games > 0 ? Math.round((entry.wins * 100) / entry.games) : 0;
      const isMe = entry.user === state.username;
      return `<div class="lb-row ${isMe ? "me" : ""}">
        <span>#${idx + 1} ${idx === 0 ? "🏆" : ""} @${escapeHtml(entry.user)}${isMe ? " (You)" : ""} <small class="tier-badge">${escapeHtml(entry.tier)}</small></span>
        <span style="color:#059669">${entry.elo} ELO • ${entry.wins}W/${entry.games}G (${pct}%)</span>
      </div>`;
    }).join("");
  }

  function refreshPlayersModal() {
    const me = effectiveName();
    const onlineBox = $("players-online-list");
    const others = state.onlineUsers.filter((u) => u && u !== me);
    if (!others.length) {
      onlineBox.innerHTML = `<div class="empty-msg">No other players online right now.</div>`;
    } else {
      onlineBox.innerHTML = others.map((u) => {
        const isFr = state.friends.has(u);
        const isBlk = state.blocked.has(u);
        const canInv = Boolean(state.currentRoomId && !isBlk);
        return `<div class="lb-row">
          <span>● @${escapeHtml(u)}${isFr ? " ⭐" : ""}${isBlk ? " 🚫" : ""}</span>
          <div class="inline-actions">
            ${canInv ? `<button class="btn btn-green btn-xs p-inv-btn" data-user="${escapeHtml(u)}">Invite</button>` : ""}
            <button class="btn btn-white btn-xs p-fr-btn" data-user="${escapeHtml(u)}">${isFr ? "★" : "☆ Friend"}</button>
            <button class="btn btn-white btn-xs p-blk-btn" data-user="${escapeHtml(u)}">${isBlk ? "Unblock" : "Block"}</button>
          </div>
        </div>`;
      }).join("");
    }

    const recentBox = $("players-recent-list");
    if (!state.recentPlayers.length) {
      recentBox.innerHTML = `<div class="empty-msg">Play a match to see recent opponents.</div>`;
    } else {
      recentBox.innerHTML = state.recentPlayers.map((u) => `
        <div class="lb-row">
          <span>@${escapeHtml(u)}</span>
          <span style="color:var(--muted);font-size:11px">${state.onlineUsers.includes(u) ? "● Online" : "Offline"}</span>
        </div>
      `).join("");
    }

    onlineBox.querySelectorAll(".p-inv-btn").forEach((b) => {
      b.onclick = () => sendWs("INVITE", b.dataset.user, state.currentRoomId);
    });
    onlineBox.querySelectorAll(".p-fr-btn").forEach((b) => {
      b.onclick = () => {
        const u = b.dataset.user;
        if (state.friends.has(u)) state.friends.delete(u); else state.friends.add(u);
        writeJsonSet("cc_friends", state.friends);
        refreshPlayersModal();
      };
    });
    onlineBox.querySelectorAll(".p-blk-btn").forEach((b) => {
      b.onclick = () => {
        const u = b.dataset.user;
        if (state.blocked.has(u)) state.blocked.delete(u); else state.blocked.add(u);
        writeJsonSet("cc_blocked", state.blocked);
        refreshPlayersModal();
      };
    });

    const inviteChips = $("room-online-invite-chips");
    if (inviteChips) {
      const invitable = others.filter((u) => !state.roomPlayers.includes(u) && !state.blocked.has(u)).slice(0, 6);
      inviteChips.innerHTML = invitable.length
        ? invitable.map((u) => `<button class="btn btn-white btn-xs quick-inv-chip" data-user="${escapeHtml(u)}">+ Invite ${escapeHtml(u)}</button>`).join("")
        : `<small class="muted-text">No idle players to invite right now — share Room Code <b>${escapeHtml(state.currentRoomId || "")}</b>!</small>`;
      inviteChips.querySelectorAll(".quick-inv-chip").forEach((b) => {
        b.onclick = () => {
          sendWs("INVITE", b.dataset.user, state.currentRoomId);
          b.disabled = true;
          b.textContent = "✓ Sent";
        };
      });
    }
  }

  function escapeHtml(s) {
    return String(s).replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", "\"": "&quot;", "'": "&#39;" }[c]));
  }

  // --- WebSocket Connection & Heartbeat ---
  function startHeartbeat() {
    if (state.heartbeatTimer) clearInterval(state.heartbeatTimer);
    sendWs("PING", String(Date.now()));
    state.heartbeatTimer = setInterval(() => {
      if (state.connected && state.ws && state.ws.readyState === WebSocket.OPEN) {
        sendWs("PING", String(Date.now()));
      }
    }, 10000);
  }

  function connectWebSocket(onReady) {
    if (state.ws && state.ws.readyState === WebSocket.OPEN) {
      if (onReady) onReady();
      return;
    }
    if (state.ws && state.ws.readyState === WebSocket.CONNECTING) {
      if (onReady) setTimeout(() => connectWebSocket(onReady), 200);
      return;
    }

    const proto = location.protocol === "https:" ? "wss:" : "ws:";
    const ws = new WebSocket(`${proto}//${location.host}/ws`);
    state.ws = ws;
    updateConnBadge();

    ws.onopen = () => {
      state.connected = true;
      updateConnBadge();
      startHeartbeat();
      const savedSid = sessionStorage.getItem("cc_session_id");
      if (savedSid && !state.sessionId) {
        ws.send(`RESUME|${savedSid}`);
      }
      if (onReady) onReady();
    };

    ws.onmessage = (evt) => handleServerMessage(evt.data);

    ws.onclose = () => {
      state.connected = false;
      state.sessionId = null;
      if (state.heartbeatTimer) { clearInterval(state.heartbeatTimer); state.heartbeatTimer = null; }
      updateConnBadge();
      setTimeout(() => { if (!state.connected) connectWebSocket(); }, 2500);
    };
  }

  function sendWs(...parts) {
    const line = parts.join("|");
    if (state.ws && state.ws.readyState === WebSocket.OPEN) {
      state.ws.send(line);
    } else {
      connectWebSocket(() => state.ws.send(line));
    }
  }

  function ensureOnlineSession(callback) {
    connectWebSocket(() => {
      if (state.sessionId) {
        callback();
        return;
      }
      state.pendingRoomAction = callback;
      const gId = state.guestId;
      state.pendingAuthIntent = { user: gId, pass: "pass_" + gId, isGuest: true };
      sendWs("REGISTER", gId, state.pendingAuthIntent.pass);
    });
  }

  function showReactionBurst(sender, emoji) {
    const layer = $("board-reaction-layer");
    if (!layer) return;
    const node = document.createElement("div");
    node.className = "reaction-burst";
    node.textContent = `${sender}: ${emoji}`;
    node.style.left = `${30 + Math.random() * 40}%`;
    layer.appendChild(node);
    Sound.reaction();
    setTimeout(() => node.remove(), 2200);
  }

  function handleServerMessage(raw) {
    const parts = raw.split("|");
    const cmd = parts[0];

    switch (cmd) {
      case "CONNECTED":
        break;
      case "PONG":
        if (parts[1]) {
          const sent = Number(parts[1]);
          if (Number.isFinite(sent) && sent > 0) {
            state.pingLatencyMs = Math.max(1, Date.now() - sent);
            updateConnBadge();
          }
        }
        break;
      case "REGISTER_SUCCESS":
        if (state.pendingAuthIntent) {
          const { user, pass } = state.pendingAuthIntent;
          sendWs("LOGIN", user, pass);
        } else {
          setAuthMsg("✓ Account created! You can now log in.", "ok");
        }
        break;
      case "REGISTER_FAILED":
        if (state.pendingAuthIntent && state.pendingAuthIntent.isGuest) {
          const { user, pass } = state.pendingAuthIntent;
          sendWs("LOGIN", user, pass);
        } else {
          state.pendingAuthIntent = null;
          resetAuthSubmitBtns();
          setAuthMsg(parts[1] || "Registration failed.", "err");
        }
        break;
      case "LOGIN_SUCCESS":
      case "RESUME_SUCCESS":
        resetAuthSubmitBtns();
        state.sessionId = parts[1];
        sessionStorage.setItem("cc_session_id", state.sessionId);
        if (state.pendingAuthIntent && !state.pendingAuthIntent.isGuest) {
          state.username = parts[2];
          localStorage.setItem("cc_last_user", state.username);
        } else if (parts[2] && !parts[2].startsWith("Guest_")) {
          state.username = parts[2];
        }
        state.pendingAuthIntent = null;
        refreshAccountHeader();
        if (cmd === "LOGIN_SUCCESS" && !$("modal-auth").classList.contains("hidden")) closeModals();
        sendWs("LOBBY");
        if (state.pendingRoomAction) {
          const fn = state.pendingRoomAction;
          state.pendingRoomAction = null;
          fn();
        }
        break;
      case "RESUME_FAILED":
        sessionStorage.removeItem("cc_session_id");
        break;
      case "LOGIN_FAILED":
        resetAuthSubmitBtns();
        if (state.pendingAuthIntent && state.pendingAuthIntent.isGuest) {
          state.guestId = "Guest_" + Math.random().toString(16).slice(2, 8).toUpperCase();
          sessionStorage.setItem("cc_guest_id", state.guestId);
          state.pendingAuthIntent = { user: state.guestId, pass: "pass_" + state.guestId, isGuest: true };
          sendWs("REGISTER", state.guestId, state.pendingAuthIntent.pass);
        } else {
          state.pendingAuthIntent = null;
          setAuthMsg(parts[1] || "Invalid username or password.", "err");
        }
        break;
      case "LOGOUT_SUCCESS":
        state.sessionId = null;
        sessionStorage.removeItem("cc_session_id");
        state.username = null;
        state.onlineWins = 0;
        state.onlineGames = 0;
        state.onlineElo = 1000;
        state.onlineXp = 0;
        state.onlineLevel = 1;
        state.onlineTier = "Silver";
        state.achievements = ["Rookie Explorer"];
        state.currentRoomId = null;
        refreshAccountHeader();
        showView("view-menu");
        break;
      case "RECOVERY_QUESTION": {
        const user = parts[1] || "", q = parts[2] || "";
        if (state.username && user === state.username && $("auth-guest-view").classList.contains("hidden")) {
          $("profile-recovery-status").textContent = `🛡️ Security Question: ${q}`;
        } else {
          $("rec-pass-user").value = user;
          $("rec-pass-question-text").textContent = q;
          $("rec-pass-step2").classList.remove("hidden");
          setAuthMsg("Answer your security question and choose a new password.", "info");
        }
        break;
      }
      case "RECOVERY_QUESTION_FAILED":
        if (state.username && $("auth-guest-view").classList.contains("hidden")) {
          $("profile-recovery-status").textContent = "🛡️ No recovery question set yet. Add one below!";
        } else {
          $("rec-pass-step2").classList.add("hidden");
          setAuthMsg(parts[1] || "No recovery question found for this account.", "err");
        }
        break;
      case "RECOVER_PASSWORD_SUCCESS": {
        resetAuthSubmitBtns();
        const user = parts[1] || "";
        $("login-user").value = user;
        $("login-pass").value = "";
        $("rec-pass-answer").value = "";
        $("rec-pass-new").value = "";
        $("rec-pass-confirm").value = "";
        $("rec-pass-step2").classList.add("hidden");
        $("tab-login").click();
        setAuthMsg(`✓ Password updated for @${user}! You can now log in.`, "ok");
        break;
      }
      case "RECOVER_PASSWORD_FAILED":
        resetAuthSubmitBtns();
        setAuthMsg(parts[1] || "Password recovery failed.", "err");
        break;
      case "RECOVER_ACCOUNT_SUCCESS": {
        resetAuthSubmitBtns();
        const foundList = (parts[1] || "").split(",").filter(Boolean);
        const primary = foundList[0] || "";
        state.recoveredUsername = primary;
        $("rec-acct-found-text").textContent = foundList.length > 1
          ? `Found accounts: ${foundList.map((u) => "@" + u).join(", ")}`
          : `Recovered Account: @${primary}`;
        $("rec-acct-result").classList.remove("hidden");
        setAuthMsg("✓ Account found!", "ok");
        break;
      }
      case "RECOVER_ACCOUNT_FAILED":
        resetAuthSubmitBtns();
        $("rec-acct-result").classList.add("hidden");
        setAuthMsg(parts[1] || "No matching account found.", "err");
        break;
      case "SET_RECOVERY_SUCCESS":
        $("prof-sec-answer").value = "";
        $("prof-rec-msg").textContent = "✓ Security question saved!";
        $("prof-rec-msg").className = "status-msg ok";
        $("profile-recovery-status").textContent = `🛡️ Security Question: ${parts[1] || ""}`;
        $("form-set-recovery").classList.add("hidden");
        break;
      case "SET_RECOVERY_FAILED":
        $("prof-rec-msg").textContent = parts[1] || "Could not save security question.";
        $("prof-rec-msg").className = "status-msg err";
        break;
      case "PLAYER_STATS":
        if (parts[1] === state.username) {
          state.onlineWins = Number(parts[2] || 0);
          state.onlineGames = Number(parts[3] || 0);
          state.onlineElo = Number(parts[4] || 1000);
          state.onlineXp = Number(parts[5] || 0);
          state.onlineLevel = Number(parts[6] || 1);
          state.onlineTier = parts[7] || "Silver";
          state.achievements = parts[8] ? parts[8].split(",").filter(Boolean) : ["Rookie Explorer"];
          refreshProfileRankCard();
          $("profile-stats-box").innerHTML = statsSummaryHtml();
          $("lb-my-stats").innerHTML = statsSummaryHtml();
        }
        break;
      case "LEADERBOARD": {
        const payload = parts[1] || "";
        state.leaderboard = payload ? payload.split(";").map((item) => {
          const [u, w, g, elo, tier] = item.split(",");
          return { user: u, wins: Number(w || 0), games: Number(g || 0), elo: Number(elo || 1000), tier: tier || "Silver" };
        }).filter((x) => x.user) : [];
        refreshLeaderboardModal();
        break;
      }
      case "LOBBY_UPDATE": {
        const rawUsers = parts[1] || "";
        state.onlineUsers = rawUsers.split(",").map((s) => s.trim()).filter(Boolean);
        refreshPlayersModal();
        break;
      }
      case "ROOMS_LIST":
        renderOpenRooms(parts[1] || "");
        break;
      case "CREATE_ROOM_SUCCESS":
        state.currentRoomId = parts[1];
        state.currentRoomName = parts[2] || `${effectiveName()}'s Room`;
        state.currentRoomTurnDuration = state.onlineTurnDuration;
        state.isHost = true;
        state.roomPlayers = [effectiveName()];
        renderWaitingRoom();
        refreshPlayersModal();
        showView("view-room");
        sendWs("LOBBY");
        break;
      case "JOIN_ROOM_SUCCESS":
        state.currentRoomId = parts[1];
        state.currentRoomName = parts[2] || `Room ${parts[1]}`;
        state.isHost = false;
        renderWaitingRoom();
        refreshPlayersModal();
        showView("view-room");
        sendWs("LOBBY");
        break;
      case "CREATE_ROOM_FAILED":
      case "JOIN_ROOM_FAILED":
      case "START_ROOM_FAILED":
      case "REMATCH_FAILED":
      case "INVITE_FAILED":
      case "ERROR":
        showBannerAlert(parts[1] || "Operation could not complete.");
        break;
      case "ROOM_INVITE": {
        const fromUser = parts[1], roomId = parts[2], roomName = parts[3] || roomId;
        if (state.blocked.has(fromUser)) break;
        state.pendingInvite = { fromUser, roomId, roomName };
        $("invite-toast-text").textContent = `📩 @${fromUser} invited you to "${roomName}" [${roomId}]`;
        $("invite-toast").classList.remove("hidden");
        Sound.invite();
        break;
      }
      case "ROOM_UPDATE":
        if (parts[1] === state.currentRoomId) {
          // Server sends: ROOM_UPDATE|roomId|STATUS|p1,p2, (4 parts) or optional extended form
          if (parts.length <= 4) {
            state.roomPlayers = (parts[3] || "").split(",").filter(Boolean);
            state.isHost = state.roomPlayers[0] === effectiveName();
            $("room-capacity").textContent = `Players: ${state.roomPlayers.length} / ${state.onlinePlayersCount || 6}`;
          } else {
            state.currentRoomName = parts[2] || state.currentRoomName;
            const hostName = parts[3];
            state.isHost = hostName === effectiveName();
            state.roomPlayers = (parts[4] || "").split(",").filter(Boolean);
            $("room-capacity").textContent = `Players: ${parts[5] || state.roomPlayers.length} / ${parts[6] || 6}`;
          }
          renderWaitingRoom();
          refreshPlayersModal();
        }
        break;
      case "LEAVE_ROOM_SUCCESS":
        cleanupGameTimers();
        state.isGameActive = false;
        state.currentRoomId = null;
        showView("view-lobby");
        sendWs("LIST_ROOMS");
        break;
      case "GAME_STARTED":
        if (parts[1] === state.currentRoomId || !state.currentRoomId) {
          state.currentRoomId = parts[1];
          if (parts[2]) state.currentRoomTurnDuration = Number(parts[2]) || 30;
          closeModals();
          startMultiplayerGameUi();
          Sound.rematch();
          sendWs("GAME_STATE", state.currentRoomId);
        }
        break;
      case "GAME_STATE":
        if (!state.isAiMode && parts[1] === state.currentRoomId) {
          state.currentPlayer = parts[3];
          state.board = parseBoardString(parts[4]);
          if (state.roomPlayers.length >= 2) {
            state.players = [...state.roomPlayers];
          } else {
            const seen = [...new Set(Object.values(state.board))];
            if (seen.length >= 2) state.players = seen;
          }
          recordRecentPlayers(state.players);
          state.selectedCell = null;
          state.hops = [];
          state.jumpsMap = new Map();
          renderPlayerCards();
          updateTurnHud();
          renderGameBoard();
          resetTurnTimer();
        }
        break;
      case "TURN_CHANGED":
        if (!state.isAiMode && parts[1] === state.currentRoomId) {
          Sound.move();
          state.totalMoves++;
          state.currentPlayer = parts[2];
          updateTurnHud();
          resetTurnTimer();
        }
        break;
      case "MOVE_FAILED":
        Sound.invalid();
        $("east-status-msg").textContent = parts[1] || "Invalid move";
        break;
      case "REACTION":
        if (parts[1] === state.currentRoomId) {
          const sender = parts[2], emoji = parts[3];
          if (!state.blocked.has(sender)) {
            showReactionBurst(sender === effectiveName() ? "You" : sender, emoji);
          }
        }
        break;
      case "CHAT":
        if (parts[1] === state.currentRoomId) {
          const sender = parts[2];
          if (!state.blocked.has(sender)) {
            const msg = parts.slice(3).join("|");
            appendChat(sender === effectiveName() ? "You" : sender, msg);
          }
        }
        break;
      case "GAME_FINISHED":
        if (!state.isAiMode && parts[1] === state.currentRoomId) {
          const winner = parts[2];
          const reason = parts[3] || "NORMAL";
          const won = winner === effectiveName();
          finishMatchUi(won, reason === "EXIT" ? `${parts[4] || "Player"} left the game.` : `${winner} reached the target!`);
        }
        break;
    }
  }

  function showBannerAlert(text) {
    $("invite-toast-text").textContent = "⚠ " + text;
    $("btn-invite-accept").classList.add("hidden");
    $("invite-toast").classList.remove("hidden");
    setTimeout(() => {
      $("invite-toast").classList.add("hidden");
      $("btn-invite-accept").classList.remove("hidden");
    }, 3600);
  }

  function renderOpenRooms(payload) {
    const box = $("open-rooms-list");
    if (!payload) {
      box.innerHTML = `<div class="empty-msg">No open rooms right now. Create one or click Quick Match!</div>`;
      return;
    }
    const items = payload.split("#").map((row) => {
      const [id, name, host, count, max, status, _gt, turnSec] = row.split(";");
      return { id, name, host, count, max, status, turnSec: Number(turnSec || 30) };
    }).filter((r) => r.id && r.status === "WAITING");

    if (!items.length) {
      box.innerHTML = `<div class="empty-msg">No waiting rooms available. Click ⚡ Quick Match!</div>`;
      return;
    }
    box.innerHTML = items.map((r) => `
      <div class="room-item">
        <div>
          <strong>${escapeHtml(r.name)} [${escapeHtml(r.id)}]</strong>
          <small>Host: @${escapeHtml(r.host)} • ${r.count}/${r.max} players • ⏱ ${r.turnSec}s</small>
        </div>
        <button class="btn btn-green btn-xs join-room-btn" data-id="${escapeHtml(r.id)}" data-turn="${r.turnSec}">Join</button>
      </div>
    `).join("");

    box.querySelectorAll(".join-room-btn").forEach((b) => {
      b.onclick = () => {
        state.currentRoomTurnDuration = Number(b.dataset.turn || 30);
        sendWs("JOIN_ROOM", b.dataset.id);
      };
    });
  }

  function renderWaitingRoom() {
    $("room-title").textContent = state.currentRoomName || "Waiting Room";
    $("room-code-display").textContent = state.currentRoomId || "------";
    $("room-timer-badge").textContent = `⏱ ${state.currentRoomTurnDuration || 30}s`;
    const list = $("room-players-list");
    list.innerHTML = state.roomPlayers.map((p, idx) => `
      <div class="room-player-chip">
        <span>${avatarSvg(p === effectiveName() ? state.avatarDp : (idx % 2 === 1 ? "LADY" : "BOY"))}</span>
        <span>${escapeHtml(p)}${p === effectiveName() ? " (You)" : ""}${idx === 0 ? " 👑" : ""}</span>
      </div>
    `).join("");
    const canStart = state.isHost && state.roomPlayers.length >= 2;
    $("btn-start-online").style.display = state.isHost ? "inline-block" : "none";
    $("btn-start-online").disabled = !canStart;
    $("room-wait-status").textContent = state.roomPlayers.length < 2
      ? `Waiting for friends with code ${state.currentRoomId}...`
      : (state.isHost ? "Ready! Click PLAY GAME to start." : "Waiting for Host to start...");
  }

  // --- AI Mode Engine ---
  function startAiGame() {
    cleanupGameTimers();
    state.isAiMode = true;
    state.isGameActive = true;
    state.isPaused = false;
    state.totalMoves = 0;
    state.gameStartMs = Date.now();
    const human = effectiveName();
    const players = [];
    if (state.aiPlayersCount === 2) {
      players.push("Computer", human);
    } else {
      players.push(human);
      for (let i = 1; i < state.aiPlayersCount; i++) {
        players.push(state.aiPlayersCount === 2 ? "Computer" : `Computer ${i}`);
      }
    }
    state.players = players;

    const board = {};
    const corners = CORNERS_BY_COUNT[players.length];
    players.forEach((p, idx) => {
      for (const [r, c] of CORNER_CELLS[corners[idx]]) board[`${r},${c}`] = p;
    });
    state.board = board;
    state.currentPlayer = players[0];
    state.selectedCell = null;
    state.hops = [];
    state.jumpsMap = new Map();

    $("hud-mode-pill").textContent = `${players.length - 1} COMPUTER • ${state.aiDifficulty} • ${state.aiTurnDuration}s`;
    $("chat-history").innerHTML = "";
    appendChat("Computer", `Match started (${state.aiDifficulty}, ${state.aiTurnDuration}s turns). Good luck!`);
    showView("view-game");
    renderPlayerCards();
    updateTurnHud();
    renderGameBoard();
    startClockTimer();
    resetTurnTimer();

    if (isBot(state.currentPlayer)) scheduleAiMove();
  }

  function startMultiplayerGameUi() {
    cleanupGameTimers();
    state.isAiMode = false;
    state.isGameActive = true;
    state.isPaused = false;
    state.totalMoves = 0;
    state.gameStartMs = Date.now();
    state.players = [...state.roomPlayers];
    $("hud-mode-pill").textContent = `ONLINE • ${state.currentRoomId} • ${state.currentRoomTurnDuration || 30}s`;
    $("chat-history").innerHTML = "";
    appendChat("System", "Online match started!");
    showView("view-game");
    startClockTimer();
  }

  function isBot(name) {
    return name && (name === "Computer" || name.startsWith("Computer "));
  }

  function findBestAiMove(botName, difficulty) {
    const tc = targetCornerForPlayer(state.players, botName);
    const tCells = CORNER_CELLS[tc];
    let goalR = 0, goalC = 0;
    for (const [r, c] of tCells) { goalR += r; goalC += c; }
    goalR /= tCells.length;
    goalC /= tCells.length;

    const candidates = [];
    for (const [r, c] of ALL_CELLS) {
      if (state.board[`${r},${c}`] !== botName) continue;
      const dist0 = Math.hypot(r - goalR, c - goalC);
      for (const [nr, nc] of getValidHops(state.board, r, c)) {
        candidates.push({ fr: r, fc: c, tr: nr, tc: nc, path: [[r, c], [nr, nc]], score: dist0 - Math.hypot(nr - goalR, nc - goalC) });
      }
      const jMap = getValidJumpsWithPaths(state.board, r, c);
      for (const [key, path] of jMap.entries()) {
        const [nr, nc] = key.split(",").map(Number);
        candidates.push({ fr: r, fc: c, tr: nr, tc: nc, path, score: (dist0 - Math.hypot(nr - goalR, nc - goalC)) + 0.65 });
      }
    }
    if (!candidates.length) return null;
    candidates.sort((a, b) => b.score - a.score);
    if (difficulty === "EASY") {
      const pool = candidates.slice(0, Math.min(5, candidates.length));
      return pool[Math.floor(Math.random() * pool.length)];
    }
    if (difficulty === "MEDIUM" && candidates.length > 2 && Math.random() < 0.25) return candidates[1];
    return candidates[0];
  }

  function scheduleAiMove() {
    if (!state.isGameActive || !state.isAiMode || state.isPaused) return;
    const delay = state.aiDifficulty === "EASY" ? 320 : (state.aiDifficulty === "HARD" ? 450 : 380);
    state.aiTimeout = setTimeout(() => {
      if (!state.isGameActive || state.isPaused) return;
      const bot = state.currentPlayer;
      if (!isBot(bot)) return;
      const move = findBestAiMove(bot, state.aiDifficulty);
      if (!move) { advanceAiTurn(); return; }
      executeLocalMove(bot, move.fr, move.fc, move.tr, move.tc, move.path);
    }, delay);
  }

  function executeLocalMove(player, fr, fc, tr, tc, path) {
    delete state.board[`${fr},${fc}`];
    state.board[`${tr},${tc}`] = player;
    state.totalMoves++;
    if (path && path.length > 2) Sound.jump(); else Sound.move();

    animateMove(path || [[fr, fc], [tr, tc]], player, () => {
      const won = countPiecesInTarget(state.board, state.players, player) === 10;
      if (won) {
        const humanWon = player === effectiveName();
        recordAiStats(humanWon);
        finishMatchUi(humanWon, humanWon ? "All 10 pieces reached the target!" : `${player} won the match!`);
        return;
      }
      advanceAiTurn();
    });
  }

  function advanceAiTurn() {
    const idx = state.players.indexOf(state.currentPlayer);
    state.currentPlayer = state.players[(idx + 1) % state.players.length];
    state.selectedCell = null;
    state.hops = [];
    state.jumpsMap = new Map();
    renderPlayerCards();
    updateTurnHud();
    renderGameBoard();
    resetTurnTimer();
    if (isBot(state.currentPlayer)) scheduleAiMove();
  }

  function recordAiStats(won) {
    state.aiGames++;
    if (won) state.aiWins++;
    localStorage.setItem("cc_ai_wins", String(state.aiWins));
    localStorage.setItem("cc_ai_games", String(state.aiGames));
  }

  function startClockTimer() {
    if (state.clockInterval) clearInterval(state.clockInterval);
    state.clockInterval = setInterval(() => {
      if (!state.isGameActive || state.isPaused) return;
      const sec = Math.floor((Date.now() - state.gameStartMs) / 1000);
      const clock = `${String(Math.floor(sec / 60)).padStart(2, "0")}:${String(sec % 60).padStart(2, "0")}`;
      $("east-match-time").textContent = `⏱ ${clock}`;
      $("hud-match-clock").textContent = `MATCH TIME ${clock}`;
      $("east-move-count").textContent = `♟ Moves: ${state.totalMoves}`;
    }, 500);
  }

  function resetTurnTimer() {
    if (state.turnInterval) clearInterval(state.turnInterval);
    state.turnSeconds = state.isAiMode ? state.aiTurnDuration : (state.currentRoomTurnDuration || 30);
    renderTurnTimerText();
    state.turnInterval = setInterval(() => {
      if (!state.isGameActive || state.isPaused) return;
      state.turnSeconds--;
      if (state.turnSeconds <= 5 && state.turnSeconds > 0 && state.currentPlayer === effectiveName()) {
        Sound.tickWarning();
      }
      renderTurnTimerText();
      if (state.turnSeconds <= 0) {
        clearInterval(state.turnInterval);
        if (state.isAiMode && state.currentPlayer === effectiveName()) {
          const auto = findBestAiMove(effectiveName(), "MEDIUM");
          if (auto) executeLocalMove(effectiveName(), auto.fr, auto.fc, auto.tr, auto.tc, auto.path);
          else advanceAiTurn();
        }
      }
    }, 1000);
  }

  function renderTurnTimerText() {
    const s = `${String(Math.max(0, state.turnSeconds)).padStart(2, "0")}s`;
    const el = $("east-turn-timer");
    el.textContent = s;
    el.classList.toggle("urgent", state.turnSeconds <= 5);
    const mob = $("hud-top-timer");
    mob.textContent = state.currentPlayer === effectiveName() ? `★ YOU ${s}` : `⏳ ${s}`;
    mob.style.color = state.turnSeconds <= 5 ? "#dc2626" : "#059669";
  }

  function cleanupGameTimers() {
    if (state.turnInterval) { clearInterval(state.turnInterval); state.turnInterval = null; }
    if (state.clockInterval) { clearInterval(state.clockInterval); state.clockInterval = null; }
    if (state.aiTimeout) { clearTimeout(state.aiTimeout); state.aiTimeout = null; }
  }

  function finishMatchUi(won, subtitle) {
    cleanupGameTimers();
    state.isGameActive = false;
    if (won) Sound.win(); else Sound.lose();
    const sec = Math.floor((Date.now() - state.gameStartMs) / 1000);
    $("go-title").textContent = won ? "🏆 VICTORY!" : "GAME OVER";
    $("go-title").style.color = won ? "#059669" : "#dc2626";
    $("go-subtitle").textContent = subtitle;
    $("go-stats").innerHTML = `Moves: <b>${state.totalMoves}</b> &nbsp;•&nbsp; Time: <b>${Math.floor(sec / 60)}m ${sec % 60}s</b><br>${statsSummaryHtml()}`;
    $("btn-go-rematch").disabled = !state.isAiMode && state.roomPlayers.length < 2;
    openModal("modal-gameover");
  }

  function renderPlayerCards() {
    const box = $("game-players-slots");
    box.innerHTML = state.players.map((p, idx) => {
      const col = PALETTE[idx % PALETTE.length];
      const goal = countPiecesInTarget(state.board, state.players, p);
      const isTurn = p === state.currentPlayer;
      const pct = Math.round((goal / 10) * 100);
      return `
        <div class="player-card ${isTurn ? "active-turn" : ""}">
          <div class="pc-top">
            <span class="pc-dot" style="background:${col.fill}"></span>
            <span class="pc-name">${escapeHtml(p === effectiveName() ? p + " (You)" : p)}</span>
          </div>
          <div class="pc-sub"><span>${col.name}</span><span>${goal}/10 Goal</span></div>
          <div class="pc-bar"><div class="pc-fill" style="width:${pct}%;background:${col.fill}"></div></div>
        </div>
      `;
    }).join("");
  }

  function updateTurnHud() {
    const mine = state.currentPlayer === effectiveName();
    $("east-turn-badge").textContent = mine ? "★ YOUR TURN" : "● OPPONENT TURN";
    $("east-turn-badge").className = `turn-pill ${mine ? "mine" : "other"}`;
    $("east-turn-player").textContent = mine ? "You" : (state.currentPlayer || "-");
    $("hud-turn-caption").textContent = mine ? "● YOUR TURN — Tap a marble" : `⏳ ${state.currentPlayer}'s turn`;
    $("east-move-count").textContent = `♟ Moves: ${state.totalMoves}`;
    $("east-status-msg").textContent = mine ? "Select a marble to move" : "Waiting for move...";
    renderTurnTimerText();
  }

  function appendChat(sender, text) {
    if (sender !== "You") Sound.chat();
    const box = $("chat-history");
    const div = document.createElement("div");
    div.className = "chat-line";
    div.innerHTML = `<strong>${escapeHtml(sender)}:</strong> ${escapeHtml(text)}`;
    box.appendChild(div);
    box.scrollTop = box.scrollHeight;
  }

  function generateComputerReply(userText) {
    const msg = userText.toLowerCase();
    const human = effectiveName();
    const myGoal = countPiecesInTarget(state.board, state.players, human);
    const botGoal = countPiecesInTarget(state.board, state.players, state.players.find(isBot) || "Computer");
    if (msg.includes("hi") || msg.includes("hello") || msg.includes("hey")) return `Hi ${human}! Good luck!`;
    if (msg.includes("gg")) return "GG! Playing sharp out there.";
    if (msg.includes("nice") || msg.includes("gl")) return "Thanks! Watch out for jump chains!";
    if (msg.includes("help") || msg.includes("hint")) return "Press H or tap HINT anytime!";
    return `Score right now — You: ${myGoal}/10, Computer: ${botGoal}/10.`;
  }

  function sendChatMessage(text) {
    const clean = text.trim();
    if (!clean) return;
    if (state.isAiMode) {
      appendChat("You", clean);
      setTimeout(() => {
        if (state.isGameActive && state.isAiMode) appendChat("Computer", generateComputerReply(clean));
      }, 420);
    } else if (state.currentRoomId) {
      sendWs("CHAT", state.currentRoomId, clean);
    }
  }

  function sendReaction(emoji) {
    if (!state.isGameActive) return;
    if (state.isAiMode) {
      showReactionBurst("You", emoji);
      setTimeout(() => {
        if (state.isGameActive && state.isAiMode) showReactionBurst("Computer", emoji === "🔥" ? "😮" : "👏");
      }, 500);
    } else if (state.currentRoomId) {
      sendWs("REACTION", state.currentRoomId, emoji);
    }
  }

  // --- HiDPI Star Board Rendering & Gentle Home Rotation ---
  function prepareHiDpiCanvas(canvas, logicalW, logicalH) {
    const dpr = Math.min(window.devicePixelRatio || 1, 2);
    if (canvas.width !== logicalW * dpr || canvas.height !== logicalH * dpr) {
      canvas.width = logicalW * dpr;
      canvas.height = logicalH * dpr;
    }
    const ctx = canvas.getContext("2d");
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    return { ctx, w: logicalW, h: logicalH };
  }

  function cellToPixel(r, c, w, h, padPct = 0.08) {
    const pad = Math.min(w, h) * padPct;
    const bw = w - pad * 2;
    const bh = h - pad * 2;
    const stepX = bw / (COLS - 1);
    const stepY = bh / (ROWS - 1);
    const cs = Math.min(stepX * 2, stepY * 1.15);
    return {
      x: w / 2 + (c - CENTER_COL) * (cs * 0.5),
      y: h / 2 + (r - 8) * (cs * 0.86),
      r: cs * 0.37
    };
  }

  function draw3DMarble(ctx, x, y, radius, col) {
    const grad = ctx.createRadialGradient(x - radius * 0.3, y - radius * 0.35, radius * 0.14, x, y, radius);
    grad.addColorStop(0, col.light);
    grad.addColorStop(0.55, col.fill);
    grad.addColorStop(1, col.dark);
    ctx.beginPath();
    ctx.arc(x, y, radius, 0, Math.PI * 2);
    ctx.fillStyle = grad;
    ctx.fill();
    ctx.strokeStyle = "rgba(10,37,64,0.28)";
    ctx.lineWidth = 1.1;
    ctx.stroke();
  }

  function drawStarBoard(canvas, logicalW, logicalH, players, board, options = {}) {
    const { ctx, w, h } = prepareHiDpiCanvas(canvas, logicalW, logicalH);
    ctx.clearRect(0, 0, w, h);

    if (options.rotateAngle) {
      ctx.save();
      ctx.translate(w / 2, h / 2);
      ctx.rotate(options.rotateAngle);
      ctx.translate(-w / 2, -h / 2);
    }

    const human = effectiveName();
    if (!options.preview && players.includes(human)) {
      const tc = targetCornerForPlayer(players, human);
      const pts = CORNER_CELLS[tc];
      const tips = [pts[0], pts[6], pts[9]].map(([r, c]) => cellToPixel(r, c, w, h));
      ctx.save();
      ctx.beginPath();
      ctx.moveTo(tips[0].x, tips[0].y);
      ctx.lineTo(tips[1].x, tips[1].y);
      ctx.lineTo(tips[2].x, tips[2].y);
      ctx.closePath();
      ctx.fillStyle = state.theme === "dark" ? "rgba(56,189,248,0.14)" : "rgba(255,255,255,0.42)";
      ctx.fill();
      ctx.setLineDash([5, 5]);
      ctx.strokeStyle = "rgba(56, 189, 248, 0.55)";
      ctx.lineWidth = 2;
      ctx.stroke();
      ctx.restore();
    }

    const hopSet = new Set((options.hops || []).map(([r, c]) => `${r},${c}`));
    const jumpMap = options.jumpsMap || new Map();

    for (const [r, c] of ALL_CELLS) {
      const p = cellToPixel(r, c, w, h, options.preview ? 0.06 : 0.08);
      const key = `${r},${c}`;
      ctx.beginPath();
      ctx.arc(p.x, p.y, p.r * 0.88, 0, Math.PI * 2);
      ctx.fillStyle = state.theme === "dark" ? "rgba(19, 49, 84, 0.72)" : (options.preview ? "rgba(219, 244, 255, 0.85)" : "rgba(255,255,255,0.68)");
      ctx.fill();
      ctx.strokeStyle = "rgba(56, 189, 248, 0.60)";
      ctx.lineWidth = 1.25;
      ctx.stroke();

      if (hopSet.has(key)) {
        ctx.beginPath();
        ctx.arc(p.x, p.y, p.r * 0.52, 0, Math.PI * 2);
        ctx.fillStyle = "rgba(16, 185, 129, 0.78)";
        ctx.fill();
      } else if (jumpMap.has(key)) {
        ctx.beginPath();
        ctx.arc(p.x, p.y, p.r * 0.56, 0, Math.PI * 2);
        ctx.fillStyle = "rgba(245, 158, 11, 0.86)";
        ctx.fill();
      }
    }

    for (const [r, c] of ALL_CELLS) {
      const owner = board[`${r},${c}`];
      if (!owner || options.hideKey === `${r},${c}`) continue;
      const p = cellToPixel(r, c, w, h, options.preview ? 0.06 : 0.08);
      const col = PALETTE[Math.max(0, players.indexOf(owner)) % PALETTE.length];
      draw3DMarble(ctx, p.x, p.y, p.r, col);

      if (options.selected && options.selected[0] === r && options.selected[1] === c) {
        ctx.beginPath();
        ctx.arc(p.x, p.y, p.r + 4, 0, Math.PI * 2);
        ctx.strokeStyle = "#10b981";
        ctx.lineWidth = 3;
        ctx.stroke();
      }
    }

    if (options.animPos && options.animCol) {
      draw3DMarble(ctx, options.animPos.x, options.animPos.y, options.animPos.r, options.animCol);
    }

    if (options.rotateAngle) ctx.restore();
  }

  const PREVIEW_PLAYERS = ["P1", "P2", "P3", "P4", "P5", "P6"];
  const PREVIEW_BOARD = {};
  CORNERS_BY_COUNT[6].forEach((cIdx, pIdx) => {
    for (const [r, c] of CORNER_CELLS[cIdx]) PREVIEW_BOARD[`${r},${c}`] = PREVIEW_PLAYERS[pIdx];
  });

  function startMenuRotation() {
    function tick() {
      if (state.activeView === "view-menu") {
        state.menuAngle = (state.menuAngle + 0.004) % (Math.PI * 2);
        drawStarBoard($("menu-star-canvas"), 380, 250, PREVIEW_PLAYERS, PREVIEW_BOARD, {
          preview: true,
          rotateAngle: state.menuAngle
        });
      }
      requestAnimationFrame(tick);
    }
    requestAnimationFrame(tick);
  }

  function renderGameBoard() {
    drawStarBoard($("game-board-canvas"), 660, 620, state.players, state.board, {
      selected: state.selectedCell,
      hops: state.hops,
      jumpsMap: state.jumpsMap
    });
  }

  function animateMove(path, player, onDone) {
    const canvas = $("game-board-canvas");
    const col = PALETTE[Math.max(0, state.players.indexOf(player)) % PALETTE.length];
    const [endR, endC] = path[path.length - 1];
    const hideKey = `${endR},${endC}`;
    let seg = 0, prog = 0;

    function step() {
      const p0 = cellToPixel(path[seg][0], path[seg][1], 660, 620);
      const p1 = cellToPixel(path[seg + 1][0], path[seg + 1][1], 660, 620);
      const x = p0.x + (p1.x - p0.x) * prog;
      const y = p0.y + (p1.y - p0.y) * prog - Math.sin(Math.PI * prog) * 14;
      drawStarBoard(canvas, 660, 620, state.players, state.board, {
        hideKey,
        animPos: { x, y, r: p0.r },
        animCol: col
      });
      prog += 0.16;
      if (prog >= 1) { seg++; prog = 0; }
      if (seg < path.length - 1) requestAnimationFrame(step);
      else { renderGameBoard(); if (onDone) onDone(); }
    }
    requestAnimationFrame(step);
  }

  $("game-board-canvas").addEventListener("click", (evt) => {
    Sound.unlock();
    if (!state.isGameActive || state.isPaused || state.currentPlayer !== effectiveName()) return;
    const canvas = evt.currentTarget;
    const rect = canvas.getBoundingClientRect();
    const mx = (evt.clientX - rect.left) * (660 / rect.width);
    const my = (evt.clientY - rect.top) * (620 / rect.height);

    let bestCell = null, bestDist = 9999;
    for (const [r, c] of ALL_CELLS) {
      const p = cellToPixel(r, c, 660, 620);
      const d = Math.hypot(mx - p.x, my - p.y);
      if (d < bestDist && d <= p.r * 1.45) { bestDist = d; bestCell = [r, c]; }
    }
    if (!bestCell) return;
    const [row, col] = bestCell;
    const owner = state.board[`${row},${col}`];

    if (owner === effectiveName()) {
      if (state.selectedCell && state.selectedCell[0] === row && state.selectedCell[1] === col) {
        state.selectedCell = null; state.hops = []; state.jumpsMap = new Map();
      } else {
        state.selectedCell = [row, col];
        state.hops = getValidHops(state.board, row, col);
        state.jumpsMap = getValidJumpsWithPaths(state.board, row, col);
        Sound.select();
      }
      renderGameBoard();
      return;
    }

    if (!state.selectedCell) return;
    const [fr, fc] = state.selectedCell;
    const isHop = state.hops.some(([hr, hc]) => hr === row && hc === col);
    const jumpPath = state.jumpsMap.get(`${row},${col}`);
    if (isHop || jumpPath) {
      state.selectedCell = null; state.hops = []; state.jumpsMap = new Map();
      if (state.isAiMode) executeLocalMove(effectiveName(), fr, fc, row, col, jumpPath || [[fr, fc], [row, col]]);
      else sendWs("MOVE", state.currentRoomId, fr, fc, row, col);
    } else {
      Sound.invalid();
    }
  });

  function setAuthMsg(txt, type = "err") {
    const el = $("auth-status-msg");
    el.textContent = txt || "";
    el.className = `status-msg ${type}`;
  }

  function resetAuthSubmitBtns() {
    $("btn-submit-login").disabled = false;
    $("btn-submit-login").textContent = "🔑 LOG IN";
    $("btn-submit-reg").disabled = false;
    $("btn-submit-reg").textContent = "✨ CREATE ID";
    $("btn-submit-rec-pass").disabled = false;
    $("btn-submit-rec-pass").textContent = "🔒 RESET PASSWORD";
    $("btn-submit-rec-acct").disabled = false;
    $("btn-submit-rec-acct").textContent = "🔎 RECOVER ACCOUNT";
  }

  function bindQuestionSelect(selectId, customId) {
    const sel = $(selectId), custom = $(customId);
    sel.onchange = () => {
      const isCustom = sel.value === "__custom__";
      custom.classList.toggle("hidden", !isCustom);
      if (isCustom) custom.focus();
    };
  }

  function readSelectedQuestion(selectId, customId) {
    const sel = $(selectId);
    return sel.value === "__custom__" ? $(customId).value.trim() : sel.value.trim();
  }

  function updateSetupHints() {
    const bots = state.aiPlayersCount - 1;
    $("ai-players-hint").textContent = `1 Human vs ${bots} Computer${bots > 1 ? "s" : ""} (${state.aiPlayersCount} Players)`;
    const diffDesc = { EASY: "Relaxed AI opponents", MEDIUM: "Balanced strategic jumps", HARD: "Aggressive greedy jumps" };
    $("ai-diff-hint").textContent = diffDesc[state.aiDifficulty] || "";
  }

  function bindPillGroup(selector, onPick) {
    document.querySelectorAll(selector).forEach((b) => {
      b.onclick = () => {
        document.querySelectorAll(selector).forEach((x) => x.classList.toggle("active", x === b));
        onPick(b.dataset.val);
      };
    });
  }

  function triggerHint() {
    if (!state.isGameActive || state.currentPlayer !== effectiveName()) return;
    const best = findBestAiMove(effectiveName(), "HARD");
    if (best) {
      state.selectedCell = [best.fr, best.fc];
      state.hops = getValidHops(state.board, best.fr, best.fc);
      state.jumpsMap = getValidJumpsWithPaths(state.board, best.fr, best.fc);
      $("east-status-msg").textContent = `Hint: (${best.fr},${best.fc}) -> (${best.tr},${best.tc})`;
      Sound.select();
      renderGameBoard();
    }
  }

  function toggleTheme() {
    state.theme = state.theme === "dark" ? "light" : "dark";
    localStorage.setItem("cc_theme", state.theme);
    $("set-dark-theme").checked = state.theme === "dark";
    applyTheme();
    if (state.activeView === "view-game") renderGameBoard();
  }

  function init() {
    applyTheme();
    refreshAccountHeader();
    refreshProfileRankCard();
    startMenuRotation();
    connectWebSocket();

    document.addEventListener("pointerdown", () => Sound.unlock(), { once: true });

    const savedUser = localStorage.getItem("cc_last_user");
    if (savedUser) $("login-user").value = savedUser;

    $("btn-theme-toggle").onclick = toggleTheme;

    $("btn-account").onclick = () => {
      $("auth-guest-view").classList.add("hidden");
      $("auth-profile-view").classList.remove("hidden");
      $("profile-avatar-big").innerHTML = avatarSvg(state.avatarDp);
      $("profile-stats-box").innerHTML = statsSummaryHtml();
      refreshProfileRankCard();

      if (state.username) {
        $("profile-card-title").textContent = "PLAYER ID CARD";
        $("profile-username").textContent = "@" + state.username;
        $("profile-verified-badge").textContent = "● Verified Player ID";
        $("btn-open-login-form").classList.add("hidden");
        $("btn-logout").classList.remove("hidden");
        $("profile-recovery-card").classList.remove("hidden");
        $("form-set-recovery").classList.add("hidden");
        $("prof-rec-msg").textContent = "";
        $("profile-recovery-status").textContent = "🛡️ Checking recovery question...";
        sendWs("GET_STATS");
        sendWs("GET_RECOVERY_QUESTION", state.username);
      } else {
        $("profile-card-title").textContent = "GUEST PROFILE";
        $("profile-username").textContent = state.guestId;
        $("profile-verified-badge").textContent = "● Guest ID Mode";
        $("btn-logout").classList.add("hidden");
        $("profile-recovery-card").classList.add("hidden");
        $("btn-open-login-form").classList.toggle("hidden", state.isGameActive);
      }
      openModal("modal-auth");
    };

    $("btn-open-login-form").onclick = () => {
      $("auth-profile-view").classList.add("hidden");
      $("auth-guest-view").classList.remove("hidden");
      $("auth-guest-subtitle").textContent = `Current: ${state.guestId} (Guest Mode)`;
      setAuthMsg("");
    };
    $("btn-profile-done").onclick = closeModals;

    const showAuthTab = (mode) => {
      $("tab-login").className = mode === "login" ? "tab-pill active-azure" : "tab-pill";
      $("tab-register").className = mode === "reg" ? "tab-pill active-green" : "tab-pill";
      $("tab-recover").className = mode === "recover" ? "tab-pill active-amber" : "tab-pill";
      $("form-login").classList.toggle("hidden", mode !== "login");
      $("form-register").classList.toggle("hidden", mode !== "reg");
      $("panel-recover").classList.toggle("hidden", mode !== "recover");
      setAuthMsg("");
    };
    $("tab-login").onclick = () => showAuthTab("login");
    $("tab-register").onclick = () => showAuthTab("reg");
    $("tab-recover").onclick = () => showAuthTab("recover");
    $("btn-forgot-link").onclick = () => {
      const typedUser = $("login-user").value.trim();
      if (typedUser) $("rec-pass-user").value = typedUser;
      showAuthTab("recover");
    };

    const showRecoverMode = (mode) => {
      $("subtab-rec-pass").className = mode === "pass" ? "tab-pill active-azure" : "tab-pill";
      $("subtab-rec-acct").className = mode === "acct" ? "tab-pill active-amber" : "tab-pill";
      $("form-recover-pass").classList.toggle("hidden", mode !== "pass");
      $("form-recover-acct").classList.toggle("hidden", mode !== "acct");
      setAuthMsg("");
    };
    $("subtab-rec-pass").onclick = () => showRecoverMode("pass");
    $("subtab-rec-acct").onclick = () => showRecoverMode("acct");

    bindQuestionSelect("reg-sec-q-select", "reg-sec-q-custom");
    bindQuestionSelect("rec-acct-q-select", "rec-acct-q-custom");
    bindQuestionSelect("prof-sec-q-select", "prof-sec-q-custom");

    $("login-show-pass").onchange = (e) => { $("login-pass").type = e.target.checked ? "text" : "password"; };
    $("reg-show-pass").onchange = (e) => {
      const t = e.target.checked ? "text" : "password";
      $("reg-pass").type = t; $("reg-confirm").type = t;
    };
    $("rec-show-pass").onchange = (e) => {
      const t = e.target.checked ? "text" : "password";
      $("rec-pass-new").type = t; $("rec-pass-confirm").type = t;
    };

    document.querySelectorAll(".dp-choice").forEach((btn) => {
      btn.onclick = () => {
        state.avatarDp = btn.dataset.dp;
        localStorage.setItem("cc_avatar_dp", state.avatarDp);
        refreshAccountHeader();
        if (state.username || !$("auth-profile-view").classList.contains("hidden")) {
          $("profile-avatar-big").innerHTML = avatarSvg(state.avatarDp);
        }
      };
    });

    $("form-login").onsubmit = (e) => {
      e.preventDefault();
      const u = $("login-user").value.trim(), p = $("login-pass").value;
      if (!u || !p) { setAuthMsg("Username and password are required."); return; }
      $("btn-submit-login").disabled = true; $("btn-submit-login").textContent = "CONNECTING...";
      setAuthMsg("Connecting...", "info");
      state.pendingAuthIntent = { user: u, pass: p, isGuest: false };
      connectWebSocket(() => sendWs("LOGIN", u, p));
    };

    $("form-register").onsubmit = (e) => {
      e.preventDefault();
      const u = $("reg-user").value.trim(), p = $("reg-pass").value, c = $("reg-confirm").value;
      const q = readSelectedQuestion("reg-sec-q-select", "reg-sec-q-custom");
      const a = $("reg-sec-answer").value.trim();
      if (!/^[A-Za-z0-9_]{3,20}$/.test(u)) { setAuthMsg("Username must be 3-20 letters, digits, or _."); return; }
      if (p.length < 4 || p.includes("|")) { setAuthMsg("Password must be min 4 characters (no '|')."); return; }
      if (p !== c) { setAuthMsg("Passwords do not match."); return; }
      if (q.length < 4 || q.includes("|")) { setAuthMsg("Security question must be at least 4 chars (no '|')."); return; }
      if (a.length < 2 || a.includes("|")) { setAuthMsg("Security answer must be at least 2 chars (no '|')."); return; }
      $("btn-submit-reg").disabled = true; $("btn-submit-reg").textContent = "CREATING ID...";
      setAuthMsg("Creating ID...", "info");
      state.pendingAuthIntent = { user: u, pass: p, isGuest: false };
      connectWebSocket(() => sendWs("REGISTER", u, p, q, a));
    };

    $("btn-rec-get-q").onclick = () => {
      const u = $("rec-pass-user").value.trim();
      if (!u) { setAuthMsg("Enter your username first."); return; }
      setAuthMsg("Fetching security question...", "info");
      connectWebSocket(() => sendWs("GET_RECOVERY_QUESTION", u));
    };

    $("form-recover-pass").onsubmit = (e) => {
      e.preventDefault();
      if ($("rec-pass-step2").classList.contains("hidden")) {
        $("btn-rec-get-q").click();
        return;
      }
      const u = $("rec-pass-user").value.trim();
      const a = $("rec-pass-answer").value.trim();
      const np = $("rec-pass-new").value, cp = $("rec-pass-confirm").value;
      if (a.length < 2 || a.includes("|")) { setAuthMsg("Enter your security answer."); return; }
      if (np.length < 4 || np.includes("|")) { setAuthMsg("New password must be min 4 characters (no '|')."); return; }
      if (np !== cp) { setAuthMsg("New passwords do not match."); return; }
      $("btn-submit-rec-pass").disabled = true; $("btn-submit-rec-pass").textContent = "RESETTING...";
      setAuthMsg("Verifying answer...", "info");
      connectWebSocket(() => sendWs("RECOVER_PASSWORD", u, a, np));
    };

    $("form-recover-acct").onsubmit = (e) => {
      e.preventDefault();
      const q = readSelectedQuestion("rec-acct-q-select", "rec-acct-q-custom");
      const a = $("rec-acct-answer").value.trim();
      if (q.length < 4 || q.includes("|")) { setAuthMsg("Enter your security question (min 4 chars)."); return; }
      if (a.length < 2 || a.includes("|")) { setAuthMsg("Enter your security answer (min 2 chars)."); return; }
      $("btn-submit-rec-acct").disabled = true; $("btn-submit-rec-acct").textContent = "SEARCHING...";
      setAuthMsg("Checking security question & answer...", "info");
      connectWebSocket(() => sendWs("RECOVER_ACCOUNT", q, a));
    };

    $("btn-rec-use-login").onclick = () => {
      if (state.recoveredUsername) $("login-user").value = state.recoveredUsername;
      showAuthTab("login");
    };
    $("btn-rec-use-reset").onclick = () => {
      if (state.recoveredUsername) $("rec-pass-user").value = state.recoveredUsername;
      showRecoverMode("pass");
      if (state.recoveredUsername) $("btn-rec-get-q").click();
    };

    $("btn-toggle-set-rec").onclick = () => {
      $("form-set-recovery").classList.toggle("hidden");
      $("prof-rec-msg").textContent = "";
    };
    $("form-set-recovery").onsubmit = (e) => {
      e.preventDefault();
      const q = readSelectedQuestion("prof-sec-q-select", "prof-sec-q-custom");
      const a = $("prof-sec-answer").value.trim();
      if (q.length < 4 || q.includes("|")) {
        $("prof-rec-msg").textContent = "Question must be at least 4 chars (no '|').";
        $("prof-rec-msg").className = "status-msg err";
        return;
      }
      if (a.length < 2 || a.includes("|")) {
        $("prof-rec-msg").textContent = "Answer must be at least 2 chars (no '|').";
        $("prof-rec-msg").className = "status-msg err";
        return;
      }
      $("prof-rec-msg").textContent = "Saving...";
      $("prof-rec-msg").className = "status-msg info";
      sendWs("SET_RECOVERY", q, a);
    };

    $("btn-continue-guest").onclick = closeModals;
    $("btn-logout").onclick = () => { sendWs("LOGOUT"); closeModals(); };

    // Navigation & Lobby Actions
    $("btn-play-now").onclick = () => showView("view-play-menu");
    $("btn-mode-back").onclick = () => showView("view-menu");
    $("btn-go-ai").onclick = () => { updateSetupHints(); showView("view-ai-setup"); };
    $("btn-ai-back").onclick = () => showView("view-play-menu");
    $("btn-start-ai").onclick = startAiGame;

    $("btn-go-online").onclick = () => {
      ensureOnlineSession(() => {
        $("create-room-name").value = `${effectiveName()}'s Room`;
        sendWs("LIST_ROOMS");
        sendWs("LOBBY");
        showView("view-lobby");
      });
    };
    $("btn-lobby-back").onclick = () => showView("view-play-menu");
    $("btn-refresh-rooms").onclick = () => { sendWs("LIST_ROOMS"); sendWs("LOBBY"); };
    $("btn-quick-match").onclick = () => {
      ensureOnlineSession(() => sendWs("QUICK_MATCH", String(state.onlineTurnDuration)));
    };
    $("btn-create-room").onclick = () => {
      const name = $("create-room-name").value.trim() || `${effectiveName()}'s Room`;
      if (name.includes("|") || name.includes(";")) { showBannerAlert("Room name cannot contain '|' or ';'."); return; }
      sendWs("CREATE_ROOM", "CHINESE_CHECKERS", String(state.onlinePlayersCount), name, String(state.onlineTurnDuration));
    };
    $("btn-join-code").onclick = () => {
      const code = $("join-room-code").value.trim();
      if (code) sendWs("JOIN_ROOM", code);
    };
    $("btn-copy-code").onclick = () => {
      navigator.clipboard?.writeText(state.currentRoomId || "").catch(() => {});
      $("btn-copy-code").textContent = "✓ Copied";
      setTimeout(() => { $("btn-copy-code").textContent = "📋 Copy"; }, 1200);
    };
    $("btn-start-online").onclick = () => sendWs("START_ROOM", state.currentRoomId);
    $("btn-leave-room").onclick = () => sendWs("LEAVE_ROOM", state.currentRoomId);

    bindPillGroup("#ai-player-pills .choice-pill", (v) => { state.aiPlayersCount = Number(v); updateSetupHints(); });
    bindPillGroup("#ai-diff-pills .choice-pill", (v) => { state.aiDifficulty = v; updateSetupHints(); });
    bindPillGroup("#ai-timer-pills .choice-pill", (v) => { state.aiTurnDuration = Number(v); });
    bindPillGroup("#online-player-pills .choice-pill", (v) => { state.onlinePlayersCount = Number(v); });
    bindPillGroup("#online-timer-pills .choice-pill", (v) => { state.onlineTurnDuration = Number(v); });

    const openLb = () => {
      refreshLeaderboardModal();
      openModal("modal-leaderboard");
      connectWebSocket(() => {
        sendWs("LEADERBOARD");
        if (state.username) sendWs("GET_STATS");
      });
    };
    $("btn-top-leaderboard").onclick = openLb;
    $("btn-mode-lb").onclick = openLb;
    $("btn-lobby-lb").onclick = openLb;
    $("btn-profile-lb").onclick = openLb;
    $("btn-lb-refresh").onclick = () => {
      sendWs("LEADERBOARD");
      if (state.username) sendWs("GET_STATS");
    };

    const openPlayers = () => {
      refreshPlayersModal();
      openModal("modal-players");
      ensureOnlineSession(() => sendWs("LOBBY"));
    };
    $("btn-top-players").onclick = openPlayers;
    $("btn-lobby-players").onclick = openPlayers;
    $("btn-room-invite-modal").onclick = openPlayers;
    $("btn-players-refresh").onclick = () => sendWs("LOBBY");

    $("btn-invite-accept").onclick = () => {
      const inv = state.pendingInvite;
      $("invite-toast").classList.add("hidden");
      if (!inv) return;
      ensureOnlineSession(() => sendWs("JOIN_ROOM", inv.roomId));
    };
    $("btn-invite-dismiss").onclick = () => { $("invite-toast").classList.add("hidden"); };

    const openSettings = () => {
      $("set-sfx").checked = Sound.sfx;
      $("set-ambience").checked = Sound.ambience;
      $("set-vol").value = Sound.vol;
      $("set-vol-val").textContent = `${Sound.vol}%`;
      $("set-dark-theme").checked = state.theme === "dark";
      openModal("modal-settings");
    };
    $("btn-go-settings").onclick = openSettings;
    $("btn-conn-status").onclick = () => connectWebSocket();
    $("btn-pause-settings").onclick = openSettings;
    $("set-vol").oninput = (e) => { $("set-vol-val").textContent = `${e.target.value}%`; };
    $("btn-test-sfx").onclick = () => Sound.test(Number($("set-vol").value));
    $("btn-save-settings").onclick = () => {
      Sound.configure($("set-sfx").checked, $("set-ambience").checked, Number($("set-vol").value));
      state.theme = $("set-dark-theme").checked ? "dark" : "light";
      localStorage.setItem("cc_theme", state.theme);
      applyTheme();
      closeModals();
    };

    $("btn-go-rules").onclick = () => openModal("modal-rules");
    $("btn-open-tutorial").onclick = () => openModal("modal-tutorial");
    $("btn-tutorial-done").onclick = () => {
      localStorage.setItem("cc_tutorial_seen", "1");
      closeModals();
    };

    $("btn-hint").onclick = triggerHint;
    $("btn-pause").onclick = () => {
      if (!state.isGameActive) return;
      if (state.isAiMode) {
        state.isPaused = true;
        state.pauseStartMs = Date.now();
        openModal("modal-pause");
      } else openSettings();
    };
    $("btn-resume-game").onclick = () => {
      if (state.isPaused) {
        state.gameStartMs += (Date.now() - state.pauseStartMs);
        state.isPaused = false;
        closeModals();
        if (isBot(state.currentPlayer)) scheduleAiMove();
      }
    };
    const exitToMenu = () => {
      cleanupGameTimers();
      state.isGameActive = false;
      state.isPaused = false;
      state.exitFromPause = false;
      closeModals();
      if (!state.isAiMode && state.currentRoomId) sendWs("LEAVE_ROOM", state.currentRoomId);
      else showView("view-menu");
    };
    const requestExitGame = () => {
      if (!state.isGameActive) {
        exitToMenu();
        return;
      }
      state.exitFromPause = state.isPaused;
      if (state.isAiMode && !state.isPaused) {
        state.isPaused = true;
        state.pauseStartMs = Date.now();
      }
      openModal("modal-exit-confirm");
    };
    const cancelExitConfirm = () => {
      if (state.exitFromPause) {
        state.exitFromPause = false;
        openModal("modal-pause");
        return;
      }
      if (state.isAiMode && state.isPaused) {
        state.gameStartMs += (Date.now() - state.pauseStartMs);
        state.isPaused = false;
        if (isBot(state.currentPlayer)) scheduleAiMove();
      }
      closeModals();
    };
    $("btn-exit-game").onclick = requestExitGame;
    $("btn-pause-exit").onclick = requestExitGame;
    $("btn-exit-stay").onclick = cancelExitConfirm;
    $("btn-exit-confirm").onclick = exitToMenu;
    $("btn-go-menu").onclick = exitToMenu;
    $("btn-go-rematch").onclick = () => {
      closeModals();
      Sound.rematch();
      if (state.isAiMode) {
        startAiGame();
      } else if (state.currentRoomId) {
        sendWs("REMATCH", state.currentRoomId);
      } else {
        showView("view-lobby");
      }
    };

    document.querySelectorAll(".emote-chip").forEach((b) => { b.onclick = () => sendChatMessage(b.dataset.msg); });
    $("btn-chat-send").onclick = () => { sendChatMessage($("chat-input").value); $("chat-input").value = ""; };
    $("chat-input").addEventListener("keydown", (e) => { if (e.key === "Enter") { e.preventDefault(); $("btn-chat-send").click(); } });
    document.querySelectorAll("[data-close]").forEach((btn) => { btn.onclick = closeModals; });

    // Global Keyboard Shortcuts (H Hint, P Pause, M Mute, T Theme, / Chat, Esc Close)
    document.addEventListener("keydown", (e) => {
      const tag = (e.target && e.target.tagName) ? e.target.tagName.toUpperCase() : "";
      if (tag === "INPUT" || tag === "TEXTAREA") {
        if (e.key === "Escape") e.target.blur();
        return;
      }
      if (e.key === "Escape") {
        if (!$("modal-exit-confirm").classList.contains("hidden")) cancelExitConfirm();
        else if (!$("modal-backdrop").classList.contains("hidden")) closeModals();
        else if (state.selectedCell) { state.selectedCell = null; state.hops = []; state.jumpsMap = new Map(); renderGameBoard(); }
      } else if (e.key === "h" || e.key === "H") {
        triggerHint();
      } else if (e.key === "p" || e.key === "P") {
        if (state.isGameActive) $("btn-pause").click();
      } else if (e.key === "m" || e.key === "M") {
        Sound.configure(!Sound.sfx, Sound.ambience, Sound.vol);
      } else if (e.key === "t" || e.key === "T") {
        toggleTheme();
      } else if (e.key === "/" && state.activeView === "view-game") {
        e.preventDefault();
        $("chat-input").focus();
      }
    });

    if (!localStorage.getItem("cc_tutorial_seen")) {
      setTimeout(() => {
        if (state.activeView === "view-menu" && $("modal-backdrop").classList.contains("hidden")) {
          openModal("modal-tutorial");
        }
      }, 450);
    }
  }

  window.addEventListener("beforeunload", (e) => {
    if (state.isGameActive) {
      e.preventDefault();
      e.returnValue = "";
    }
  });

  window.addEventListener("DOMContentLoaded", init);
})();
