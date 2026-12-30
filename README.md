<div align="center">

# ⚡ EconomyCore

**Universal, Open, DRM-Free All-in-One EconomySMP Core Plugin**  
Built for **CraftBukkit, Bukkit, Spigot, Paper, Purpur, Pufferfish, Folia, and Canvas** — Minecraft **1.16.5 – 1.21.11+ / 26.x** (Java 17+)

<p>
  <img src="https://img.shields.io/badge/Version-v1.0.0-00b894?style=for-the-badge" alt="Version v1.0.0" />
  <img src="https://img.shields.io/badge/Minecraft-1.16.5%20--%201.21.11%2B%20%2F%2026.x-5865F2?style=for-the-badge" alt="Minecraft Versions" />
  <img src="https://img.shields.io/badge/Platforms-Paper%20%E2%80%A2%20Folia%20%E2%80%A2%20Spigot%20%E2%80%A2%20Bukkit-f39c12?style=for-the-badge" alt="Platforms" />
</p>
<p>
  <img src="https://img.shields.io/badge/Java-17%2B-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java 17+" />
  <img src="https://img.shields.io/badge/Storage-MariaDB%20%E2%80%A2%20MySQL%20%E2%80%A2%20SQLite%20%E2%80%A2%20MongoDB-003545?style=for-the-badge" alt="Storage" />
  <img src="https://img.shields.io/badge/Tests-30%2F30%20Passing-2ecc71?style=for-the-badge" alt="Tests Passing" />
  <img src="https://img.shields.io/badge/License-MIT-blue?style=for-the-badge" alt="MIT License" />
</p>

🇬🇧 **English** · [🇮🇷 فارسی (Persian)](README_FA.md) · [⬇️ Latest Release (JAR)](https://github.com/craftlolo18-ctrl/EconomyCore/releases/latest)

</div>

---

## Executive Overview

**EconomyCore** is a production-grade, single-JAR All-in-One EconomySMP plugin engineered to faithfully deliver the fast, modern EconomySMP / DonutSMP experience—including clean 27-slot small-caps GUIs, hex color palette, animated scoreboard, rank-sorted tablist, namespaced sounds, dynamic market pricing, and PvP utilities—while eliminating every limitation of commercial closed-source alternatives.

- **Zero DRM & Open Architecture** — No license servers, no Discord keys, no external loader plugins.
- **Universal Software & Version Support** — Runs natively on **CraftBukkit, Bukkit, Spigot, Paper, Purpur, Pufferfish, Folia, and Canvas** across **1.16.5 – 1.21.11+ / 26.x** with zero direct `net.md_5.bungee` imports.
- **First-Class Database Backends** — **MariaDB** (native driver + HikariCP tuning), **MySQL**, **SQLite** (with **WAL mode**), and **MongoDB**, plus optional **Redis Pub/Sub**.
- **Folia-Native Thread Safety** — Uses a custom `TaskScheduler` routing work across Global, Region, Entity, and Async schedulers.
- **Cross-Version Safe** — Zero `InventoryView.getTitle()` calls, zero hardcoded `org.bukkit.Sound` enum constants, string-based material/particle/enchantment resolvers.
- **Multi-Language (8 Languages)** — Built-in per-player `/language` GUI picker supporting **English (`en`), Persian (`fa`), Russian (`ru`), Chinese (`zh`), Spanish (`es`), German (`de`), Turkish (`tr`), and Arabic (`ar`)**.
- **Zero Arbitrage & Balanced Economy** — Every money shop item is mathematically verified above the maximum theoretical sell multiplier (`4.8x = 3.0x Sell Level × 1.6x Dynamic Swing`).
- **Automated Verification** — **30/30 JUnit 5 tests passing** (including real HikariCP + SQLite full CRUD round-trips, YAML validation for all 21 resources, shop layout, anti-arbitrage, and concurrent stress/security audits) plus **live Paper 1.20.4 smoke testing**.

---

## Key Improvements Over Standard EconomySMP Core

| Feature | Standard EconomySMP Core | EconomyCore v1.0.0 |
|---|---|---|
| DRM / Licensing | Required external loader + key | **100% Open, DRM-Free** |
| Folia Support | Limited / partial | **Native Region/Entity/Global/Async Scheduler** |
| Multi-Language | Single language | **8 built-in languages + `/language` GUI** |
| Auction House (`/ah`) | External plugin needed | **Built-in** (categories, sort, search, tax, limits, claim box) |
| Buy Orders (`/orders`) | External plugin needed | **Built-in** (escrow, partial deliveries, My Orders, claim box) |
| Config Updates | Manual merging | **Auto-migrating YAML configs** |
| Team Search | Stub / WIP | **Live chat-prompt team search** |
| Billford Rewards | Items only | **Items + console command rewards** |
| Cross-Server Sync | Paid addon | **Built-in optional Redis Pub/Sub** |
| Command Toggle & Aliases | Fixed | **100% configurable in `config.yml`** |
| Item Worth Lore | Basic | **PacketEvents live Worth lore + non-held Amethyst timer** |
| Persistent EnderChest | 3-row vanilla | **6-row (54-slot) live synced EnderChest + offline viewing** |

---

## Architecture & Module Structure (68 Java Classes)

```text
src/main/java/com/economycore/
├── EconomyCorePlugin.java          # Main bootstrap, dependency wiring & command handlers
├── command/
│   └── CommandRegistry.java        # Dynamic CommandMap registration, aliases & tab-complete
├── compat/                         # Universal cross-version & Folia compatibility layer
│   ├── ColorUtil.java              # Hex (&#RRGGBB), gradients, MiniMessage subset & small-caps
│   ├── CompatUtil.java             # Material, enchantment, particle & shulker box resolvers
│   ├── NumberFormatUtil.java       # Short/comma formatting, k/m/b parsing, durations & bars
│   └── TaskScheduler.java          # Paper/Spigot/Folia unified scheduler abstraction
├── config/
│   ├── ConfigManager.java          # 13 auto-migrating YAML config files
│   ├── LanguageManager.java        # 8-language per-player localization engine
│   └── SoundManager.java           # Namespaced sound playback (no org.bukkit.Sound enums)
├── storage/                        # Pluggable persistence & cross-server sync
│   ├── StorageProvider.java        # Unified async-ready storage contract
│   ├── SqlStorageProvider.java     # HikariCP + SQLite / MySQL / MariaDB (all tables)
│   ├── MongoStorageProvider.java   # MongoDB Atlas / standalone provider
│   ├── ItemSerializer.java         # Base64 ItemStack[] serialization
│   ├── RedisSyncService.java       # Cross-server Pub/Sub event interface
│   └── RedisJedisBackend.java      # Optional Jedis-backed Redis implementation
├── model/                          # 11 clean domain models
│   ├── PlayerProfile.java          # Economy, stats, homes (+ display names), settings, sell data
│   ├── TeamData.java               # Teams, leaders, granular member permissions, team home
│   ├── BountyData.java             # Player bounty records
│   ├── BuyOrder.java               # Escrow buy orders
│   ├── AuctionListing.java         # Auction House listings
│   ├── MarketPriceState.java       # Dynamic pricing multipliers
│   ├── ShopChestData.java          # World shop chest definitions
│   ├── CuboidArea.java             # Spawn / AFK / RTP Zone / RTP Portal / No-Home cuboids
│   ├── WarpData.java               # Named warps
│   ├── TransactionRecord.java      # Full money & shard audit ledger
│   └── KillDeathRecord.java        # PvP kill/death history log
├── manager/                        # 22 cohesive feature managers
│   ├── EconomyManager.java         # Atomic money/shards transactions & audit logging
│   ├── ProfileManager.java         # Profile caching, offline lookup & data transfer
│   ├── WorthManager.java           # Item/book/potion/shulker pricing + smart fallback worth
│   ├── DynamicPricingManager.java  # Supply/demand decay & auto-recovery engine
│   ├── SellManager.java            # 9-category sell system with 20-level multipliers
│   ├── ShopManager.java            # Configurable 27/54-slot shop categories & purchases
│   ├── ShopChestManager.java       # Physical chest shops with full stack splitting
│   ├── AuctionManager.java         # Player-to-player Auction House
│   ├── OrderManager.java           # Buy Orders & escrow fulfillment
│   ├── BillfordManager.java        # Rotating trader NPC with countdown & command rewards
│   ├── AmethystToolManager.java    # Timed Amethyst tools & shard booster
│   ├── ShardAfkManager.java        # AFK arena, Auto-AFK mover, passive shards & Keyall
│   ├── TeamManager.java            # Team creation, invites, homes, PvP toggle & search
│   ├── BountyManager.java          # Bounties, placement, claim & manager tools
│   ├── TeleportManager.java        # Homes, Warps, Spawn, TPA, Back & RTP
│   ├── CuboidManager.java          # Selection wand & cuboid/portal management
│   ├── CombatManager.java          # Combat tagging & anti-logout tracking
│   ├── EnderChestManager.java      # Persistent 6-row EnderChest & vanilla migration
│   ├── LeaderboardManager.java     # Cached leaderboards (camelCase & snake_case)
│   ├── ScoreboardTabManager.java   # Animated scoreboard (blank red numbers) & tab sorting
│   ├── SpawnStashManager.java      # Safe stash & item recovery
│   └── ClearLagManager.java        # Configurable entity/item cleanup with countdown
├── gui/                            # 8 clean, click-safe GUI classes
│   ├── EconomyGui.java             # Holder-based GUI framework (no title matching!)
│   ├── GuiListener.java            # Safe click/drag/close routing
│   ├── ItemBuilder.java            # Fluent ItemStack builder
│   ├── ConfirmGui.java             # Reusable confirm/cancel dialog
│   ├── MarketGuis.java             # Sell, Multipliers, Progress, History, Worth, Shop, Billford
│   ├── AuctionOrdersGuis.java      # Auction House, Buy Orders, My Orders & claim boxes
│   ├── SocialTeamGuis.java         # Team menu, permissions, search, homes & rename flow
│   └── UtilityAdminGuis.java       # Bounties, confirm bounty, admin homes, wipe & audit GUIs
├── listener/                       # 6 event listeners
│   ├── PlayerLifecycleListener.java# Join/quit, 6-row EC hook, respawn-on-bed, mob radius
│   ├── CombatPvpListener.java      # Crystals, Respawn Anchors, Anti-Stasis, combat rules
│   ├── AmethystToolListener.java   # 3x3 mining, tree chopper, sell axe, bucket drain
│   ├── ShopChestListener.java      # Physical shop chest interaction & protection
│   ├── WorldStatsListener.java     # Selection wand, AFK portal, Billford NPC right-click
│   └── ChatListener.java           # Chat formatting, hover stats & interactive chat prompts
└── hook/                           # 6 soft-dependency integrations
    ├── VaultEconomyHook.java       # Full Vault economy provider
    ├── PlaceholderApiHook.java     # Rich %economy_*% placeholder expansion
    ├── LuckPermsHook.java          # Rank prefix/suffix & tab weight sorting
    ├── PacketEventsWorthHook.java  # Packet-level setup & lifecycle
    ├── PacketEventsWorthListener.java # Live Worth lore + non-held Amethyst timer packets
    └── LunarClientHook.java        # Reflection-based Apollo Team View & Rich Presence
```

---

## Video-Accurate `/shop` Layout

The `/shop` menu reproduces the exact clean **27-slot layout** (no distracting glass pane filler):

- **Main Shop Menu (`27 slots`):** 5 centered categories in row 2 (`11–15`):
  - Slot `11` — **End** (`END_STONE`)
  - Slot `12` — **Nether** (`NETHERRACK`)
  - Slot `13` — **Gear** (`TOTEM_OF_UNDYING`)
  - Slot `14` — **Food** (`COOKED_BEEF`)
  - Slot `15` — **Shard Shop** (`AMETHYST_SHARD`)
  - Slot `16` — **Blocks** (`ENABLED: false` by default, toggleable in `shop.yml`)
- **Sub-Category Menus (`27 slots`):** 9 items across row 2 (slots `9–17`), Back button at slot `18`, and Prev/Next arrows at `19` / `26` when multi-page.
- **Shard Shop (2 pages):**
  - **Page 1 (`9–17`):** `PIG`, `COW`, `ZOMBIE`, `SPIDER`, `SKELETON`, `CREEPER`, `ZOMBIFIED_PIGLIN`, `BLAZE`, and `IRON_GOLEM` Spawners.
  - **Page 2 (`10–15`):** All 6 Amethyst Tools (`DRILL`, `AXE`, `SELLAXE`, `SHOVEL`, `BUCKET`, `BOOSTER`) with live 24-hour timers.
- **Confirmation Menu (`27 slots`):** Clean empty layout, `remove 64/10/1` (`9–11`), preview (`13`), `add 1/10/max` (`15–17`), Cancel (`21`), Confirm (`23`), with button click sound effects and automatic hiding of quantity controls when `MAX-QUANTITY: 1`.

---

## Core Feature Modules

- **Economy & Banking:** `/balance`, `/pay` (offline support + optional tax), `/baltop`, `/eco`, full transaction audit ledger (`/transactions`).
- **Default Safe Start:** Players start with `$0` money and `0` shards (`STARTING-BALANCE: 0.0`, `STARTING-SHARDS: 0`).
- **Sell & Worth:** `/sell` (shulker-aware chest GUI), `/sellmulti` (9 categories × 20 levels), `/sellhistory`, `/worth [hand]`, plus live dynamic market pricing.
- **Auction House & Buy Orders:** Complete `/ah` and `/orders` (with dedicated **My Orders** progress view and escrow refunds).
- **Physical Shop Chests:** Admin-created world shop chests (`/shopchest create|delete|list`) with full stack-splitting delivery.
- **Amethyst Tools:** Drill (3×3 pickaxe), Tree Chopper, Sell Axe, 3×3 Shovel, Water-Draining Bucket, and 4× Shard Booster with **non-bobbing live ActionBar/PacketEvents countdown timers**.
- **Teams & Homes:** `/team` with live search, permissions, PvP toggle, and smart Home/SetHome banner; `/home` with custom rename and admin `/homes` viewer.
- **Navigation & Regions:** `/rtp`, `/portal`, `/setrtpzone`, `/setnohome`, `/warp`, `/spawn`, `/afk`, Selection Wand (`/economycore wand`), and Auto-AFK mover.
- **PvP & Combat:** Configurable End Crystal & Respawn Anchor damage multipliers, Anti-Stasis Chamber, fast crystals, combat tagging, bounties (`/bounty`), and `/killhistory`.
- **Utilities & QoL:** 6-row persistent EnderChest (`/enderchestsee` online & offline), `/billford`, `/keyall`, `/store`, `/nightvision`, `/phantom`, `/language`, `/help`, ClearLag, and animated Scoreboard with hidden red sidebar numbers.

---

## Key Commands Reference

| Command | Aliases | Permission | Description |
|---|---|---|---|
| `/balance [player]` | `bal`, `money` | — | Check balance |
| `/pay <player> <amount>` | — | — | Send money (offline supported) |
| `/baltop` | `balancetop` | — | Money leaderboard |
| `/shards [player]` | — | — | Check shard balance |
| `/sell` | — | — | Open sell GUI (supports shulkers) |
| `/sellmulti` | `multi` | — | View 9-category 20-level multipliers |
| `/sellhistory` | — | — | View personal sell history |
| `/worth [hand]` | `price`, `prices` | — | Browse item prices & dynamic decay |
| `/shop` | — | — | Open categorized shop & Shard Shop |
| `/store` | — | — | Display store link |
| `/ah` | `auction`, `auctionhouse` | — | Open Auction House |
| `/orders` | `order`, `buyorders` | — | Open Buy Orders & My Orders |
| `/bounty [player] [amount]` | — | — | Place or browse player bounties |
| `/team` | `teams`, `clan` | — | Open Team GUI |
| `/home` / `/sethome` / `/delhome` | — | — | Manage homes (with custom rename) |
| `/rtp` / `/spawn` / `/afk` / `/warp` | — | — | Navigation & teleportation |
| `/billford` | — | — | Open rotating Billford trader |
| `/language` | `lang` | — | Per-player 8-language picker |
| `/nightvision` / `/phantom` | `nv` | LuckPerms | Permission-gated player toggles |
| `/enderchestsee <player>` | `ecsee` | `economycore.admin` | View/edit 6-row EnderChest (online/offline) |
| `/shopchest <create\|delete\|list>` | — | `economycore.admin` | Manage physical shop chests |
| `/portal` / `/setrtpzone` / `/setnohome` | — | `economycore.admin` | Manage cuboid regions & RTP portals |
| `/economy` / `/profilemanager` / `/teammanager` / `/bountymanager` | `eco`, `pm`, `tm`, `bm` | `economycore.admin` | Admin management suite |
| `/economycore <subcommand>` | `ec` | `economycore.admin` | `reload`, `wand`, `amethyst`, `givespawner`, `setworth`, `nextbillford`, `keyall`, `clearlag`, `wipe`, `transactions`, `kds`, `crystalDamage`, `anchorDamage`, `saveProfiles`, `saveTeams`, `setSpawnLocation`, `setAfkLocation`, `spawnnpc billford` |

---

## PlaceholderAPI Placeholders

- `%economy_nicestMoney%` / `%economy_money%` / `%economy_money_short%`
- `%economy_shards%` / `%economy_shards_formatted%`
- `%economy_kills%` / `%economy_deaths%` / `%economy_kd%` / `%economy_killstreak%` / `%economy_highest_killstreak%`
- `%economy_playtime%` / `%economy_blocks_placed%` / `%economy_blocks_broken%` / `%economy_mobs_killed%`
- `%economy_team%` / `%economy_team_members%`
- `%economy_bounty%` / `%economy_bounty_raw%`
- `%economy_in_combat%` / `%economy_chat_color%`
- `%economy_lb_<stat>_<pos>_name%` & `%economy_lb_<stat>_<pos>_value%` (supports both `camelCase` and `snake_case`)

---

## Database & Cross-Server Support

Configure storage in `database.yml`:
- **SQLite** (default, zero-setup, HikariCP pooled with **WAL mode** enabled)
- **MariaDB** (first-class production backend via native `org.mariadb.jdbc.Driver` + HikariCP prepared-statement caching)
- **MySQL** (HikariCP pooled with prepared-statement caching)
- **MongoDB** (sync driver)
- **Redis Pub/Sub** (optional cross-server sync via `REDIS.ENABLED: true`)

---

## Build, Test & Installation

### Requirements
- **Java 17+**
- **Maven 3.9+** (only needed to build from source)
- **Soft Dependencies (recommended):** `Vault`, `LuckPerms`, `PlaceholderAPI`, `PacketEvents`, `ViaVersion`

### Build & Run Automated Tests
```bash
mvn clean test package
```
Outputs the shaded, production-ready plugin JAR at:
```text
target/EconomyCore-1.0.0.jar
```
Latest verified release audit:
- **68 Java source files** compiled cleanly with Java 17
- **Zero direct `InventoryView.getTopInventory()` / `org.bukkit.Sound` / `net.md_5.bungee` / Paper-only bytecode references**
- **Anti-dupe hardened** across `/sell`, Amethyst Sell Axe, Billford, Auction House, Buy Orders, and canonical-lock Economy transfers
- **Full Folia thread safety** across `ShardAfkManager`, `ClearLagManager`, `TeleportManager`, `EnderChestManager`, and `ScoreboardTabManager`
- **Automated stress & security audit (`30/30` JUnit 5 tests passing, `0 Failures, 0 Errors`)** + **100-bot live Paper test (`20.0 TPS`, `0` errors)**

### Installation
1. Drop `EconomyCore-1.0.0.jar` into your server's `plugins/` folder.
2. Start the server once to auto-generate all 21 configuration & language files.
3. Configure `database.yml`, `config.yml`, `shop.yml`, `worth.yml`, and `scoreboard.yml` as desired.
4. Run `/economycore reload` (or restart) to apply changes.

---

<div align="center">

Made with ❤️ by **Parham Al** · Licensed under the [MIT License](LICENSE)

</div>
