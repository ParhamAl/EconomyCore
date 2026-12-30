package com.economycore.compat;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.block.BlockState;
import org.bukkit.block.ShulkerBox;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.potion.PotionData;
import org.bukkit.potion.PotionType;
import org.bukkit.scoreboard.Objective;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Cross-version compatibility helpers for MC 1.16.5 - 1.21.11+ / 26.x.
 * Avoids hardcoding 1.21+ enum constants or calling removed/changed Bukkit signatures.
 */
public final class CompatUtil {

    private static volatile Method cachedGetViewMethod;
    private static volatile Method cachedGetOpenInventoryMethod;
    private static volatile Method cachedGetTopInventoryMethod;
    private static volatile Method cachedSetBasePotionTypeMethod;
    private static volatile boolean basePotionTypeChecked;
    private static volatile Method cachedNumberFormatMethod;
    private static volatile Object cachedBlankNumberFormat;
    private static volatile boolean numberFormatChecked;

    private CompatUtil() {
    }

    /**
     * Binary-safe InventoryView#getTopInventory() across MC 1.16.5 - 1.20.x - 1.21.x - 26.x.
     * Avoids IncompatibleClassChangeError caused by InventoryView changing from class to interface in 1.21+.
     */
    public static Inventory getTopInventory(InventoryEvent event) {
        if (event == null) return null;
        try {
            Method getView = cachedGetViewMethod;
            if (getView == null) {
                getView = event.getClass().getMethod("getView");
                cachedGetViewMethod = getView;
            }
            Object view = getView.invoke(event);
            return invokeGetTopInventory(view);
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static Inventory getTopInventory(Player player) {
        if (player == null) return null;
        try {
            Method getOpen = cachedGetOpenInventoryMethod;
            if (getOpen == null) {
                getOpen = player.getClass().getMethod("getOpenInventory");
                cachedGetOpenInventoryMethod = getOpen;
            }
            Object view = getOpen.invoke(player);
            return invokeGetTopInventory(view);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Inventory invokeGetTopInventory(Object view) {
        if (view == null) return null;
        try {
            Method m = cachedGetTopInventoryMethod;
            if (m == null || !m.getDeclaringClass().isAssignableFrom(view.getClass())) {
                m = view.getClass().getMethod("getTopInventory");
                m.setAccessible(true);
                cachedGetTopInventoryMethod = m;
            }
            Object res = m.invoke(view);
            return res instanceof Inventory inv ? inv : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    @SuppressWarnings("deprecation")
    public static void applyBasePotionType(PotionMeta pm, String potionTypeName) {
        if (pm == null || potionTypeName == null || potionTypeName.isBlank()) return;
        PotionType pt;
        try {
            pt = PotionType.valueOf(potionTypeName.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return;
        }
        try {
            if (!basePotionTypeChecked) {
                basePotionTypeChecked = true;
                try {
                    cachedSetBasePotionTypeMethod = PotionMeta.class.getMethod("setBasePotionType", PotionType.class);
                } catch (Throwable ignored) {
                }
            }
            if (cachedSetBasePotionTypeMethod != null) {
                cachedSetBasePotionTypeMethod.invoke(pm, pt);
                return;
            }
        } catch (Throwable ignored) {
        }
        try {
            pm.setBasePotionData(new PotionData(pt));
        } catch (Throwable ignored) {
        }
    }

    public static void hideScoreboardNumbers(Objective obj) {
        if (obj == null) return;
        try {
            if (!numberFormatChecked) {
                numberFormatChecked = true;
                try {
                    Class<?> nfClass = Class.forName("io.papermc.paper.scoreboard.numbers.NumberFormat");
                    cachedBlankNumberFormat = nfClass.getMethod("blank").invoke(null);
                    cachedNumberFormatMethod = Objective.class.getMethod("numberFormat", nfClass);
                } catch (Throwable ignored) {
                }
            }
            if (cachedNumberFormatMethod != null && cachedBlankNumberFormat != null) {
                cachedNumberFormatMethod.invoke(obj, cachedBlankNumberFormat);
            }
        } catch (Throwable ignored) {
        }
    }

    public static Material matchMaterial(String name, Material fallback) {
        if (name == null || name.isBlank()) {
            return fallback;
        }
        String normalized = name.trim().toUpperCase(Locale.ROOT);
        Material mat = Material.matchMaterial(normalized);
        if (mat != null) {
            return mat;
        }
        // Safe cross-version fallbacks for common 1.17-1.21 items
        return switch (normalized) {
            case "AMETHYST_SHARD" -> safeOr("PURPLE_DYE", fallback);
            case "AMETHYST_BLOCK" -> safeOr("PURPLE_CONCRETE", fallback);
            case "AMETHYST_CLUSTER" -> safeOr("PURPLE_STAINED_GLASS", fallback);
            case "CHERRY_SIGN" -> safeOr("OAK_SIGN", fallback);
            case "BAMBOO_SIGN" -> safeOr("OAK_SIGN", fallback);
            case "CRIMSON_SIGN" -> safeOr("OAK_SIGN", fallback);
            case "WARPED_SIGN" -> safeOr("OAK_SIGN", fallback);
            case "GOAT_HORN" -> safeOr("BELL", fallback);
            case "DEEPSLATE" -> safeOr("STONE", fallback);
            case "WIND_CHARGE" -> safeOr("SNOWBALL", fallback);
            case "MACE" -> safeOr("NETHERITE_AXE", fallback);
            case "COPPER_INGOT" -> safeOr("IRON_INGOT", fallback);
            case "RAW_IRON" -> safeOr("IRON_ORE", fallback);
            case "RAW_GOLD" -> safeOr("GOLD_ORE", fallback);
            case "VAULT" -> safeOr("ENDER_CHEST", fallback);
            case "CANDLE", "BLUE_CANDLE", "LIME_CANDLE" -> safeOr("TORCH", fallback);
            default -> fallback;
        };
    }

    private static Material safeOr(String name, Material fallback) {
        Material m = Material.matchMaterial(name);
        return m != null ? m : fallback;
    }

    @SuppressWarnings("deprecation")
    public static Enchantment resolveEnchantment(String rawName) {
        if (rawName == null || rawName.isBlank()) {
            return null;
        }
        String upper = rawName.trim().toUpperCase(Locale.ROOT);
        String keyName = switch (upper) {
            case "EFFICIENCY", "DIG_SPEED" -> "efficiency";
            case "UNBREAKING", "DURABILITY" -> "unbreaking";
            case "FORTUNE", "LOOT_BONUS_BLOCKS" -> "fortune";
            case "SILK_TOUCH" -> "silk_touch";
            case "MENDING" -> "mending";
            case "SHARPNESS", "DAMAGE_ALL" -> "sharpness";
            case "PROTECTION", "PROTECTION_ENVIRONMENTAL" -> "protection";
            case "LOOTING", "LOOT_BONUS_MOBS" -> "looting";
            case "POWER", "ARROW_DAMAGE" -> "power";
            case "INFINITY", "ARROW_INFINITE" -> "infinity";
            case "FEATHER_FALLING", "PROTECTION_FALL" -> "feather_falling";
            case "RESPIRATION", "OXYGEN" -> "respiration";
            case "AQUA_AFFINITY", "WATER_WORKER" -> "aqua_affinity";
            case "DEPTH_STRIDER" -> "depth_strider";
            case "FIRE_ASPECT" -> "fire_aspect";
            case "KNOCKBACK" -> "knockback";
            case "SWEEPING_EDGE", "SWEEPING" -> "sweeping_edge";
            default -> upper.toLowerCase(Locale.ROOT);
        };
        NamespacedKey key = NamespacedKey.minecraft(keyName);
        // Prefer modern Registry lookup (1.20.x / 1.21.x / 26.x safe)
        try {
            Enchantment regEnch = Registry.ENCHANTMENT.get(key);
            if (regEnch != null) {
                return regEnch;
            }
        } catch (Throwable ignored) {
        }
        try {
            Enchantment byKey = Enchantment.getByKey(key);
            if (byKey != null) {
                return byKey;
            }
        } catch (Throwable ignored) {
        }
        try {
            Enchantment byName = Enchantment.getByName(upper);
            if (byName != null) {
                return byName;
            }
        } catch (Throwable ignored) {
        }
        // Reverse fallback for 1.20.4 legacy Bukkit names
        String legacy = switch (keyName) {
            case "efficiency" -> "DIG_SPEED";
            case "unbreaking" -> "DURABILITY";
            case "fortune" -> "LOOT_BONUS_BLOCKS";
            case "sharpness" -> "DAMAGE_ALL";
            case "protection" -> "PROTECTION_ENVIRONMENTAL";
            case "looting" -> "LOOT_BONUS_MOBS";
            case "power" -> "ARROW_DAMAGE";
            case "infinity" -> "ARROW_INFINITE";
            case "feather_falling" -> "PROTECTION_FALL";
            case "respiration" -> "OXYGEN";
            case "aqua_affinity" -> "WATER_WORKER";
            case "sweeping_edge" -> "SWEEPING";
            default -> null;
        };
        if (legacy == null) return null;
        try {
            return Enchantment.getByName(legacy);
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static Particle resolveParticle(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        String upper = name.trim().toUpperCase(Locale.ROOT);
        try {
            return Particle.valueOf(upper);
        } catch (IllegalArgumentException ignored) {
        }
        // Cross-version rename mapping (1.20.5+ / 1.21.x / 26.x renamed several particles)
        String alt = switch (upper) {
            case "TOTEM" -> "TOTEM_OF_UNDYING";
            case "TOTEM_OF_UNDYING" -> "TOTEM";
            case "REDSTONE" -> "DUST";
            case "DUST" -> "REDSTONE";
            case "SPELL_WITCH" -> "WITCH";
            case "WITCH" -> "SPELL_WITCH";
            case "EXPLOSION_LARGE" -> "EXPLOSION";
            case "EXPLOSION" -> "EXPLOSION_LARGE";
            case "VILLAGER_HAPPY" -> "HAPPY_VILLAGER";
            case "HAPPY_VILLAGER" -> "VILLAGER_HAPPY";
            case "SPELL_MOB" -> "ENTITY_EFFECT";
            case "ENTITY_EFFECT" -> "SPELL_MOB";
            case "SMOKE_NORMAL" -> "SMOKE";
            case "SMOKE" -> "SMOKE_NORMAL";
            case "WATER_SPLASH" -> "SPLASH";
            case "SPLASH" -> "WATER_SPLASH";
            default -> null;
        };
        if (alt != null) {
            try {
                return Particle.valueOf(alt);
            } catch (IllegalArgumentException ignored) {
            }
        }
        return null;
    }

    public static String getEntityTypeName(Entity entity) {
        if (entity == null) {
            return "UNKNOWN";
        }
        return entity.getType().name().toUpperCase(Locale.ROOT);
    }

    public static int getPing(Player player) {
        if (player == null) {
            return 0;
        }
        try {
            return Math.max(0, player.getPing());
        } catch (Throwable ignored) {
        }
        try {
            Object handle = player.getClass().getMethod("getHandle").invoke(player);
            return Math.max(0, (int) handle.getClass().getField("ping").get(handle));
        } catch (Throwable ignored) {
            return 0;
        }
    }

    public static boolean isShulkerBox(Material material) {
        if (material == null) {
            return false;
        }
        return material.name().endsWith("SHULKER_BOX");
    }

    public static List<ItemStack> getShulkerContents(ItemStack item) {
        if (item == null || item.getType().isAir() || !isShulkerBox(item.getType())) {
            return Collections.emptyList();
        }
        ItemMeta meta = item.getItemMeta();
        if (!(meta instanceof BlockStateMeta bsm)) {
            return Collections.emptyList();
        }
        BlockState state = bsm.getBlockState();
        if (!(state instanceof ShulkerBox shulker)) {
            return Collections.emptyList();
        }
        List<ItemStack> list = new ArrayList<>();
        for (ItemStack content : shulker.getInventory().getContents()) {
            if (content != null && !content.getType().isAir()) {
                list.add(content);
            }
        }
        return list;
    }

    public static void setPlayerHead(ItemMeta meta, UUID uuid, String name) {
        if (!(meta instanceof SkullMeta skullMeta)) {
            return;
        }
        if (uuid != null) {
            try {
                OfflinePlayer offline = Bukkit.getOfflinePlayer(uuid);
                skullMeta.setOwningPlayer(offline);
                return;
            } catch (Throwable ignored) {
            }
        }
        if (name != null && !name.isBlank()) {
            try {
                Method m = SkullMeta.class.getMethod("setOwner", String.class);
                m.invoke(skullMeta, name);
            } catch (Throwable ignored) {
            }
        }
    }

    public static String getServerSoftwareName() {
        if (TaskScheduler.isFolia()) {
            return "Folia";
        }
        String name = Bukkit.getName();
        return name != null ? name : "Unknown";
    }
}
