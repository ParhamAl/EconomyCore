# Changelog

All notable changes to **EconomyCore** are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

---

## [1.1.1] - 2026-12-31

### Added
- Official `<licenses>` metadata (`GNU Affero General Public License v3.0`) in `pom.xml`.

### Changed
- Switched project license from MIT to **GNU Affero General Public License v3.0 (`AGPL-3.0`)** across `LICENSE`, `README.md`, and `README_FA.md`.
- Bumped release version from `1.1.0` to **`1.1.1`** (`EconomyCore-1.1.1.jar`).

### Removed
- Removed previous MIT License text and MIT badge references.

---

## [1.1.0] - 2026-12-31

### Added
- **Folia-Native Packet Scoreboard & Tablist Backend** (`PacketEventsScoreboardBackend`) — renders Scoreboard sidebar (with hidden red numbers via `ScoreFormat.blankScore()`) and Tablist Header/Footer natively via PacketEvents on **Folia 1.20–26.x**.
- **Adventure `Component` Scoreboard & Tablist Rendering** — reflection-based Paper/Purpur/Folia `Component` objective title, team prefix, and tablist header/footer support for unlimited hex gradients without `ClassCastException` or `NoClassDefFoundError` on pure CraftBukkit/Spigot.
- **Safe Legacy Fallback Helpers** (`CompatUtil.safeLegacyTitle` & `CompatUtil.splitLegacyPrefixSuffix`) — collapses per-letter hex gradients safely within Bukkit's 128-character title limit and splits long team lines cleanly across 64/64 prefix-suffix bounds without slicing `§x` color codes.
- **Automated Scoreboard & Tablist Tests** (`ScoreboardTabSafetyTest`) — test suite expanded from `30/30` to **`33/33` passing JUnit 5 tests**.
- **Real In-Game GUI Showcase Gallery** — added 7 normalized, real Minecraft in-game screenshots (`gui_shop.png`, `gui_shard_shop.png`, `gui_confirm.png`, `gui_auction.png`, `gui_orders.png`, `gui_team.png`, `gui_clearlag.png`) to both `README.md` and `README_FA.md`.
- **Official Release Changelog** (`CHANGELOG.md`) for structured semantic versioning going forward.

### Fixed
- **Critical Scoreboard Failure on Paper/Spigot/Bukkit:** Fixed an issue where the 170-character hex-gradient `EconomySMP` objective title exceeded Bukkit's 128-character legacy limit and silently failed to render the sidebar scoreboard.
- **Missing Scoreboard & Tablist on Folia:** Delegated scoreboard & tablist packets to PacketEvents on Folia where Bukkit scoreboard mutations are unsupported.
- **Folia Thread-Safety on Join:** Updated `PlayerLifecycleListener#onJoin` to schedule tablist updates per-player on each player's EntityScheduler, plus added a 20-tick delayed refresh so late-initializing hooks (LuckPerms, PacketEvents) always display immediately.
- **First-Tick Tablist Delay:** Fixed `tabTickCounter++ % 5 == 0` so the Tablist renders on the very first tick instead of waiting 5 seconds.
- **Silent Exception Swallowing:** Added one-time warning logging in `ScoreboardTabManager` so future rendering errors are never hidden silently.

### Changed
- Bumped version from `1.0.0` to **`1.1.0`** (`EconomyCore-1.1.0.jar`).
- Updated all links and badges in `README.md` and `README_FA.md` to **`ParhamAl/EconomyCore`**, `v1.1.0`, `33/33` tests, and `69` Java source files.
- Switched GitHub Actions CI workflow (`.github/workflows/ci.yml`) to manual `workflow_dispatch` to prevent stuck `pending` status dots on pushes.
- Upgraded Hero Banner to `assets/economycore-banner.jpg` (`EconomyCore — Recommended for DonutSMP-Style Servers`) and polished header badges into symmetrical `for-the-badge` rows.

### Removed
- Removed temporary placeholder/generated GUI mockups and replaced them with **100% real in-game Minecraft screenshots**.
- Removed the redundant Contributors table from the bottom of `README.md` and `README_FA.md` (contributors are tracked directly in GitHub's native sidebar).

---

## [1.0.0] - 2026-12-30

### Added
- Initial universal, open-source (**MIT**), DRM-free release of **EconomyCore**.
- Full support for **CraftBukkit, Bukkit, Spigot, Paper, Purpur, Pufferfish, Folia, and Canvas** (MC **1.16.5 – 1.21.11+ / 26.x**, Java 17+).
- **62 configurable commands** with LuckPerms-compatible permissions (`economy.admin`, `economy.command.*`).
- Clean 27-slot `/shop` & 2-page Shard Shop (9 Spawners + 6 timed Amethyst Tools), stay-open Confirm Purchase menu, `/sell`, `/sellmulti`, `/sellhistory`, `/worth`, `/ah`, `/orders` (with My Orders & escrow), `/team`, `/bounty`, `/tpa`/`/tpahere`/`/tpauto`, `/billford`, 6-row persistent EnderChest, Physical Shop Chests, and ClearLag.
- First-class **MariaDB**, **MySQL**, **SQLite (WAL mode)**, **MongoDB**, and optional **Redis Pub/Sub**.
- **8 built-in languages** (`en`, `fa`, `ru`, `zh`, `es`, `de`, `tr`, `ar`) with `/language` GUI picker.
- Initial `30/30` JUnit 5 test suite + live 100-fake-player Paper 1.20.4 stress audit (`20.0 TPS`, `0` errors).
