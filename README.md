<div align="center">

<img src="assets/economycore-banner.jpg" alt="EconomyCore — Recommended for DonutSMP-Style Servers" width="100%" />

<h3>⚡ Universal, Open-Source, DRM-Free All-in-One EconomySMP Core</h3>

Built for **CraftBukkit · Bukkit · Spigot · Paper · Purpur · Pufferfish · Folia · Canvas**

<br />

[![Release](https://img.shields.io/github/v/release/ParhamAl/EconomyCore?style=for-the-badge&labelColor=161b22&color=10b981&label=Release)](https://github.com/ParhamAl/EconomyCore/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/ParhamAl/EconomyCore/total?style=for-the-badge&labelColor=161b22&color=06b6d4&label=Downloads)](https://github.com/ParhamAl/EconomyCore/releases)
![Minecraft](https://img.shields.io/badge/MC-1.16.5--26.x-8b5cf6?style=for-the-badge&labelColor=161b22&logo=minecraft&logoColor=white)
[![AGPL-3.0 License](https://img.shields.io/badge/License-AGPL--3.0-6366f1?style=for-the-badge&labelColor=161b22)](LICENSE)

![Java 17+](https://img.shields.io/badge/Java-17%2B-f59e0b?style=for-the-badge&labelColor=161b22&logo=openjdk&logoColor=white)
![DonutSMP Style](https://img.shields.io/badge/Style-DonutSMP-a855f7?style=for-the-badge&labelColor=161b22)
![Storage](https://img.shields.io/badge/DB-MariaDB%20%7C%20SQLite%20%7C%20Mongo-0ea5e9?style=for-the-badge&labelColor=161b22)
![Tests Passing](https://img.shields.io/badge/Tests-35%2F35-10b981?style=for-the-badge&labelColor=161b22)

<br />

[![Download v1.1.3](https://img.shields.io/badge/Download-v1.1.3%20JAR-8b5cf6?style=flat-square&labelColor=161b22&logo=github)](https://github.com/ParhamAl/EconomyCore/releases/latest)
[![Changelog](https://img.shields.io/badge/Changelog-v1.1.3-06b6d4?style=flat-square&labelColor=161b22)](CHANGELOG.md)
[![Report Bug](https://img.shields.io/badge/Report-Bug-ef4444?style=flat-square&labelColor=161b22)](https://github.com/ParhamAl/EconomyCore/issues/new?template=bug_report.md)
[![Request Feature](https://img.shields.io/badge/Request-Feature-f59e0b?style=flat-square&labelColor=161b22)](https://github.com/ParhamAl/EconomyCore/issues/new?template=feature_request.md)

<br />

🌐 **English** · [فارسی (Persian)](README_FA.md)

<br />

[GUIs](#-in-game-gui-showcase) · [Overview](#-why-economycore) · [Compatibility](#%EF%B8%8F-server-software--version-compatibility) · [Features](#-core-feature-modules) · [Amethyst & Economy](#-amethyst-tools-dynamic-pricing--anti-dupe) · [Setup](#%EF%B8%8F-5-minute-admin-quick-setup--luckperms) · [Configs](#%EF%B8%8F-configuration-files-reference-all-21-files) · [Commands](#%EF%B8%8F-commands--permissions-all-62-commands) · [Integrations](#-soft-dependencies--integrations) · [FAQ](#-faq--troubleshooting)

</div>

---

## 📸 In-Game GUI Showcase

<div align="center">

> All screenshots below are **100% real in-game captures** from **EconomyCore v1.1.3** running on Paper 1.20.4.

<table>
  <tr>
    <td align="center" width="50%">
      <img src="assets/gui_shop.png" alt="EconomyCore /shop Main Menu" width="100%" /><br />
      <sub><b><code>/shop</code> Main Menu</b> — Clean 27-slot DonutSMP layout (End, Nether, Gear, Food, Shard Shop)</sub>
    </td>
    <td align="center" width="50%">
      <img src="assets/gui_shard_shop.png" alt="EconomyCore Shard Shop (Page 1/2)" width="100%" /><br />
      <sub><b>Shard Shop (Page 1/2)</b> — Spawners (up to Iron Golem) &amp; timed Amethyst Tools via Shards</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <img src="assets/gui_confirm.png" alt="EconomyCore Confirmation Menu" width="100%" /><br />
      <sub><b>Confirmation Menu</b> — Stay-open confirmation dialog for rapid Totem &amp; item buying</sub>
    </td>
    <td align="center" width="50%">
      <img src="assets/gui_auction.png" alt="EconomyCore /ah Auction House" width="100%" /><br />
      <sub><b><code>/ah</code> Auction House</b> — Built-in marketplace with Claim Box, Sort, Category &amp; Search</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <img src="assets/gui_orders.png" alt="EconomyCore /orders Buy Orders" width="100%" /><br />
      <sub><b><code>/orders</code> Buy Orders</b> — Escrow-protected orders, My Orders progress &amp; Claim Box</sub>
    </td>
    <td align="center" width="50%">
      <img src="assets/gui_team.png" alt="EconomyCore /team Menu" width="100%" /><br />
      <sub><b><code>/team</code> Team Menu</b> — Roster, Search, Filter, Permissions, Home Banner &amp; PvP Toggle</sub>
    </td>
  </tr>
</table>

<p>
  <img src="assets/gui_clearlag.png" alt="EconomyCore ClearLag Countdown" width="100%" /><br />
  <sub><b>ClearLag Broadcasts</b> — Configurable entity cleanup countdown notifications in chat</sub>
</p>

</div>

---

## ✨ Why EconomyCore?

**EconomyCore** is a single-JAR, production-hardened All-in-One plugin built to deliver the fast, sleek **EconomySMP / DonutSMP** experience—clean 27-slot small-caps GUIs, hex gradients, animated scoreboards, rank-sorted tablists, namespaced sound design, dynamic supply/demand pricing, and competitive PvP tools—with **zero DRM, zero backdoors, and full open-source freedom**.

- **100% Open-Source & DRM-Free** — No license servers, no Discord key checks, no external loader plugins. Licensed under **GNU AGPL-3.0**.
- **Universal Platform & Version Support** — Runs natively on **CraftBukkit, Bukkit, Spigot, Paper, Purpur, Pufferfish, Folia, and Canvas** across **1.16.5 – 1.21.11+ / 26.x** without ViaVersion or direct `net.md_5.bungee` imports.
- **Folia-Native Thread Safety** — Custom `TaskScheduler` routes every task cleanly across Global, Region, Entity, and Async schedulers.
- **Production Database Suite** — First-class **MariaDB** (auto-loaded native driver + HikariCP tuning), **MySQL**, **SQLite (WAL mode)**, and **MongoDB**, plus optional **Redis Pub/Sub** cross-server sync.
- **Anti-Dupe & Atomic Economy** — Hardened against dupes across `/sell`, Amethyst Sell Axe, Billford, Auction House, Buy Orders, and canonical-lock currency transfers.
- **8 Built-in Languages** — Per-player `/language` GUI picker for **English (`en`), Persian (`fa`), Russian (`ru`), Chinese (`zh`), Spanish (`es`), German (`de`), Turkish (`tr`), and Arabic (`ar`)**.
- **Mathematically Balanced Economy** — Every money shop item is verified above the maximum theoretical sell multiplier (`4.8x = 3.0x Sell Level × 1.6x Dynamic Swing`) to prevent buy/sell arbitrage.
- **Stress-Tested & Verified** — **35/35 JUnit 5 automated tests passing** + live **wire-protocol Scoreboard/Tablist smoke test** + **100-fake-player Paper 1.20.4 stress test** at stable **20.0 TPS** with **zero errors**.

---

## 🖥️ Server Software & Version Compatibility

| Server Software | MC Versions | Scheduler | Scoreboard Backend | Tablist Backend | Notes |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Paper** | `1.16.5 – 1.21.11+ / 26.x` | Paper Async/Main | Adventure `Component` *(unlimited hex)* | Native Adventure + LP Sort | **Recommended single-server** |
| **Purpur / Pufferfish** | `1.16.5 – 1.21.11+ / 26.x` | Paper Async/Main | Adventure `Component` *(unlimited hex)* | Native Adventure + LP Sort | Full parity with Paper |
| **Folia** | `1.20 – 1.21.11+ / 26.x` | Global / Region / Entity / Async | **PacketEvents** (`ScoreFormat.blankScore()`) | Native Header/Footer *(+ PE fallback)* | Install **PacketEvents** for sidebar |
| **Canvas** | `1.20 – 1.21.11+ / 26.x` | Folia-compatible | **PacketEvents** | Native Header/Footer *(+ PE fallback)* | Tested against Folia scheduler API |
| **Spigot** | `1.16.5 – 1.21.11+ / 26.x` | Bukkit Scheduler | Safe Legacy *(128-char title, 64/64 split)* | Legacy Header/Footer + LP Sort | No Adventure required |
| **CraftBukkit / Bukkit** | `1.16.5 – 1.21.11+ / 26.x` | Bukkit Scheduler | Safe Legacy *(128-char title, 64/64 split)* | Legacy Header/Footer + LP Sort | Zero `net.md_5.bungee` imports |

> 💡 Run `/economycore debugscoreboard [player]` on any server software to verify your active backend, `SCOREBOARD_VISIBILITY`, objective name, line count, and tablist header/footer lengths immediately.

---

## 📊 Comparison

| Feature | Closed Commercial Alternatives | EconomyCore v1.1.3 |
| :--- | :--- | :--- |
| **Licensing / DRM** | External loader + license key | **100% Open-Source (AGPL-3.0), Zero DRM** |
| **Folia Support** | Partial / limited | **Native Global / Region / Entity / Async Scheduler** |
| **Folia Scoreboard & Tablist** | Often broken or missing | **Native PacketEvents + Adventure backend** |
| **Multi-Language** | Single language | **8 built-in locales + per-player `/language` GUI** |
| **Auction House (`/ah`)** | Requires extra plugin | **Built-in** (categories, sort, search, tax, claim box) |
| **Buy Orders (`/orders`)** | Requires extra plugin | **Built-in** (escrow, partial fills, My Orders, claim box) |
| **Config Upgrades** | Manual file merging | **Auto-migrating YAML configs** |
| **Team Search** | Stub / incomplete | **Live chat-prompt search & state-aware commands** |
| **Billford Rewards** | Items only | **Items + console command rewards** |
| **Cross-Server Sync** | Paid addon | **Optional built-in Redis Pub/Sub** |
| **Command Control** | Fixed | **Toggle, rename aliases & set permissions in `config.yml`** |
| **Item Worth Lore** | Basic | **PacketEvents live Worth lore + non-bobbing Amethyst timer** |
| **EnderChest** | Vanilla 3 rows | **Persistent 6-row (54-slot) EC + offline viewing** |
| **Database Drivers** | Basic SQLite/MySQL | **MariaDB + MySQL + SQLite (WAL) + MongoDB** |

---

## 🧩 Core Feature Modules

| Module | Highlights |
| :--- | :--- |
| **💰 Economy & Shards** | Atomic `/balance`, offline-safe `/pay` (with optional tax), `/baltop`, `/shards`, `/shardpay`, full `/transactions` ledger. Safe `$0` / `0` shard start by default (`STARTING-BALANCE: 0.0`, `STARTING-SHARDS: 0`). |
| **📈 Sell & Dynamic Worth** | Shulker-aware `/sell` chest GUI, 9-category × 20-level `/sellmulti` progress GUI, sortable `/sellhistory`, `/worth [hand]`, and live supply/demand price decay & recovery. |
| **🛒 Shop & Physical Chests** | Clean 27-slot `/shop` & 2-page Shard Shop (9 Spawners + 6 Amethyst Tools), stay-open confirm pane for rapid Totem buying, plus admin `/shopchest` world shops with stack splitting. |
| **🏛️ Auction House & Buy Orders** | Complete `/ah` (browse, filter, search, expire claim box) and `/orders` with escrow protection, partial deliveries, **My Orders** progress view, and automatic refunds. |
| **⛏️ Amethyst Tools** | Timed 24h **Drill** (3×3), **Tree Chopper**, **Sell Axe**, **3×3 Shovel**, **Water-Draining Bucket**, and **4× Shard Booster** with live countdown timers that never bob in hand. |
| **🛡️ Teams & Homes** | State-aware `/team` (create/join/info when solo; no accidental team-chat when teamless), granular member permissions, PvP toggle, smart SetHome/Home banner, team search, and renameable `/homes`. |
| **🧭 Navigation, TPA & Regions** | Full `/tpa` / `/tpahere` / `/tpaccept` / `/tpadeny` / `/tpacancel` / `/tpauto` (5s warmup, movement & combat checks, live ActionBar), `/rtp`, `/portal`, `/setrtpzone`, `/setnohome`, `/warp`, `/spawn`, `/afk`, Auto-AFK mover, and Selection Wand. |
| **⚔️ PvP & Bounties** | Tunable End Crystal & Respawn Anchor damage multipliers, fast crystals, Anti-Stasis Chamber, combat tagging, `/bounty` system with confirm GUI, and paginated `/killhistory`. |
| **🎒 Utilities & Presentation** | Persistent 6-row EnderChest (`/enderchestsee` online & offline), rotating **Billford** trader NPC, `/keyall`, `/store`, LuckPerms-gated `/nightvision` & `/phantom`, ClearLag countdown, animated Scoreboard (blank red numbers), rank-sorted Tablist, and **8 languages**. |

---

## 💎 Amethyst Tools, Dynamic Pricing & Anti-Dupe

### Timed Amethyst Tools (24h Live Countdown, Non-Bobbing in Hand)

Every tool can be purchased from `/shop` → **Shard Shop (Page 2/2)** or granted via `/economycore amethyst <player> <type> [seconds]`:

| Type Key | Display Name | Special Ability | Default Enchantments |
| :--- | :--- | :--- | :--- |
| `PICKAXE` | **Amethyst Drill** | Mines **9 blocks (3×3)** per break *(excludes dirt/sand/gravel/spawners)* | `MENDING:1`, `EFFICIENCY:5`, `UNBREAKING:3` |
| `AXE` | **Amethyst Tree Chopper** | Fells up to **64 connected logs** + leaves instantly | `MENDING:1`, `EFFICIENCY:5`, `UNBREAKING:3`, `SILK_TOUCH:1` |
| `SELLAXE` | **Amethyst Sell Axe** | Instantly sells every sellable item inside a clicked chest | `MENDING:1`, `EFFICIENCY:5`, `UNBREAKING:3` |
| `SHOVEL` | **Amethyst Shovel** | Excavates **9 soft blocks (3×3)** per break *(grass, dirt, sand, gravel, clay)* | `MENDING:1`, `EFFICIENCY:5`, `UNBREAKING:3` |
| `BUCKET` | **Amethyst Bucket** | Drains **27 water blocks** at once in a 3×3×3 area | — |
| `BOOSTER` | **Shard Booster** | Grants **4× passive & AFK Shard production** for 24 hours | — |

> Live countdown lore is updated via **PacketEvents** on **non-held inventory slots** (and in open GUIs), so the held tool **never bobs or resets mining progress** in your hand!

### Dynamic Market Pricing & Zero-Arbitrage Math

EconomyCore combines two systems to keep your server's economy alive and exploit-proof:
1. **9-Category × 20-Level Sell Multipliers (`/sellmulti`):** Players progress individually in `CROPS`, `ORES`, `MOBS`, `NATURAL`, `ARMOR_AND_TOOLS`, `FISH`, `BOOK`, `POTIONS`, and `BLOCKS`, climbing up to a **`3.0x`** sell multiplier.
2. **Global Supply & Demand Decay (`DYNAMIC-PRICING`):**
   - `MIN-MULTIPLIER: 0.20` — Prevents items from dropping to zero value.
   - `MAX-MULTIPLIER: 1.60` — Rewards scarce, under-sold items.
   - `SELL-IMPACT: 0.00005` — Large bulk dumps gradually lower an item's market price.
   - `RECOVERY-PER-MINUTE: 0.015` — Prices smoothly bounce back over time.
   - `NOISE: 0.01` — Subtle organic fluctuation so the market feels alive.
3. **Zero-Arbitrage Guarantee:** Every money-shop item is verified by `EconomyBalanceTest` to cost strictly more than `baseWorth × 4.8` (`3.0x Sell Level × 1.6x Dynamic Swing`), mathematically eliminating infinite buy-sell loops.

### 🔒 Anti-Dupe & Thread-Safety Guarantees

- **`/sell` GUI:** Guarded with an `AtomicBoolean` + inventory `clear()` **before** crediting money.
- **Amethyst Sell Axe:** Checks `EquipmentSlot.HAND`, expiration timestamp, chest viewer count, and uses `synchronized (inv)` + `clear()` before payout.
- **Billford Trader:** Active trade lock (`activeTrades`) + verified item removal before granting rewards.
- **Auction House & Buy Orders:** `claimedIds` guard on Claim Box withdrawals, `synchronized (order)` on partial fills, full escrow locking and automatic refunds on expiry/cancel.
- **Economy Transfers (`/pay`):** Canonical UUID lock ordering (deadlock-free) + `Double.isFinite` & non-negative validation.
- **Folia Safety:** All player, region, world, and async work runs on the right scheduler via `TaskScheduler` (`runEntity`, `runLocation`, `runGlobal`, `runAsync`).

---

## 🛍️ Video-Accurate `/shop` Layout

EconomyCore reproduces the exact clean **27-slot layout** with empty air backgrounds (zero distracting glass filler):

- **Main Menu (`27 slots`):** 5 centered categories in row 2 (`11–15`):
  - Slot `11` — **End** (`END_STONE`)
  - Slot `12` — **Nether** (`NETHERRACK`)
  - Slot `13` — **Gear** (`TOTEM_OF_UNDYING`)
  - Slot `14` — **Food** (`COOKED_BEEF`)
  - Slot `15` — **Shard Shop** (`AMETHYST_SHARD`)
  - Slot `16` — **Blocks** (`ENABLED: false` by default, toggleable in `shop.yml`)
- **Category Menus (`27 slots`):** 9 items across row 2 (`9–17`), Back button at slot `18`, and Prev/Next arrows at `19` / `26` when multi-page.
- **Shard Shop (2 Pages):**
  - **Page 1 (`9–17`):** `PIG`, `COW`, `ZOMBIE`, `SPIDER`, `SKELETON`, `CREEPER`, `ZOMBIFIED_PIGLIN`, `BLAZE`, and `IRON_GOLEM` Spawners.
  - **Page 2 (`10–15`):** All 6 Amethyst Tools (`DRILL`, `AXE`, `SELLAXE`, `SHOVEL`, `BUCKET`, `BOOSTER`) with live 24-hour timers.
- **Confirmation Menu (`27 slots`):** `remove 64 / 10 / 1` (`9–11`), item preview (`13`), `add 1 / 10 / max` (`15–17`), Cancel (`21`), Confirm (`23`) — stays open after buying so you can rapidly stock up on Totems and supplies.

---

## 🛠️ 5-Minute Admin Quick-Setup & LuckPerms

After dropping `EconomyCore-1.1.3.jar` into `plugins/` and restarting once, stand in-game as OP (`economy.admin`) and run:

```text
# 1. Core server locations
/setspawn
/setafk
/setafkarena

# 2. Selection wand for cuboids & portals (Left-click Pos1, Right-click Pos2)
/economycore wand
/portal create afk_portal afk
/setrtpzone create spawn_rtp
/setnohome create spawn_nohome

# 3. Spawn rotating Billford trader NPC & create physical chest shops
/economycore spawnnpc billford
/shopchest create

# 4. Verify Scoreboard & Tablist live for yourself or any player
/economycore debugscoreboard
```

### Recommended LuckPerms Rank Setup

```text
# Give default players 2 homes (enabled by default in plugin.yml)
lp group default permission set economy.home.slot.2 true

# Example VIP rank perks
lp group vip permission set economy.command.nightvision true
lp group vip permission set economy.command.phantom true
lp group vip permission set economy.command.tpauto true
lp group vip permission set economy.home.slot.5 true

# Example MVP / Media rank perks
lp group mvp permission set economy.command.findplayer true
lp group mvp permission set economy.rtp.bypass true
lp group mvp permission set economy.home.slot.10 true
lp group mvp permission set economy.teleport.instant true

# Staff / Admin
lp group admin permission set economy.admin true
lp group admin permission set economy.combat.bypass true
```

---

## ⚙️ Configuration Files Reference (All 21 Files)

All configuration files **auto-migrate** on startup whenever new default keys are added in updates — no manual YAML merging needed!

| File | Purpose |
| :--- | :--- |
| `config.yml` | Language defaults, starting balance/shards, AFK/Keyall, Combat Manager, PvP multipliers, Dynamic Pricing, Tablist, Lunar Client, Amethyst Tools, and all **62 command toggles/aliases/permissions** |
| `database.yml` | Storage selector (`SQLITE`, `MARIADB`, `MYSQL`, `MONGODB`) + optional **Redis Pub/Sub** |
| `scoreboard.yml` | Sidebar toggle, animated gradient title frames, update ticks, line template, `{team}` & `{shard_booster}` dynamic rows |
| `shop.yml` | 27/54-slot shop categories, prices, slots, Shard Shop Spawners & Amethyst Tools |
| `worth.yml` | Base sell worth entries (`251` pre-balanced items, potions, books, shulker calculation) |
| `auction.yml` | `/ah` listing limit, tax percent, listing fee, min/max price, expiration hours |
| `orders.yml` | `/orders` default active order limit and expiration hours |
| `billford.yml` | Rotating trader interval, required items, item rewards, and console `COMMANDS` rewards |
| `rtp.yml` | Per-world min/max RTP radius, warmup, cooldowns, max attempts, and denied worlds |
| `sounds.yml` | Namespaced sound keys (`sound\|volume\|pitch`) for every GUI, command, teleport, shop & amethyst action |
| `menus.yml` | Small-caps menu styling and layout settings |
| `death-messages.yml` | Customizable PvP and environmental death messages |
| `plugin.yml` | Plugin metadata, Folia flag, auto-loaded MariaDB/MySQL JDBC libraries, permissions |
| `languages/{en,fa,ru,zh,es,de,tr,ar}.yml` | **8 complete locale files** selectable per-player via `/language` |

<details>
<summary><strong>📄 Example Config Snippets (MariaDB + Redis, Billford, Auction, Orders, RTP)</strong></summary>

#### `database.yml` — Production MariaDB + Redis Cross-Server Sync
```yaml
DATABASE: "MARIADB"

MARIADB:
  HOST: "127.0.0.1"
  PORT: 3306
  DATABASE: "economycore"
  USERNAME: "economy"
  PASSWORD: "change-me"
  SSL: false
  POOL-SIZE: 10

REDIS:
  ENABLED: true
  HOST: "127.0.0.1"
  PORT: 6379
  PASSWORD: ""
  CHANNEL: "economycore:sync"
```

#### `billford.yml` — Item + Console Command Rewards
```yaml
ACTIVE-INDEX: 0
INTERVAL-DAYS: 3
TRADES:
  "1":
    REQUIRED:
      - "DIAMOND:16"
      - "GOLD_INGOT:32"
    REWARD:
      MATERIAL: "NETHERITE_INGOT"
      AMOUNT: 2
      GIVE-ITEM: true
      NAME: "&#6BF18Dʙɪʟʟꜰᴏʀᴅ ʀᴇᴡᴀʀᴅ"
      LORE:
        - "&7Traded with Billford!"
      COMMANDS:
        - "eco give %player% 5000"
```

#### `auction.yml` & `orders.yml`
```yaml
# auction.yml
AUCTION:
  DEFAULT-LISTING-LIMIT: 5
  TAX-PERCENT: 5.0
  LISTING-FEE: 0.0
  MIN-PRICE: 1.0
  MAX-PRICE: 100000000000.0
  DURATION-HOURS: 48

# orders.yml
ORDERS:
  DEFAULT-LIMIT: 5
  DURATION-HOURS: 72
```

#### `rtp.yml`
```yaml
PLAYERS-IN-RTP: 3
MAX-ATTEMPTS: 16
WARMUP-SECONDS: 3
DEFAULT-COOLDOWN: 60
WORLDS:
  WORLD:
    MIN-RADIUS: 500
    MAX-RADIUS: 5000
    COOLDOWN: 60
  WORLD_NETHER:
    MIN-RADIUS: 250
    MAX-RADIUS: 2500
    COOLDOWN: 90
  WORLD_THE_END:
    MIN-RADIUS: 500
    MAX-RADIUS: 4000
    COOLDOWN: 120
```

</details>

---

## ⌨️ Commands & Permissions (All 62 Commands)

Every command can be toggled on/off, given custom aliases, or reassigned a LuckPerms permission node in `config.yml`. Click a category below to expand.

<details open>
<summary><strong>💰 Economy & Shards (6 commands)</strong></summary>

| Command | Aliases | Permission | Description |
| :--- | :--- | :--- | :--- |
| `/balance [player]` | `bal`, `money` | — | Check your or another player's balance |
| `/pay <player> <amount>` | — | — | Transfer money (supports offline players) |
| `/baltop` | `balancetop` | — | View the top money leaderboard |
| `/shards [player]` | — | — | Check your or another player's shard count |
| `/shardpay <player> <amount>` | — | — | Transfer shards to another player |
| `/transactions` | — | — | View your paginated Money & Shards ledger |

</details>

<details>
<summary><strong>🛒 Market, Shop & Trading (9 commands)</strong></summary>

| Command | Aliases | Permission | Description |
| :--- | :--- | :--- | :--- |
| `/sell` | — | — | Open sell GUI (supports full shulker boxes) |
| `/sellmulti` | `sellmultiplier`, `multi` | — | Open 9-category × 20-level multiplier progress GUI |
| `/sellhistory` | — | — | View your sortable personal sell history |
| `/worth [hand]` | `price`, `prices` | — | Browse item worth & dynamic market multipliers |
| `/shop` | — | — | Open categorized `/shop` & Shard Shop |
| `/store` | — | — | Display server webstore link |
| `/billford` | — | — | Open the rotating Billford trader menu |
| `/ah` | `auction`, `auctionhouse` | — | Open the player-to-player Auction House |
| `/orders` | `order` | — | Open Buy Orders & My Orders progress view |

</details>

<details>
<summary><strong>🛡️ Teams, PvP & Social (7 commands)</strong></summary>

| Command | Aliases | Permission | Description |
| :--- | :--- | :--- | :--- |
| `/team` | `teams`, `clan` | — | State-aware Team GUI & commands (solo vs member) |
| `/bounty [player] [amount]` | `bounties` | — | Browse or place player bounties |
| `/stats [player]` | `profile` | — | View player profile & PvP statistics |
| `/leaderboards` | `lb`, `top` | — | View leaderboards with live Top-5 hover previews |
| `/killhistory` | `kds` | — | View your paginated PvP kill/death log |
| `/settings` | `prefs` | — | Toggle personal gameplay & notification preferences |
| `/language` | `lang`, `locale` | — | Pick your language (8 built-in languages) |

</details>

<details>
<summary><strong>🧭 Navigation, Homes & TPA (14 commands)</strong></summary>

| Command | Aliases | Permission | Description |
| :--- | :--- | :--- | :--- |
| `/rtp` | `randomtp` | — *(bypass: `economy.rtp.bypass`)* | Random teleport with cooldown & zone support |
| `/spawn` | — | — | Teleport to server spawn |
| `/afk` | — | — | Teleport to the AFK shard arena |
| `/homes` | `home` | — *(slots: `economy.home.slot.2/5/10`)* | Manage & rename your personal homes |
| `/sethome [name]` | — | — | Save a home location (respects No-Home regions) |
| `/delhome <name>` | — | — | Delete a saved home |
| `/tpa <player>` | — | — | Request to teleport to a player |
| `/tpahere <player>` | — | — | Request a player to teleport to you |
| `/tpaccept [player]` | `tpaaccept` | — | Accept an incoming teleport request |
| `/tpadeny [player]` | `tpdeny` | — | Deny an incoming teleport request |
| `/tpacancel [player]` | — | — | Cancel an outgoing teleport request |
| `/tpauto` | — | `economy.command.tpauto` | Auto-accept incoming TPA requests (live ActionBar) |
| `/warp [name]` | `warps` | — | Teleport to server warps |
| `/findplayer <player>` | `fp` | `economy.command.findplayer` | Locate another player (rank-gated) |

</details>

<details>
<summary><strong>🧰 Utility, QoL & Info (9 commands)</strong></summary>

| Command | Aliases | Permission | Description |
| :--- | :--- | :--- | :--- |
| `/nightvision` | `nv` | `economy.command.nightvision` | Toggle Night Vision (LuckPerms rank-gated) |
| `/phantom` | — | `economy.command.phantom` | Toggle phantom spawning (LuckPerms rank-gated) |
| `/rules` | — | — | Open the server rules GUI |
| `/info` | `guide` | — | Open the server info & guide GUI |
| `/help` | `?` | — | View interactive help menu |
| `/media` | — | — | Open the media/creator links GUI |
| `/discord` | — | — | Display Discord invite link |
| `/twitter` | — | — | Display Twitter/X link |
| `/keyall` | — | — | View Keyall event countdown |

</details>

<details>
<summary><strong>🛠️ Admin Management Suite — All require <code>economy.admin</code> (17 commands)</strong></summary>

| Command | Aliases | Description |
| :--- | :--- | :--- |
| `/economycore <subcommand>` | `ec`, `donutcore` | `reload`, `debugscoreboard`, `wand`, `amethyst`, `givespawner`, `setworth`, `nextbillford`, `keyall`, `clearlag`, `wipe`, `transactions`, `kds`, `eco`, `crystalDamage`, `anchorDamage`, `saveProfiles`, `saveTeams`, `setSpawnLocation`, `setAfkLocation`, `spawnnpc billford` |
| `/economy` | `eco`, `balmanager`, `moneymanager` | Give, take, set, or inspect player balances |
| `/shardmanager` | — | Manage player shards & multipliers |
| `/profilemanager` | `pm` | View & manage player profiles (`view <player>` GUI) |
| `/teammanager` | `tm` | Admin team inspection, edit & management |
| `/bountymanager` | `bm` | Admin bounty inspection & removal |
| `/shopchest` | — | Create, delete, or list physical shop chests |
| `/enderchestsee <player>` | `ecsee` | View & edit 6-row EnderChest (online & offline) |
| `/setspawn` | — | Set the server spawn location |
| `/setafk` | — | Set the AFK teleport point |
| `/setafkarena` | `setafkloc`, `setafklocation` | Set the AFK arena location |
| `/portal` | `portals` | Manage RTP / AFK portals |
| `/setrtpzone` | — | Define an RTP cuboid zone |
| `/setnohome` | — | Define a No-Home restriction cuboid |
| `/warpmanager` | — | Create, delete & manage server warps |
| `/cuboid` | — | Manage named cuboid areas |
| `/spawnstash` | — | Manage Spawn Stash / item recovery |

</details>

<details>
<summary><strong>🔑 Extra Permission Nodes</strong></summary>

| Permission | Default | Description |
| :--- | :--- | :--- |
| `economy.admin` | `op` | Full access to all administrative commands |
| `economy.combat.bypass` | `op` | Bypass combat-tag restrictions |
| `economy.teleport.instant` | `false` | Bypass teleport warmup countdown |
| `economy.rtp.bypass` | `false` | Bypass RTP cooldowns |
| `economy.home.slot.2` | `true` | Allow 2 home slots |
| `economy.home.slot.5` | `false` | Allow 5 home slots |
| `economy.home.slot.10` | `false` | Allow 10 home slots |

</details>

---

## 🏷️ PlaceholderAPI Placeholders

| Category | Placeholders |
| :--- | :--- |
| **Economy** | `%economy_nicestMoney%` · `%economy_money%` · `%economy_money_short%` · `%economy_shards%` · `%economy_shards_formatted%` |
| **Combat & Stats** | `%economy_kills%` · `%economy_deaths%` · `%economy_kd%` · `%economy_killstreak%` · `%economy_highest_killstreak%` |
| **Activity** | `%economy_playtime%` · `%economy_blocks_placed%` · `%economy_blocks_broken%` · `%economy_mobs_killed%` |
| **Social** | `%economy_team%` · `%economy_team_members%` · `%economy_bounty%` · `%economy_bounty_raw%` · `%economy_in_combat%` · `%economy_chat_color%` |
| **Leaderboards** | `%economy_lb_<stat>_<pos>_name%` · `%economy_lb_<stat>_<pos>_value%` *(supports `camelCase` & `snake_case`)* |

---

## 🔌 Soft Dependencies & Integrations

All integrations are **optional** (`softdepend`) — EconomyCore starts cleanly with zero extra plugins installed:

| Plugin | What It Unlocks |
| :--- | :--- |
| **Vault** | Registers EconomyCore as the server's primary economy provider for every Vault-compatible plugin |
| **LuckPerms** | Rank prefixes/suffixes in chat & tablist, weight-based tablist sorting, and rank-gated commands |
| **PlaceholderAPI** | Registers the full `%economy_*%` expansion for external holograms, menus & chat plugins |
| **PacketEvents** | Live packet Worth lore (with Shulker Box contents), non-bobbing Amethyst tool timers & **Folia sidebar Scoreboard** |
| **Lunar Client (`Apollo`)** | Optional reflection-based Team View markers & Rich Presence (`EconomySMP`) |
| **SmartSpawner / FancyNPCs** | Optional soft integration hooks when present |

---

## 🗄️ Database & Cross-Server Sync

Configure your storage backend in `database.yml`:

- **SQLite** *(default)* — Zero setup, HikariCP pooled with **WAL mode** enabled.
- **MariaDB** *(recommended for production)* — Native `org.mariadb.jdbc:mariadb-java-client:3.3.3` auto-loaded via `plugin.yml` + HikariCP prepared-statement caching.
- **MySQL** — Native `com.mysql:mysql-connector-j:8.3.0` auto-loaded via `plugin.yml` + HikariCP pooling.
- **MongoDB** — Sync driver for standalone or MongoDB Atlas deployments.
- **Redis Pub/Sub** *(optional)* — Enable `REDIS.ENABLED: true` for real-time cross-server synchronization.

---

## 🏗️ Architecture (69 Java Classes)

<details>
<summary><strong>Click to expand project source structure</strong></summary>

```text
src/main/java/com/economycore/
├── EconomyCorePlugin.java          # Bootstrap, dependency wiring & 62 command handlers
├── command/
│   └── CommandRegistry.java        # Dynamic CommandMap registration, aliases & tab-complete
├── compat/                         # Universal cross-version & Folia compatibility layer
│   ├── ColorUtil.java              # Hex (&#RRGGBB), gradients, MiniMessage subset & small-caps
│   ├── CompatUtil.java             # Material, enchant, particle, InventoryView, Adventure & legacy split
│   ├── NumberFormatUtil.java       # Short/comma formatting, k/m/b parsing, durations & bars
│   └── TaskScheduler.java          # Unified CraftBukkit/Spigot/Paper/Folia scheduler
├── config/
│   ├── ConfigManager.java          # 13 auto-migrating YAML configuration files
│   ├── LanguageManager.java        # 8-language per-player localization engine
│   └── SoundManager.java           # Namespaced sound playback (no org.bukkit.Sound enums)
├── storage/                        # Pluggable persistence & cross-server sync
│   ├── StorageProvider.java        # Async-ready storage interface
│   ├── SqlStorageProvider.java     # HikariCP + SQLite (WAL) / MySQL / MariaDB
│   ├── MongoStorageProvider.java   # MongoDB Atlas / standalone backend
│   ├── ItemSerializer.java         # Base64 ItemStack[] serialization
│   ├── RedisSyncService.java       # Cross-server Pub/Sub interface
│   └── RedisJedisBackend.java      # Optional Jedis-backed Redis implementation
├── model/                          # 11 clean domain models (Profile, Team, Bounty, Order, Cuboid...)
├── manager/                        # 22 cohesive feature managers (Economy, Sell, Shop, AH, Orders...)
├── gui/                            # 8 holder-based, click-safe GUI classes (zero title matching)
├── listener/                       # 6 event listeners (Lifecycle, PvP, Amethyst, ShopChest, World, Chat)
└── hook/                           # 7 soft-dep hooks (Vault, PAPI, LP, PacketEvents Worth & Scoreboard, Lunar)
```

</details>

---

## 🚀 Build, Audit & Installation

### Requirements
- **Java 17+** (Temurin recommended)
- **Maven 3.9+** *(only needed when building from source)*
- **Recommended Soft Dependencies:** `Vault`, `LuckPerms`, `PlaceholderAPI`, `PacketEvents`

### Quick Install
1. Download `EconomyCore-1.1.3.jar` from the **[Latest Release](https://github.com/ParhamAl/EconomyCore/releases/latest)**.
2. Drop it into your server's `plugins/` folder.
3. Start the server once to auto-generate all **21 configuration & language files**.
4. Configure `database.yml`, `config.yml`, `shop.yml`, `worth.yml`, and `scoreboard.yml`.
5. Run `/economycore reload` (or restart) to apply your changes.

### Build From Source
```bash
git clone https://github.com/ParhamAl/EconomyCore.git
cd EconomyCore
mvn clean test package
```
Output JAR: `target/EconomyCore-1.1.3.jar`

### Release Audit Summary
- **69 Java source files** compiled cleanly with Java 17
- **Zero direct** `InventoryView.getTopInventory()` / `org.bukkit.Sound` / `net.md_5.bungee` bytecode references
- **35/35 JUnit 5 tests passing** (`0 Failures, 0 Errors, 0 Skipped`)
- **Live wire-protocol smoke test:** all 5 Scoreboard & Tablist packets verified on Paper 1.20.4
- **Live 100-fake-player Paper 1.20.4 stress test:** stable **20.0 TPS**, **0 errors**

---

## ❓ FAQ & Troubleshooting

<details>
<summary><strong>Scoreboard isn't showing on Folia 1.20–26.x — how do I enable it?</strong></summary>

Folia disables direct Bukkit scoreboard mutations across regions. Install **PacketEvents** alongside EconomyCore, restart, and EconomyCore automatically activates its native `PacketEventsScoreboardBackend` with hidden red numbers (`ScoreFormat.blankScore()`). Run `/economycore debugscoreboard` to confirm!

</details>

<details>
<summary><strong>Why do new players start with $0 and 0 Shards?</strong></summary>

By design, EconomyCore prevents free-currency exploits (`STARTING-BALANCE: 0.0`, `STARTING-SHARDS: 0` in `config.yml`). You can change those values anytime if your server wants a starter bonus.

</details>

<details>
<summary><strong>Do I need ViaVersion or a custom Resource Pack?</strong></summary>

No. EconomyCore uses pure cross-version reflection (`CompatUtil`), namespaced sounds, and standard Unicode without requiring any Resource Pack or ViaVersion to run on `1.16.5 – 1.21.11+ / 26.x`.

</details>

<details>
<summary><strong>Can I disable or rename commands to avoid conflicts with other plugins?</strong></summary>

Yes! Every one of the **62 commands** has its own `ENABLED`, `ALIASES`, and `PERMISSION` entry under `COMMANDS:` in `config.yml`. Set `ENABLED: false` to disable a command completely.

</details>

<details>
<summary><strong>How do I switch from SQLite to MariaDB?</strong></summary>

Stop the server, create an empty MariaDB database, set `DATABASE: "MARIADB"` and your credentials in `database.yml`, then start the server. EconomyCore auto-loads the native MariaDB JDBC driver (`3.3.3`) via `plugin.yml` and builds all tables automatically.

</details>

<details>
<summary><strong>What does the GNU AGPL-3.0 license mean for my server?</strong></summary>

You are free to use, modify, and run EconomyCore on any Minecraft server (including commercial servers) for free! If you distribute modified versions of EconomyCore or run modified source as a networked service, you must share your source changes under the same **AGPL-3.0** license. See [LICENSE](LICENSE) for full terms.

</details>

---

<div align="center">

<p>
  <a href="CHANGELOG.md">Changelog</a> · <a href="CONTRIBUTING.md">Contributing Guide</a> · <a href="SECURITY.md">Security Policy</a> · <a href="LICENSE">AGPL-3.0 License</a>
</p>

<br />

⭐ **If EconomyCore helps your server, give it a Star to help others discover it!**

</div>
