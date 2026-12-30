package com.economycore.manager;

import com.economycore.compat.ColorUtil;
import com.economycore.compat.TaskScheduler;
import com.economycore.config.ConfigManager;
import com.economycore.config.LanguageManager;
import com.economycore.config.SoundManager;
import com.economycore.model.CuboidArea;
import com.economycore.model.PlayerProfile;
import com.economycore.model.WarpData;
import com.economycore.storage.StorageProvider;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

public final class TeleportManager {

    private final ConfigManager configManager;
    private final StorageProvider storage;
    private final CuboidManager cuboidManager;
    private final ProfileManager profileManager;
    private final LanguageManager languageManager;
    private final SoundManager soundManager;
    private final TaskScheduler scheduler;

    private final Map<String, WarpData> warps = new ConcurrentHashMap<>();
    // targetUuid -> TpaRequest
    private final Map<UUID, Map<UUID, TpaRequest>> tpaRequests = new ConcurrentHashMap<>();
    // playerUuid -> active warmup task
    private final Map<UUID, WarmupState> pendingWarmups = new ConcurrentHashMap<>();
    // playerUuid -> worldName -> expireMs
    private final Map<UUID, Map<String, Long>> rtpCooldowns = new ConcurrentHashMap<>();
    private final AtomicInteger activeRtps = new AtomicInteger(0);
    private volatile int rtpZoneCountdown = 30;
    private CombatManager combatManager;

    public TeleportManager(ConfigManager configManager, StorageProvider storage, CuboidManager cuboidManager,
                           ProfileManager profileManager, LanguageManager languageManager,
                           SoundManager soundManager, TaskScheduler scheduler) {
        this.configManager = configManager;
        this.storage = storage;
        this.cuboidManager = cuboidManager;
        this.profileManager = profileManager;
        this.languageManager = languageManager;
        this.soundManager = soundManager;
        this.scheduler = scheduler;
    }

    public void setCombatManager(CombatManager combatManager) {
        this.combatManager = combatManager;
    }

    public boolean isWarmingUp(UUID uuid) {
        return pendingWarmups.containsKey(uuid);
    }

    public void startTpAutoActionBarTask() {
        scheduler.runGlobalTimer(() -> {
            for (Player p : Bukkit.getOnlinePlayers()) {
                scheduler.runEntity(p, () -> {
                    if (!p.isOnline()) return;
                    PlayerProfile prof = profileManager.getProfile(p);
                    if (prof == null || !prof.getSetting("TP_AUTO")) return;
                    if (isWarmingUp(p.getUniqueId())) return;
                    if (combatManager != null && combatManager.isInCombat(p.getUniqueId())) return;
                    ColorUtil.sendActionBar(p, languageManager.get(p, "TPAUTO.ACTIONBAR"));
                });
            }
        }, 20L, 20L);
    }

    public void load() {
        warps.clear();
        for (WarpData w : storage.loadAllWarps()) {
            warps.put(w.name().toLowerCase(Locale.ROOT), w);
        }
    }

    public void startRtpZoneTask() {
        rtpZoneCountdown = Math.max(5, configManager.config().getInt("RTP-ZONE.INTERVAL-SECONDS", 30));
        scheduler.runGlobalTimer(() -> {
            List<CuboidArea> zones = cuboidManager.getByType(CuboidArea.AreaType.RTP_ZONE);
            if (zones.isEmpty()) return;
            rtpZoneCountdown--;
            String title = ColorUtil.colorize(configManager.config().getString("RTP-ZONE.TITLE", "&c&lʀᴛᴘ ᴢᴏɴᴇ"));
            String subTpl = configManager.config().getString("RTP-ZONE.SUB-TITLE", "&fTeleporting in %countdown%");

            if (rtpZoneCountdown <= 0) {
                rtpZoneCountdown = Math.max(5, configManager.config().getInt("RTP-ZONE.INTERVAL-SECONDS", 30));
                for (Player p : Bukkit.getOnlinePlayers()) {
                    scheduler.runEntity(p, () -> {
                        if (!p.isOnline()) return;
                        CuboidArea zone = cuboidManager.findAreaAt(p.getLocation(), CuboidArea.AreaType.RTP_ZONE);
                        if (zone != null) {
                            World target = Bukkit.getWorld(zone.getTargetWorld());
                            if (target != null) {
                                randomTeleport(p, target, true);
                            }
                        }
                    });
                }
            } else if (rtpZoneCountdown <= 10 || rtpZoneCountdown % 5 == 0) {
                for (Player p : Bukkit.getOnlinePlayers()) {
                    final int cd = rtpZoneCountdown;
                    scheduler.runEntity(p, () -> {
                        if (!p.isOnline()) return;
                        if (cuboidManager.isInType(p.getLocation(), CuboidArea.AreaType.RTP_ZONE)) {
                            String sub = ColorUtil.colorize(subTpl.replace("%countdown%", String.valueOf(cd)));
                            p.sendTitle(title, sub, 0, 25, 5);
                        }
                    });
                }
            }
        }, 20L, 20L);
    }

    public int getRtpZoneCountdown() {
        return rtpZoneCountdown;
    }

    public void setWarp(String name, Location loc) {
        WarpData wd = new WarpData(name, loc.clone());
        warps.put(name.toLowerCase(Locale.ROOT), wd);
        scheduler.runAsync(() -> storage.saveWarp(wd));
    }

    public boolean deleteWarp(String name) {
        WarpData removed = warps.remove(name.toLowerCase(Locale.ROOT));
        if (removed != null) {
            scheduler.runAsync(() -> storage.deleteWarp(removed.name()));
            return true;
        }
        return false;
    }

    public WarpData getWarp(String name) {
        return name == null ? null : warps.get(name.toLowerCase(Locale.ROOT));
    }

    public Collection<WarpData> getWarps() {
        return warps.values();
    }

    public Location getPrimarySpawn() {
        List<CuboidArea> spawns = cuboidManager.getByType(CuboidArea.AreaType.SPAWN);
        if (!spawns.isEmpty() && spawns.get(0).getTeleportPoint() != null) {
            return spawns.get(0).getTeleportPoint();
        }
        World w = Bukkit.getWorld(configManager.config().getString("SPAWN.WORLD", "world"));
        if (w == null && !Bukkit.getWorlds().isEmpty()) {
            w = Bukkit.getWorlds().get(0);
        }
        return w != null ? w.getSpawnLocation() : null;
    }

    public void teleportWithWarmup(Player player, Location target, boolean bypassWarmup) {
        if (target == null || target.getWorld() == null) return;
        int seconds = bypassWarmup || player.hasPermission("economy.teleport.instant")
                ? 0
                : Math.max(0, configManager.config().getInt("TELEPORT.WARMUP-SECONDS", 5));
        startWarmup(player, () -> target, null, seconds);
    }

    public void teleportToPlayerWithWarmup(Player mover, Player destinationPlayer) {
        if (mover == null || destinationPlayer == null) return;
        int seconds = mover.hasPermission("economy.teleport.instant")
                ? 0
                : Math.max(0, configManager.config().getInt("TELEPORT.TPA-WARMUP-SECONDS",
                configManager.config().getInt("TELEPORT.WARMUP-SECONDS", 5)));
        UUID destUuid = destinationPlayer.getUniqueId();
        startWarmup(mover, () -> {
            Player live = Bukkit.getPlayer(destUuid);
            return (live != null && live.isOnline() && !live.isDead()) ? live.getLocation() : null;
        }, destUuid, seconds);
    }

    private void startWarmup(Player player, Supplier<Location> targetSupplier, UUID targetPlayerUuid, int seconds) {
        cancelWarmup(player.getUniqueId());
        if (seconds <= 0) {
            Location dest = targetSupplier.get();
            if (dest == null || dest.getWorld() == null) {
                soundManager.play(player, "COMMANDS.ERROR");
                languageManager.send(player, "TPA.TARGET-OFFLINE");
                return;
            }
            scheduler.teleportSafe(player, dest).thenAccept(ok -> {
                if (ok) {
                    soundManager.play(player, "TELEPORT.SUCCESS");
                    soundManager.play(player, "TELEPORT.ARRIVE-CHIME");
                    String msg = languageManager.get(player, "TELEPORT.SUCCESS");
                    player.sendMessage(msg);
                    ColorUtil.sendActionBar(player, msg);
                }
            });
            return;
        }

        Location startLoc = player.getLocation().clone();
        WarmupState state = new WarmupState(startLoc, targetSupplier, targetPlayerUuid, seconds);
        pendingWarmups.put(player.getUniqueId(), state);
        tickWarmup(player, state);
    }

    private void tickWarmup(Player player, WarmupState state) {
        if (pendingWarmups.get(player.getUniqueId()) != state) return;
        if (!player.isOnline() || player.isDead()) {
            pendingWarmups.remove(player.getUniqueId());
            return;
        }
        if (combatManager != null && combatManager.isInCombat(player.getUniqueId())) {
            pendingWarmups.remove(player.getUniqueId());
            soundManager.play(player, "TELEPORT.CANCELLED");
            player.sendMessage(ColorUtil.colorize(configManager.config().getString("COMBAT-MANAGER.BLOCK-MESSAGE",
                    "&cYou can't use this command in your current status.")));
            return;
        }
        if (state.targetPlayerUuid != null) {
            Player liveTarget = Bukkit.getPlayer(state.targetPlayerUuid);
            if (liveTarget == null || !liveTarget.isOnline() || liveTarget.isDead()) {
                pendingWarmups.remove(player.getUniqueId());
                soundManager.play(player, "TELEPORT.CANCELLED");
                languageManager.send(player, "TPA.TARGET-OFFLINE");
                return;
            }
        }
        Location cur = player.getLocation();
        if (cur.getWorld() != state.startLoc.getWorld() || cur.distanceSquared(state.startLoc) > 0.25) {
            pendingWarmups.remove(player.getUniqueId());
            soundManager.play(player, "TELEPORT.CANCELLED");
            languageManager.send(player, "TELEPORT.CANCELED");
            return;
        }
        if (state.remaining <= 0) {
            pendingWarmups.remove(player.getUniqueId());
            Location dest = state.targetSupplier.get();
            if (dest == null || dest.getWorld() == null) {
                soundManager.play(player, "TELEPORT.CANCELLED");
                languageManager.send(player, "TPA.TARGET-OFFLINE");
                return;
            }
            scheduler.teleportSafe(player, dest).thenAccept(ok -> {
                if (ok) {
                    soundManager.play(player, "TELEPORT.SUCCESS");
                    soundManager.play(player, "TELEPORT.ARRIVE-CHIME");
                    String msg = languageManager.get(player, "TELEPORT.SUCCESS");
                    player.sendMessage(msg);
                    ColorUtil.sendActionBar(player, msg);
                }
            });
            return;
        }
        if (state.subTick == 0) {
            soundManager.play(player, "TELEPORT.COUNTDOWN");
            String msg = languageManager.get(player, "TELEPORT.COUNTDOWN", "seconds", state.remaining);
            if (configManager.config().getBoolean("TELEPORT.COUNTDOWN-MESSAGE", true)) {
                player.sendMessage(msg);
            }
            if (configManager.config().getBoolean("TELEPORT.COUNTDOWN-ACTIONBAR", true)) {
                ColorUtil.sendActionBar(player, msg);
            }
        }
        state.subTick++;
        if (state.subTick >= 4) {
            state.subTick = 0;
            state.remaining--;
        }
        scheduler.runEntityLater(player, () -> tickWarmup(player, state), 5L);
    }

    public void cancelWarmup(UUID uuid) {
        pendingWarmups.remove(uuid);
    }

    private void pruneExpired(Map<UUID, TpaRequest> inbox) {
        if (inbox == null) return;
        long now = System.currentTimeMillis();
        inbox.entrySet().removeIf(e -> e.getValue().expiresAt <= now);
    }

    // --- TPA ---
    public void sendTpaRequest(Player sender, Player target, boolean here) {
        if (sender.getUniqueId().equals(target.getUniqueId())) {
            soundManager.play(sender, "COMMANDS.ERROR");
            languageManager.send(sender, "TPA.CANNOT-INVITE-YOURSELF");
            return;
        }
        if (combatManager != null && combatManager.isInCombat(sender.getUniqueId())) {
            soundManager.play(sender, "COMMANDS.ERROR");
            sender.sendMessage(ColorUtil.colorize(configManager.config().getString("COMBAT-MANAGER.BLOCK-MESSAGE",
                    "&cYou can't use this command in your current status.")));
            return;
        }
        PlayerProfile targetProf = profileManager.getProfile(target);
        String toggleKey = here ? "TPA_HERE_REQUESTS" : "TPA_REQUESTS";
        if (!targetProf.getSetting(toggleKey)) {
            soundManager.play(sender, "COMMANDS.ERROR");
            languageManager.send(sender, "TPA.NOT-ACCEPTING-REQUESTS");
            return;
        }
        Map<UUID, TpaRequest> inbox = tpaRequests.computeIfAbsent(target.getUniqueId(), k -> new ConcurrentHashMap<>());
        pruneExpired(inbox);
        if (inbox.containsKey(sender.getUniqueId())) {
            soundManager.play(sender, "COMMANDS.ERROR");
            languageManager.send(sender, "TPA.ALREADY-SENT", "player", target.getName());
            return;
        }

        if (targetProf.getSetting("TP_AUTO")) {
            if (here && combatManager != null && combatManager.isInCombat(target.getUniqueId())) {
                soundManager.play(sender, "COMMANDS.ERROR");
                sender.sendMessage(ColorUtil.colorize(configManager.config().getString("COMBAT-MANAGER.BLOCK-MESSAGE",
                        "&cYou can't use this command in your current status.")));
                return;
            }
            soundManager.play(sender, "TPA.REQUEST-SENT");
            soundManager.play(sender, "TPA.REQUEST-SENT-EXTRA");
            soundManager.play(target, "TPA.CONFIRM");
            languageManager.send(sender, here ? "TPA.INVITE-HERE-SENT" : "TPA.INVITE-SENT", "player", target.getName());
            languageManager.send(target, here ? "TPA.ACCEPTED-HERE" : "TPA.ACCEPTED", "player", sender.getName());
            if (here) teleportToPlayerWithWarmup(target, sender);
            else teleportToPlayerWithWarmup(sender, target);
            return;
        }

        long now = System.currentTimeMillis();
        inbox.put(sender.getUniqueId(), new TpaRequest(sender.getUniqueId(), sender.getName(), here, now, now + 60_000L));
        soundManager.play(sender, "TPA.REQUEST-SENT");
        soundManager.play(sender, "TPA.REQUEST-SENT-EXTRA");
        soundManager.play(target, "TPA.REQUEST-RECEIVED");
        languageManager.send(sender, here ? "TPA.INVITE-HERE-SENT" : "TPA.INVITE-SENT", "player", target.getName());
        ColorUtil.sendClickableHoverMessage(target,
                languageManager.get(target, here ? "TPA.REQUEST-HERE-RECEIVED" : "TPA.REQUEST-RECEIVED", "player", sender.getName()),
                languageManager.get(target, "TPA.CLICK-ACCEPT-HOVER", "player", sender.getName()),
                "/tpaccept " + sender.getName());
    }

    public TpaRequest getRequest(UUID targetUuid, UUID senderUuid) {
        Map<UUID, TpaRequest> inbox = tpaRequests.get(targetUuid);
        if (inbox == null || inbox.isEmpty()) return null;
        pruneExpired(inbox);
        if (senderUuid != null) {
            return inbox.get(senderUuid);
        }
        return inbox.values().stream()
                .max(Comparator.comparingLong(TpaRequest::createdAt))
                .orElse(null);
    }

    public TpaRequest getRequestBySenderName(UUID targetUuid, String senderName) {
        if (senderName == null || senderName.isBlank()) return null;
        Map<UUID, TpaRequest> inbox = tpaRequests.get(targetUuid);
        if (inbox == null || inbox.isEmpty()) return null;
        pruneExpired(inbox);
        for (TpaRequest r : inbox.values()) {
            if (r.senderName().equalsIgnoreCase(senderName)) {
                return r;
            }
        }
        return null;
    }

    public List<String> getPendingSenders(UUID targetUuid) {
        Map<UUID, TpaRequest> inbox = tpaRequests.get(targetUuid);
        if (inbox == null || inbox.isEmpty()) return List.of();
        pruneExpired(inbox);
        List<String> out = new ArrayList<>();
        for (TpaRequest r : inbox.values()) {
            out.add(r.senderName());
        }
        return out;
    }

    public List<String> getSentTargets(UUID senderUuid) {
        List<String> out = new ArrayList<>();
        long now = System.currentTimeMillis();
        for (Map.Entry<UUID, Map<UUID, TpaRequest>> entry : tpaRequests.entrySet()) {
            Map<UUID, TpaRequest> inbox = entry.getValue();
            TpaRequest r = inbox.get(senderUuid);
            if (r != null && r.expiresAt > now) {
                Player target = Bukkit.getPlayer(entry.getKey());
                if (target != null && target.isOnline()) {
                    out.add(target.getName());
                }
            }
        }
        return out;
    }

    public TpaRequest consumeRequest(UUID targetUuid, UUID senderUuid) {
        Map<UUID, TpaRequest> inbox = tpaRequests.get(targetUuid);
        if (inbox == null) return null;
        TpaRequest removed = inbox.remove(senderUuid);
        if (removed != null && removed.expiresAt <= System.currentTimeMillis()) {
            return null;
        }
        return removed;
    }

    public void acceptRequest(Player target, TpaRequest req) {
        if (req == null) return;
        TpaRequest active = consumeRequest(target.getUniqueId(), req.senderUuid);
        if (active == null) {
            soundManager.play(target, "TPA.NO-REQUEST");
            languageManager.send(target, "TPA.NO-REQUEST", "player", req.senderName);
            return;
        }
        Player sender = Bukkit.getPlayer(active.senderUuid);
        if (sender == null || !sender.isOnline()) {
            soundManager.play(target, "COMMANDS.ERROR");
            languageManager.send(target, "COMMANDS.NO-PLAYERS-FOUND");
            return;
        }
        Player mover = active.here ? target : sender;
        if (combatManager != null && combatManager.isInCombat(mover.getUniqueId())) {
            String blockedMsg = ColorUtil.colorize(configManager.config().getString("COMBAT-MANAGER.BLOCK-MESSAGE",
                    "&cYou can't use this command in your current status."));
            soundManager.play(target, "COMMANDS.ERROR");
            target.sendMessage(blockedMsg);
            if (!mover.equals(target)) {
                soundManager.play(mover, "COMMANDS.ERROR");
                mover.sendMessage(blockedMsg);
            }
            return;
        }
        soundManager.play(target, "TPA.CONFIRM");
        soundManager.play(sender, "TPA.CONFIRM");
        languageManager.send(target, active.here ? "TPA.ACCEPTED-HERE" : "TPA.ACCEPTED", "player", sender.getName());
        languageManager.send(sender, active.here ? "TPA.YOUR-REQUEST-HERE-ACCEPTED" : "TPA.YOUR-REQUEST-ACCEPTED", "player", target.getName());
        if (active.here) {
            teleportToPlayerWithWarmup(target, sender);
        } else {
            teleportToPlayerWithWarmup(sender, target);
        }
    }

    public boolean denyRequest(Player target, TpaRequest req) {
        if (req == null) return false;
        TpaRequest active = consumeRequest(target.getUniqueId(), req.senderUuid);
        if (active == null) {
            soundManager.play(target, "TPA.NO-REQUEST");
            languageManager.send(target, "TPA.NO-REQUEST", "player", req.senderName);
            return false;
        }
        soundManager.play(target, "TELEPORT.CANCELLED");
        languageManager.send(target, "TPA.DENIED", "player", active.senderName);
        Player sender = Bukkit.getPlayer(active.senderUuid);
        if (sender != null && sender.isOnline()) {
            soundManager.play(sender, "TELEPORT.CANCELLED");
            languageManager.send(sender, "TPA.YOUR-REQUEST-DENIED", "player", target.getName());
        }
        return true;
    }

    public int cancelSentRequest(Player sender, String targetNameOrNull) {
        int removed = 0;
        long now = System.currentTimeMillis();
        if (targetNameOrNull != null && !targetNameOrNull.isBlank()) {
            Player specific = Bukkit.getPlayerExact(targetNameOrNull);
            if (specific != null) {
                Map<UUID, TpaRequest> inbox = tpaRequests.get(specific.getUniqueId());
                if (inbox != null) {
                    TpaRequest r = inbox.remove(sender.getUniqueId());
                    if (r != null && r.expiresAt > now) {
                        removed = 1;
                        languageManager.send(specific, "TPA.REQUEST-CANCELLED-TARGET", "player", sender.getName());
                    }
                }
            }
            return removed;
        }
        for (Map.Entry<UUID, Map<UUID, TpaRequest>> entry : tpaRequests.entrySet()) {
            TpaRequest r = entry.getValue().remove(sender.getUniqueId());
            if (r != null && r.expiresAt > now) {
                removed++;
                Player target = Bukkit.getPlayer(entry.getKey());
                if (target != null && target.isOnline()) {
                    languageManager.send(target, "TPA.REQUEST-CANCELLED-TARGET", "player", sender.getName());
                }
            }
        }
        return removed;
    }

    public void clearPlayerRequests(UUID playerUuid) {
        tpaRequests.remove(playerUuid);
        for (Map<UUID, TpaRequest> inbox : tpaRequests.values()) {
            inbox.remove(playerUuid);
        }
    }

    // --- RTP ---
    public long getRtpCooldownSeconds(Player player, World world) {
        String wKey = world.getName().toUpperCase(Locale.ROOT);
        int cd = configManager.rtp().getInt("WORLDS." + wKey + ".COOLDOWN", configManager.rtp().getInt("DEFAULT-COOLDOWN", 60));
        for (int i = 0; i <= 300; i += 5) {
            if (player.hasPermission("economy.rtp.cooldown." + world.getName() + "." + i)) {
                cd = Math.min(cd, i);
                break;
            }
        }
        return cd;
    }

    public long getRemainingRtpCooldownSeconds(Player player, World world) {
        if (player == null || world == null || player.hasPermission("economy.rtp.bypass")) {
            return 0L;
        }
        Map<String, Long> map = rtpCooldowns.get(player.getUniqueId());
        if (map == null) return 0L;
        long exp = map.getOrDefault(world.getName(), 0L);
        long remMs = exp - System.currentTimeMillis();
        return remMs > 0 ? (long) Math.ceil(remMs / 1000.0) : 0L;
    }

    public void randomTeleport(Player player, World world, boolean bypassCooldown) {
        if (world == null) return;
        List<String> denied = configManager.rtp().getStringList("DENIED-WORLDS");
        if (denied.stream().anyMatch(d -> d.equalsIgnoreCase(world.getName()))) {
            soundManager.play(player, "COMMANDS.ERROR");
            languageManager.send(player, "RTP.WORLD-DENIED");
            return;
        }
        if (!bypassCooldown && !player.hasPermission("economy.rtp.bypass")) {
            long rem = getRemainingRtpCooldownSeconds(player, world);
            if (rem > 0) {
                soundManager.play(player, "COMMANDS.ERROR");
                languageManager.send(player, "RTP.COOLDOWN", "seconds", rem);
                return;
            }
        }
        int cap = configManager.rtp().getInt("PLAYERS-IN-RTP", 3);
        if (activeRtps.get() >= cap && !bypassCooldown) {
            soundManager.play(player, "COMMANDS.ERROR");
            languageManager.send(player, "RTP.QUEUE-FULL");
            return;
        }

        int warmupSeconds = bypassCooldown || player.hasPermission("economy.teleport.instant")
                ? 0
                : Math.max(0, configManager.rtp().getInt("WARMUP-SECONDS", 3));
        if (warmupSeconds <= 0) {
            beginAsyncRtp(player, world, bypassCooldown);
            return;
        }

        cancelWarmup(player.getUniqueId());
        Location startLoc = player.getLocation().clone();
        WarmupState state = new WarmupState(startLoc, () -> startLoc, null, warmupSeconds);
        pendingWarmups.put(player.getUniqueId(), state);
        tickRtpWarmup(player, world, state, bypassCooldown);
    }

    private void tickRtpWarmup(Player player, World world, WarmupState state, boolean bypassCooldown) {
        if (pendingWarmups.get(player.getUniqueId()) != state) return;
        if (!player.isOnline()) {
            pendingWarmups.remove(player.getUniqueId());
            return;
        }
        Location cur = player.getLocation();
        if (cur.getWorld() != state.startLoc.getWorld() || cur.distanceSquared(state.startLoc) > 1.2) {
            pendingWarmups.remove(player.getUniqueId());
            soundManager.play(player, "TELEPORT.CANCELLED");
            languageManager.send(player, "TELEPORT.CANCELED");
            return;
        }
        if (state.remaining <= 0) {
            pendingWarmups.remove(player.getUniqueId());
            beginAsyncRtp(player, world, bypassCooldown);
            return;
        }
        soundManager.play(player, "TELEPORT.COUNTDOWN");
        String msg = languageManager.get(player, "RTP.WARMUP", "seconds", state.remaining);
        ColorUtil.sendActionBar(player, msg);
        player.sendMessage(msg);
        state.remaining--;
        scheduler.runEntityLater(player, () -> tickRtpWarmup(player, world, state, bypassCooldown), 20L);
    }

    private void beginAsyncRtp(Player player, World world, boolean bypassCooldown) {
        String wKey = world.getName().toUpperCase(Locale.ROOT);
        int minR = configManager.rtp().getInt("WORLDS." + wKey + ".MIN-RADIUS", 500);
        int maxR = configManager.rtp().getInt("WORLDS." + wKey + ".MAX-RADIUS", 5000);
        int maxAttempts = Math.max(1, configManager.rtp().getInt("MAX-ATTEMPTS", 16));

        activeRtps.incrementAndGet();
        tryRtpAttempt(player, world, minR, maxR, maxAttempts, bypassCooldown);
    }

    private void tryRtpAttempt(Player player, World world, int minR, int maxR, int attemptsLeft, boolean bypassCooldown) {
        if (!player.isOnline() || attemptsLeft <= 0) {
            activeRtps.decrementAndGet();
            if (player.isOnline()) {
                soundManager.play(player, "COMMANDS.ERROR");
                languageManager.send(player, "RTP.FAILED");
            }
            return;
        }
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        int x = rng.nextInt(minR, Math.max(minR + 1, maxR)) * (rng.nextBoolean() ? 1 : -1);
        int z = rng.nextInt(minR, Math.max(minR + 1, maxR)) * (rng.nextBoolean() ? 1 : -1);
        int cx = x >> 4;
        int cz = z >> 4;

        scheduler.getChunkAsync(world, cx, cz).thenAccept(chunk -> {
            if (chunk == null) {
                tryRtpAttempt(player, world, minR, maxR, attemptsLeft - 1, bypassCooldown);
                return;
            }
            Location sample = new Location(world, x, 64, z);
            scheduler.runLocation(sample, () -> {
                Location safe = findSafeLocationInColumn(world, x, z);
                if (safe == null) {
                    tryRtpAttempt(player, world, minR, maxR, attemptsLeft - 1, bypassCooldown);
                    return;
                }
                activeRtps.decrementAndGet();
                if (!bypassCooldown) {
                    long cdSec = getRtpCooldownSeconds(player, world);
                    rtpCooldowns.computeIfAbsent(player.getUniqueId(), k -> new ConcurrentHashMap<>())
                            .put(world.getName(), System.currentTimeMillis() + cdSec * 1000L);
                }
                scheduler.teleportSafe(player, safe).thenAccept(ok -> {
                    if (ok) {
                        soundManager.play(player, "TELEPORT.SUCCESS");
                        soundManager.play(player, "TELEPORT.ARRIVE-CHIME");
                        languageManager.send(player, "RTP.SUCCESS", "world", world.getName(), "x", safe.getBlockX(), "y", safe.getBlockY(), "z", safe.getBlockZ());
                    }
                });
            });
        });
    }

    private Location findSafeLocationInColumn(World world, int x, int z) {
        if (world.getEnvironment() == World.Environment.NETHER) {
            for (int y = 120; y >= 32; y--) {
                Block feet = world.getBlockAt(x, y, z);
                Block head = world.getBlockAt(x, y + 1, z);
                Block ground = world.getBlockAt(x, y - 1, z);
                if (isSafeGround(ground) && feet.getType().isAir() && head.getType().isAir()) {
                    return new Location(world, x + 0.5, y, z + 0.5);
                }
            }
            return null;
        }
        int y = world.getHighestBlockYAt(x, z);
        if (y <= world.getMinHeight() + 2) return null;
        Block ground = world.getBlockAt(x, y, z);
        if (!isSafeGround(ground)) return null;
        return new Location(world, x + 0.5, y + 1.0, z + 0.5);
    }

    private boolean isSafeGround(Block block) {
        Material m = block.getType();
        return m.isSolid() && m != Material.LAVA && m != Material.MAGMA_BLOCK && m != Material.CACTUS && m != Material.FIRE;
    }

    public record TpaRequest(UUID senderUuid, String senderName, boolean here, long createdAt, long expiresAt) {}

    private static final class WarmupState {
        final Location startLoc;
        final Supplier<Location> targetSupplier;
        final UUID targetPlayerUuid;
        int remaining;
        int subTick;
        WarmupState(Location startLoc, Supplier<Location> targetSupplier, UUID targetPlayerUuid, int remaining) {
            this.startLoc = startLoc;
            this.targetSupplier = targetSupplier;
            this.targetPlayerUuid = targetPlayerUuid;
            this.remaining = remaining;
            this.subTick = 0;
        }
    }
}
