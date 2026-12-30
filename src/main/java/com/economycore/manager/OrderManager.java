package com.economycore.manager;

import com.economycore.compat.CompatUtil;
import com.economycore.compat.NumberFormatUtil;
import com.economycore.compat.TaskScheduler;
import com.economycore.config.ConfigManager;
import com.economycore.config.LanguageManager;
import com.economycore.config.SoundManager;
import com.economycore.model.BuyOrder;
import com.economycore.storage.StorageProvider;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Full Buy Orders (/orders) system with escrow, partial/full delivery, and claim box.
 * Fixes one of the biggest DonutSMP-style gaps in EconomySMP Core.
 */
public final class OrderManager {

    public static final String CLAIM_SOURCE = "ORDER";

    private final ConfigManager configManager;
    private final StorageProvider storage;
    private final EconomyManager economyManager;
    private final LanguageManager languageManager;
    private final SoundManager soundManager;
    private final TaskScheduler scheduler;
    private final Map<Long, BuyOrder> orders = new ConcurrentHashMap<>();
    private final Set<Long> claimedIds = ConcurrentHashMap.newKeySet();

    public OrderManager(ConfigManager configManager, StorageProvider storage,
                        EconomyManager economyManager, LanguageManager languageManager,
                        SoundManager soundManager, TaskScheduler scheduler) {
        this.configManager = configManager;
        this.storage = storage;
        this.economyManager = economyManager;
        this.languageManager = languageManager;
        this.soundManager = soundManager;
        this.scheduler = scheduler;
    }

    public void load() {
        orders.clear();
        for (BuyOrder o : storage.loadActiveOrders()) {
            if (o.isCompleted() || o.isExpired()) {
                if (o.getRemainingEscrow() > 0) {
                    economyManager.addMoney(o.getBuyerUuid(), o.getRemainingEscrow(), "ORDER_REFUND", "ORDERS", "Expired order refund");
                }
                storage.deleteOrder(o.getId());
            } else {
                orders.put(o.getId(), o);
            }
        }
    }

    public void startExpirationTask() {
        scheduler.runAsyncTimer(this::sweepExpired, 1200L, 1200L);
    }

    public void sweepExpired() {
        for (BuyOrder o : new ArrayList<>(orders.values())) {
            if ((o.isExpired() || o.isCompleted()) && orders.remove(o.getId()) != null) {
                if (o.getRemainingEscrow() > 0) {
                    economyManager.addMoney(o.getBuyerUuid(), o.getRemainingEscrow(), "ORDER_REFUND", "ORDERS", "Expired order refund");
                }
                storage.deleteOrder(o.getId());
            }
        }
    }

    public int getActiveCount() {
        return orders.size();
    }

    public int getOrderLimit(Player player) {
        int max = configManager.orders().getInt("ORDERS.DEFAULT-LIMIT", 5);
        for (int i = 50; i >= 1; i--) {
            if (player.hasPermission("economy.orders.limit." + i)) {
                return Math.max(max, i);
            }
        }
        return max;
    }

    public int countPlayerOrders(UUID uuid) {
        int c = 0;
        for (BuyOrder o : orders.values()) {
            if (o.getBuyerUuid().equals(uuid)) c++;
        }
        return c;
    }

    public static double computeTotalEscrow(int amount, double pricePerItem) {
        return Math.max(0, amount) * Math.max(0.0, pricePerItem);
    }

    public static double computeRefund(int total, int delivered, double pricePerItem) {
        return Math.max(0, total - delivered) * Math.max(0.0, pricePerItem);
    }

    public boolean createOrder(Player buyer, Material material, int amount, double pricePerItem) {
        if (material == null || material.isAir() || amount <= 0 || amount > 100_000
                || !Double.isFinite(pricePerItem) || pricePerItem <= 0) {
            languageManager.send(buyer, "ORDERS.INVALID-ORDER");
            return false;
        }
        if (countPlayerOrders(buyer.getUniqueId()) >= getOrderLimit(buyer)) {
            languageManager.send(buyer, "ORDERS.LIMIT-REACHED", "limit", getOrderLimit(buyer));
            return false;
        }
        double totalCost = computeTotalEscrow(amount, pricePerItem);
        if (!Double.isFinite(totalCost) || totalCost <= 0) {
            languageManager.send(buyer, "ORDERS.INVALID-ORDER");
            return false;
        }
        if (!economyManager.takeMoney(buyer.getUniqueId(), totalCost, "ORDER_CREATE", "ORDERS", material.name() + " x" + amount)) {
            soundManager.play(buyer, "SHOP.NO-MONEY");
            languageManager.send(buyer, "PURCHASE.NO-MONEY");
            return false;
        }

        long now = System.currentTimeMillis();
        long durationMs = Math.max(1L, configManager.orders().getLong("ORDERS.DURATION-HOURS", 72L)) * 3_600_000L;
        scheduler.runAsync(() -> {
            long id = storage.createOrder(buyer.getUniqueId(), buyer.getName(), material.name(), amount, pricePerItem, now, now + durationMs);
            if (id > 0) {
                orders.put(id, new BuyOrder(id, buyer.getUniqueId(), buyer.getName(), material.name(), amount, 0, pricePerItem, now, now + durationMs));
            }
        });

        soundManager.play(buyer, "ORDER.CREATE");
        languageManager.send(buyer, "ORDERS.CREATED",
                "amount", amount,
                "item", material.name(),
                "price", NumberFormatUtil.formatCommas(pricePerItem),
                "total", NumberFormatUtil.formatCommas(totalCost));
        return true;
    }

    public int deliverToOrder(Player deliverer, long orderId) {
        BuyOrder order = orders.get(orderId);
        if (order == null || order.isCompleted() || order.isExpired()) {
            languageManager.send(deliverer, "ORDERS.NOT-FOUND");
            return 0;
        }
        Material mat = CompatUtil.matchMaterial(order.getMaterialName(), null);
        if (mat == null) {
            languageManager.send(deliverer, "ORDERS.NOT-FOUND");
            return 0;
        }
        int delivered;
        double payout;
        boolean completedNow;
        int newDelivered;
        synchronized (order) {
            if (order.isCompleted() || order.isExpired()) {
                languageManager.send(deliverer, "ORDERS.NOT-FOUND");
                return 0;
            }
            int needed = order.getRemainingAmount();
            if (needed <= 0) return 0;

            delivered = removeFromInventory(deliverer, mat, needed);
            if (delivered <= 0) {
                soundManager.play(deliverer, "COMMANDS.ERROR");
                languageManager.send(deliverer, "ORDERS.NO-ITEMS", "item", mat.name());
                return 0;
            }

            payout = delivered * order.getPricePerItem();
            order.addDeliveredAmount(delivered);
            completedNow = order.isCompleted();
            newDelivered = order.getDeliveredAmount();
            if (completedNow) {
                orders.remove(order.getId());
            }
        }

        economyManager.addMoney(deliverer.getUniqueId(), payout, "ORDER_DELIVER", order.getBuyerName(), mat.name() + " x" + delivered);

        // Queue delivered items into buyer's claim box
        int left = delivered;
        while (left > 0) {
            int stackAmt = Math.min(left, mat.getMaxStackSize());
            ItemStack stack = new ItemStack(mat, stackAmt);
            scheduler.runAsync(() -> storage.addClaimableItem(order.getBuyerUuid(), CLAIM_SOURCE, stack));
            left -= stackAmt;
        }

        if (completedNow) {
            scheduler.runAsync(() -> storage.deleteOrder(order.getId()));
        } else {
            scheduler.runAsync(() -> storage.updateOrderDelivered(order.getId(), newDelivered));
        }

        soundManager.play(deliverer, "ORDER.DELIVER");
        languageManager.send(deliverer, "ORDERS.DELIVERED",
                "amount", delivered,
                "item", mat.name(),
                "payout", NumberFormatUtil.formatCommas(payout));

        Player buyer = Bukkit.getPlayer(order.getBuyerUuid());
        if (buyer != null && buyer.isOnline()) {
            languageManager.send(buyer, "ORDERS.RECEIVED",
                    "amount", delivered,
                    "item", mat.name(),
                    "player", deliverer.getName());
        }
        return delivered;
    }

    public boolean cancelOrder(Player player, long orderId) {
        BuyOrder order;
        synchronized (this) {
            BuyOrder existing = orders.get(orderId);
            if (existing == null || (!existing.getBuyerUuid().equals(player.getUniqueId()) && !player.hasPermission("economy.admin"))) {
                languageManager.send(player, "ORDERS.NOT-FOUND");
                return false;
            }
            order = orders.remove(orderId);
        }
        if (order == null) return false;
        double refund = order.getRemainingEscrow();
        if (refund > 0) {
            economyManager.addMoney(order.getBuyerUuid(), refund, "ORDER_REFUND", "ORDERS", "Cancelled order");
        }
        scheduler.runAsync(() -> storage.deleteOrder(order.getId()));
        languageManager.send(player, "ORDERS.CANCELLED", "refund", NumberFormatUtil.formatCommas(refund));
        return true;
    }

    public List<BuyOrder> getOrders(UUID onlyBuyer) {
        List<BuyOrder> out = new ArrayList<>();
        for (BuyOrder o : orders.values()) {
            if (o.isCompleted() || o.isExpired()) continue;
            if (onlyBuyer != null && !o.getBuyerUuid().equals(onlyBuyer)) continue;
            out.add(o);
        }
        out.sort(Comparator.comparingLong(BuyOrder::getCreatedAt).reversed());
        return out;
    }

    public Map<Long, ItemStack> getClaimable(UUID uuid) {
        Map<Long, ItemStack> raw = storage.getClaimableItems(uuid, CLAIM_SOURCE);
        raw.keySet().removeAll(claimedIds);
        return raw;
    }

    public void claimItem(Player player, long claimId, ItemStack item) {
        if (player.getInventory().firstEmpty() == -1) {
            languageManager.send(player, "PURCHASE.FULL-INVENTORY");
            return;
        }
        if (!claimedIds.add(claimId)) {
            return;
        }
        scheduler.runAsync(() -> storage.deleteClaimableItem(claimId));
        player.getInventory().addItem(item);
        soundManager.play(player, "PAY.SUCCESS-RECEIVER");
    }

    private int removeFromInventory(Player player, Material mat, int maxAmount) {
        int removed = 0;
        ItemStack[] contents = player.getInventory().getContents();
        for (int i = 0; i < contents.length && removed < maxAmount; i++) {
            ItemStack item = contents[i];
            if (item == null || item.getType() != mat) continue;
            if (item.getItemMeta() != null && item.getItemMeta().hasDisplayName()) continue;
            int take = Math.min(maxAmount - removed, item.getAmount());
            if (take >= item.getAmount()) {
                contents[i] = null;
            } else {
                item.setAmount(item.getAmount() - take);
            }
            removed += take;
        }
        player.getInventory().setContents(contents);
        return removed;
    }
}
