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

[![Download v1.1.2](https://img.shields.io/badge/Download-v1.1.2%20JAR-8b5cf6?style=flat-square&labelColor=161b22&logo=github)](https://github.com/ParhamAl/EconomyCore/releases/latest)
[![Changelog](https://img.shields.io/badge/Changelog-v1.1.2-06b6d4?style=flat-square&labelColor=161b22)](CHANGELOG.md)
[![Report Bug](https://img.shields.io/badge/Report-Bug-ef4444?style=flat-square&labelColor=161b22)](https://github.com/ParhamAl/EconomyCore/issues/new?template=bug_report.md)
[![Request Feature](https://img.shields.io/badge/Request-Feature-f59e0b?style=flat-square&labelColor=161b22)](https://github.com/ParhamAl/EconomyCore/issues/new?template=feature_request.md)

<br />

🌐 **English** · [فارسی (Persian)](README_FA.md)

<br />

[GUIs](#-in-game-gui-showcase) · [Overview](#-why-economycore) · [Comparison](#-comparison) · [Features](#-core-feature-modules) · [Shop](#-video-accurate-shop-layout) · [Commands](#-commands--permissions-all-62-commands) · [Placeholders](#-placeholderapi-placeholders) · [Database](#-database--cross-server-sync) · [Install](#-build-audit--installation)

</div>

---

## 📸 In-Game GUI Showcase

<div align="center">

> All screenshots below are **100% real in-game captures** from **EconomyCore v1.1.2** running on Paper 1.20.4.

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

- **100% Open-Source & DRM-Free** — No license servers, no Discord key checks, no external loader plugins.
- **Universal Platform & Version Support** — Runs natively on **CraftBukkit, Bukkit, Spigot, Paper, Purpur, Pufferfish, Folia, and Canvas** across **1.16.5 – 1.21.11+ / 26.x** without ViaVersion or direct `net.md_5.bungee` imports.
- **Folia-Native Thread Safety** — Custom `TaskScheduler` routes every task cleanly across Global, Region, Entity, and Async schedulers.
- **Production Database Suite** — First-class **MariaDB** (auto-loaded native driver + HikariCP tuning), **MySQL**, **SQLite (WAL mode)**, and **MongoDB**, plus optional **Redis Pub/Sub** cross-server sync.
- **Anti-Dupe & Atomic Economy** — Hardened against dupes across `/sell`, Amethyst Sell Axe, Billford, Auction House, Buy Orders, and canonical-lock currency transfers.
- **8 Built-in Languages** — Per-player `/language` GUI picker for **English (`en`), Persian (`fa`), Russian (`ru`), Chinese (`zh`), Spanish (`es`), German (`de`), Turkish (`tr`), and Arabic (`ar`)**.
- **Mathematically Balanced Economy** — Every money shop item is verified above the maximum theoretical sell multiplier (`4.8x = 3.0x Sell Level × 1.6x Dynamic Swing`) to prevent buy/sell arbitrage.
- **Stress-Tested & Verified** — **35/35 JUnit 5 automated tests passing** + live **wire-protocol Scoreboard/Tablist smoke test** + **100-fake-player Paper 1.20.4 stress test** at stable **20.0 TPS** with **zero errors**.

---

## 📊 Comparison

| Feature | Closed Commercial Alternatives | EconomyCore v1.1.2 |
| :--- | :--- | :--- |
| **Licensing / DRM** | External loader + license key | **100% Open-Source (AGPL-3.0), Zero DRM** |
| **Folia Support** | Partial / limited | **Native Global / Region / Entity / Async Scheduler** |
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
| `/economycore <subcommand>` | `ec`, `donutcore` | `reload`, `wand`, `amethyst`, `givespawner`, `setworth`, `nextbillford`, `keyall`, `clearlag`, `wipe`, `transactions`, `kds`, `crystalDamage`, `anchorDamage`, `saveProfiles`, `saveTeams`, `setSpawnLocation`, `setAfkLocation`, `spawnnpc billford` |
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
│   ├── CompatUtil.java             # Material, enchantment, particle, InventoryView & shulker resolvers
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
└── hook/                           # 6 soft-dep hooks (Vault, PAPI, LuckPerms, PacketEvents, Lunar)
```

</details>

---

## 🚀 Build, Audit & Installation

### Requirements
- **Java 17+** (Temurin recommended)
- **Maven 3.9+** *(only needed when building from source)*
- **Recommended Soft Dependencies:** `Vault`, `LuckPerms`, `PlaceholderAPI`, `PacketEvents`

### Quick Install
1. Download `EconomyCore-1.1.2.jar` from the **[Latest Release](https://github.com/ParhamAl/EconomyCore/releases/latest)**.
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
Output JAR: `target/EconomyCore-1.1.2.jar`

### Release Audit Summary
- **69 Java source files** compiled cleanly with Java 17
- **Zero direct** `InventoryView.getTopInventory()` / `org.bukkit.Sound` / `net.md_5.bungee` bytecode references
- **35/35 JUnit 5 tests passing** (`0 Failures, 0 Errors, 0 Skipped`)
- **Live wire-protocol smoke test:** all 5 Scoreboard & Tablist packets verified on Paper 1.20.4
- **Live 100-fake-player Paper 1.20.4 stress test:** stable **20.0 TPS**, **0 errors**

---

<div align="center">

<p>
  <a href="CHANGELOG.md">Changelog</a> · <a href="CONTRIBUTING.md">Contributing Guide</a> · <a href="SECURITY.md">Security Policy</a> · <a href="LICENSE">AGPL-3.0 License</a>
</p>

<br />

⭐ **If EconomyCore helps your server, give it a Star to help others discover it!**

</div>
