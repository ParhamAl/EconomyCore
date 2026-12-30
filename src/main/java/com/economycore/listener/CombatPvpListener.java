package com.economycore.listener;

import com.economycore.compat.ColorUtil;
import com.economycore.compat.CompatUtil;
import com.economycore.compat.TaskScheduler;
import com.economycore.config.ConfigManager;
import com.economycore.config.LanguageManager;
import com.economycore.manager.BountyManager;
import com.economycore.manager.CombatManager;
import com.economycore.manager.EconomyManager;
import com.economycore.manager.ProfileManager;
import com.economycore.manager.ShardAfkManager;
import com.economycore.manager.TeamManager;
import com.economycore.model.KillDeathRecord;
import com.economycore.model.PlayerProfile;
import com.economycore.model.TeamData;
import com.economycore.storage.StorageProvider;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.EnderCrystal;
import org.bukkit.entity.EnderPearl;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByBlockEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityResurrectEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

public final class CombatPvpListener implements Listener {

    private final ConfigManager configManager;
    private final CombatManager combatManager;
    private final TeamManager teamManager;
    private final ProfileManager profileManager;
    private final BountyManager bountyManager;
    private final ShardAfkManager shardAfkManager;
    private final EconomyManager economyManager;
    private final StorageProvider storage;
    private final TaskScheduler scheduler;
    private LanguageManager languageManager;
    private final Set<UUID> respawnNightVision = ConcurrentHashMap.newKeySet();

    public CombatPvpListener(ConfigManager configManager, CombatManager combatManager,
                             TeamManager teamManager, ProfileManager profileManager,
                             BountyManager bountyManager, ShardAfkManager shardAfkManager,
                             EconomyManager economyManager, StorageProvider storage, TaskScheduler scheduler) {
        this.configManager = configManager;
        this.combatManager = combatManager;
        this.teamManager = teamManager;
        this.profileManager = profileManager;
        this.bountyManager = bountyManager;
        this.shardAfkManager = shardAfkManager;
        this.economyManager = economyManager;
        this.storage = storage;
        this.scheduler = scheduler;
    }

    public void setLanguageManager(LanguageManager languageManager) {
        this.languageManager = languageManager;
    }

    private boolean isCombatExcludedWorld(World world) {
        if (world == null) return false;
        return configManager.config().getStringList("COMBAT-MANAGER.EXCLUDED-WORLDS").stream()
                .anyMatch(w -> w.equalsIgnoreCase(world.getName()));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        // Real Fast Crystals: instantly remove/detonate crystal client-desync-free when player has FAST_CRYSTALS enabled
        if (event.getEntity() instanceof EnderCrystal crystal && event.getDamager() instanceof Player attacker) {
            if (!isCombatExcludedWorld(attacker.getWorld()) && configManager.config().getBoolean("COMBAT-MANAGER.ENDER-CRYSTAL", true)) {
                combatManager.tag(attacker);
            }
            PlayerProfile prof = profileManager.getProfile(attacker);
            if (prof != null && prof.getSetting("FAST_CRYSTALS")) {
                scheduler.runEntity(crystal, () -> {
                    if (crystal.isValid()) {
                        crystal.remove();
                    }
                });
            }
            return;
        }

        if (!(event.getEntity() instanceof Player victim)) return;
        if (isCombatExcludedWorld(victim.getWorld())) return;

        Player attacker = null;
        Entity damager = event.getDamager();
        if (damager instanceof Player p) {
            attacker = p;
        } else if (damager instanceof Projectile proj && proj.getShooter() instanceof Player p) {
            attacker = p;
        }

        // End Crystal damage scaling
        if (damager instanceof EnderCrystal) {
            if (configManager.config().getBoolean("PVP.END-CRYSTAL-ENABLED", true)) {
                double mult = configManager.config().getDouble("PVP.END-CRYSTAL-DAMAGE-MULTIPLIER", 1.0);
                event.setDamage(event.getDamage() * mult);
            }
            if (configManager.config().getBoolean("COMBAT-MANAGER.ENDER-CRYSTAL", true)) {
                combatManager.tag(victim);
            }
            return;
        }

        if (attacker == null || attacker.equals(victim)) return;

        // Team PvP toggle check
        TeamData t1 = teamManager.getPlayerTeam(attacker.getUniqueId());
        TeamData t2 = teamManager.getPlayerTeam(victim.getUniqueId());
        if (t1 != null && t2 != null && t1.getName().equalsIgnoreCase(t2.getName()) && !t1.isPvpEnabled()) {
            event.setCancelled(true);
            return;
        }

        // Optional spear combat tag toggle
        ItemStack weapon = attacker.getInventory().getItemInMainHand();
        if (weapon.getType().name().contains("SPEAR") && !configManager.config().getBoolean("COMBAT-MANAGER.SPEAR", true)) {
            return;
        }

        combatManager.tag(attacker);
        combatManager.tag(victim);
    }

    // Respawn Anchor damage scaling & combat tag
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockExplosionDamage(EntityDamageByBlockEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;
        if (event.getCause() != EntityDamageEvent.DamageCause.BLOCK_EXPLOSION) return;
        if (isCombatExcludedWorld(victim.getWorld())) return;

        if (configManager.config().getBoolean("PVP.RESPAWN-ANCHOR-ENABLED", true)) {
            double mult = configManager.config().getDouble("PVP.RESPAWN-ANCHOR-DAMAGE-MULTIPLIER", 1.0);
            event.setDamage(event.getDamage() * mult);
        }
        if (configManager.config().getBoolean("COMBAT-MANAGER.RESPAWN-ANCHOR", true)) {
            combatManager.tag(victim);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onStasisTeleport(PlayerTeleportEvent event) {
        if (event.getCause() != PlayerTeleportEvent.TeleportCause.ENDER_PEARL) return;
        if (!configManager.config().getBoolean("COMBAT-MANAGER.ANTI-STASIS-CHAMBER.ENABLED", true)) return;
        Player player = event.getPlayer();
        if (!combatManager.isInCombat(player.getUniqueId())) return;
        Location from = event.getFrom();
        Location to = event.getTo();
        if (to == null) return;

        boolean preventWorld = configManager.config().getBoolean("COMBAT-MANAGER.ANTI-STASIS-CHAMBER.PREVENT-WORLD-CHANGE", true);
        double maxDist = configManager.config().getDouble("COMBAT-MANAGER.ANTI-STASIS-CHAMBER.MAX-DISTANCE", 500.0);

        if (preventWorld && from.getWorld() != to.getWorld()) {
            event.setCancelled(true);
            if (languageManager != null) languageManager.send(player, "COMBAT.STASIS-BLOCKED");
            return;
        }
        if (from.getWorld() == to.getWorld() && from.distanceSquared(to) > maxDist * maxDist) {
            event.setCancelled(true);
            if (languageManager != null) languageManager.send(player, "COMBAT.STASIS-BLOCKED");
        }
    }

    @EventHandler
    public void onCommand(PlayerCommandPreprocessEvent event) {
        Player player = event.getPlayer();
        if (combatManager.isInCombat(player.getUniqueId()) && combatManager.isCommandBlocked(event.getMessage())) {
            event.setCancelled(true);
            player.sendMessage(ColorUtil.colorize(configManager.config().getString("COMBAT-MANAGER.BLOCK-MESSAGE",
                    "&cYou can't use this command in your current status.")));
        }
    }

    @EventHandler
    public void onProjectileLaunch(ProjectileLaunchEvent event) {
        if (!(event.getEntity().getShooter() instanceof Player shooter)) return;
        if (isCombatExcludedWorld(shooter.getWorld())) return;
        String typeName = CompatUtil.getEntityTypeName(event.getEntity());
        if (event.getEntity() instanceof EnderPearl pearl) {
            combatManager.trackPearl(shooter, pearl);
            if (configManager.config().getBoolean("COMBAT-MANAGER.ENDER-PEARL", true)) {
                combatManager.tag(shooter);
            }
        } else if (typeName.contains("WIND_CHARGE") && configManager.config().getBoolean("COMBAT-MANAGER.WIND-CHARGE", true)) {
            combatManager.tag(shooter);
        }
    }

    // Combat-blocked items list + Fast Crystal + Respawn Anchor right-click tag
    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        ItemStack hand = event.getItem();
        if (hand != null && combatManager.isInCombat(player.getUniqueId())) {
            boolean blockedFirework = hand.getType() == Material.FIREWORK_ROCKET
                    && configManager.config().getBoolean("COMBAT-MANAGER.BLOCK-FIREWORK-IN-COMBAT", false);
            List<String> blockedItems = configManager.config().getStringList("COMBAT-MANAGER.BLOCKED-ITEMS");
            boolean inList = blockedItems.stream().anyMatch(n -> n.equalsIgnoreCase(hand.getType().name()));
            if (blockedFirework || inList) {
                event.setCancelled(true);
                if (languageManager != null) languageManager.send(player, "COMBAT.ITEM-BLOCKED");
                return;
            }
        }
        if (event.getAction() == Action.RIGHT_CLICK_BLOCK && !isCombatExcludedWorld(player.getWorld())) {
            if (hand != null && hand.getType() == Material.END_CRYSTAL) {
                PlayerProfile prof = profileManager.getProfile(player);
                if (prof.getSetting("FAST_CRYSTALS") && configManager.config().getBoolean("COMBAT-MANAGER.ENDER-CRYSTAL", true)) {
                    combatManager.tag(player);
                }
            } else if (event.getClickedBlock() != null
                    && event.getClickedBlock().getType() == Material.RESPAWN_ANCHOR
                    && player.getWorld().getEnvironment() != World.Environment.NETHER
                    && configManager.config().getBoolean("COMBAT-MANAGER.RESPAWN-ANCHOR", true)) {
                combatManager.tag(player);
            }
        }
    }

    // Totem particles toggle
    @EventHandler(ignoreCancelled = true)
    public void onTotem(EntityResurrectEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        PlayerProfile prof = profileManager.getProfile(player);
        if (prof.getSetting("TOTEM_PARTICLES")) {
            Particle part = CompatUtil.resolveParticle("TOTEM_OF_UNDYING");
            if (part != null) {
                player.getWorld().spawnParticle(part, player.getLocation().add(0, 1, 0), 30, 0.5, 0.5, 0.5, 0.2);
            }
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        Player killer = victim.getKiller();
        combatManager.untag(victim.getUniqueId());

        PlayerProfile victimProf = profileManager.getProfile(victim);
        victimProf.incrementDeaths();
        // v4.2.1: Disable tpauto on death
        victimProf.setSetting("TP_AUTO", false);
        // v4.2.1: Reapply night vision after respawn if player had it active
        if (victim.hasPotionEffect(PotionEffectType.NIGHT_VISION)) {
            respawnNightVision.add(victim.getUniqueId());
        }
        if (victimProf.getSetting("DESTROY_PEARL_ON_DEATH")) {
            combatManager.destroyPearls(victim.getUniqueId());
        }

        Location loc = victim.getLocation();
        String coords = loc.getWorld().getName() + " " + loc.getBlockX() + " " + loc.getBlockY() + " " + loc.getBlockZ();
        String cause = victim.getLastDamageCause() != null ? victim.getLastDamageCause().getCause().name() : "UNKNOWN";
        String weapon = (killer != null && killer.getInventory().getItemInMainHand().getType() != Material.AIR)
                ? killer.getInventory().getItemInMainHand().getType().name() : "FIST";
        String originalMsg = event.getDeathMessage() != null ? event.getDeathMessage() : victim.getName() + " died";
        long now = System.currentTimeMillis();

        // Log death record
        KillDeathRecord deathRec = new KillDeathRecord(0L, victim.getUniqueId(), false,
                killer != null ? killer.getName() : cause, cause, weapon, coords, originalMsg, now);
        scheduler.runAsync(() -> storage.logKillDeath(deathRec));

        if (killer != null && !killer.equals(victim)) {
            PlayerProfile killerProf = profileManager.getProfile(killer);
            killerProf.incrementKills();

            // Kill history
            KillDeathRecord killRec = new KillDeathRecord(0L, killer.getUniqueId(), true,
                    victim.getName(), cause, weapon, coords, originalMsg, now);
            scheduler.runAsync(() -> storage.logKillDeath(killRec));

            // Claim bounty (skip in excluded worlds)
            boolean bountyExcluded = configManager.config().getStringList("BOUNTY.EXCLUDED-WORLDS").stream()
                    .anyMatch(w -> w.equalsIgnoreCase(loc.getWorld().getName()));
            if (!bountyExcluded) {
                bountyManager.claimBounty(killer, victim.getUniqueId(), victim.getName());
            }

            // Kill shard reward with per-victim cooldown
            long cdMs = configManager.config().getLong("SHARDS.KILL-COOLDOWN-SECONDS", 300L) * 1000L;
            long lastKill = killerProf.getShardKillCooldowns().getOrDefault(victim.getUniqueId(), 0L);
            if (now - lastKill >= cdMs) {
                killerProf.getShardKillCooldowns().put(victim.getUniqueId(), now);
                long shards = shardAfkManager.getKillShardAmount(killer);
                if (killerProf.hasActiveBooster()) shards *= Math.max(1L, configManager.config().getLong("SHARDS.BOOSTER-MULTIPLIER", 4L));
                economyManager.addShards(killer.getUniqueId(), shards, "KILL_SHARD", victim.getName(), "Player kill reward");
                if (killerProf.getSetting("HOTBAR_MESSAGES")) {
                    String msg = configManager.config().getString("SETTINGS.SHARDS-KILL-MESSAGE", "&#A303F9+{shards} Shard")
                            .replace("{shards}", String.valueOf(shards));
                    ColorUtil.sendActionBar(killer, msg);
                }
            }
        }

        // Chunk-radius death messages
        if (configManager.deathMessages().getBoolean("ENABLED", true)) {
            event.setDeathMessage(null);
            int chunks = Math.max(1, configManager.deathMessages().getInt("CHUNKS", 5));
            double maxDistSq = Math.pow(chunks * 16.0, 2);
            List<String> pool = configManager.deathMessages().getStringList(killer != null ? "PVP" : "NORMAL");
            String chosen = pool.isEmpty()
                    ? "&7" + originalMsg
                    : pool.get(ThreadLocalRandom.current().nextInt(pool.size()))
                            .replace("{victim}", victim.getName())
                            .replace("{killer}", killer != null ? killer.getName() : "Unknown")
                            .replace("{weapon}", weapon);
            String colored = ColorUtil.colorize(chosen);
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getWorld() == loc.getWorld() && p.getLocation().distanceSquared(loc) <= maxDistSq) {
                    p.sendMessage(colored);
                }
            }
        }
    }

    @EventHandler
    public void onRespawnReapplyNv(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        if (respawnNightVision.remove(player.getUniqueId())) {
            scheduler.runEntityLater(player, () -> {
                if (player.isOnline()) {
                    player.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, Integer.MAX_VALUE, 0, false, false));
                }
            }, 5L);
        }
    }
}
