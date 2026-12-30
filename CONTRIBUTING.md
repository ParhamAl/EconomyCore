# Contributing to EconomyCore

Thank you for your interest in contributing to **EconomyCore**! Every bug report, suggestion, translation improvement, and pull request helps make this open-source EconomySMP core better for everyone.

---

## Prerequisites

- **Java 17+** (Temurin recommended)
- **Maven 3.9+**
- **Git**

## Getting Started

1. **Fork** the repository on GitHub.
2. **Clone** your fork:
   ```bash
   git clone https://github.com/<your-username>/EconomyCore.git
   cd EconomyCore
   ```
3. **Create a feature branch**:
   ```bash
   git checkout -b feat/my-improvement
   ```
4. **Make your changes** and verify everything builds and passes all tests:
   ```bash
   mvn clean test package
   ```
   Confirm all **30/30 JUnit 5 tests** pass (`0 Failures, 0 Errors`) and `target/EconomyCore-1.0.0.jar` compiles cleanly.
5. **Commit and push** your branch:
   ```bash
   git commit -m "feat: describe your change"
   git push origin feat/my-improvement
   ```
6. **Open a Pull Request** against `main`.

---

## Engineering & Compatibility Standards

Please follow these rules so EconomyCore stays universal, fast, and dupe-free:

- **Folia Thread Safety:** Always schedule tasks through `TaskScheduler` (`runGlobal`, `runRegion`, `runEntity`, `runAsync`). Never assume the main Bukkit thread exists.
- **Cross-Version Safety (`1.16.5 – 1.21.11+ / 26.x`):**
  - Never use `InventoryView.getTitle()` — use holder-based `EconomyGui`.
  - Never hardcode `org.bukkit.Sound` enum constants — use namespaced keys via `SoundManager`.
  - Never add direct `net.md_5.bungee.*` imports (breaks pure CraftBukkit/Bukkit).
  - Resolve version-sensitive APIs (particles, enchantments, potions, `InventoryView.getTopInventory()`) through `CompatUtil`.
- **Anti-Dupe & Atomic Economy:** Guard inventory sell/claim actions with atomic flags or locks and keep currency transfers deadlock-free with canonical UUID lock ordering.
- **Multi-Language Support:** When adding player-facing messages, update `src/main/resources/languages/en.yml` first (and keep keys synchronized across other locales when possible).
- **Zero DRM / Zero Backdoors:** EconomyCore is permanently open-source and DRM-free.

---

## Pull Request Checklist

- [ ] `mvn clean test package` passes with zero errors or test failures.
- [ ] No hardcoded server-specific paths, credentials, or debug artifacts committed.
- [ ] Changes remain compatible with Paper, Folia, Spigot, and Bukkit.
- [ ] Documentation (`README.md` / `README_FA.md`) updated if commands, permissions, or configs changed.
