package com.economycore.compat;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.lang.reflect.Method;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Universal task scheduler supporting Folia (Regionized/Global/Entity/Async),
 * Paper, Purpur, Pufferfish, Canvas, and Spigot without direct BukkitScheduler coupling.
 */
public final class TaskScheduler {

    private static final boolean FOLIA;
    private static final boolean PAPER_TELEPORT_ASYNC;
    private static final boolean PAPER_CHUNK_ASYNC;

    static {
        boolean foliaDetected = false;
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
            foliaDetected = true;
        } catch (ClassNotFoundException ignored) {
        }
        FOLIA = foliaDetected;

        boolean teleportAsyncDetected = false;
        try {
            Entity.class.getMethod("teleportAsync", Location.class);
            teleportAsyncDetected = true;
        } catch (NoSuchMethodException ignored) {
        }
        PAPER_TELEPORT_ASYNC = teleportAsyncDetected;

        boolean chunkAsyncDetected = false;
        try {
            World.class.getMethod("getChunkAtAsync", int.class, int.class);
            chunkAsyncDetected = true;
        } catch (NoSuchMethodException ignored) {
        }
        PAPER_CHUNK_ASYNC = chunkAsyncDetected;
    }

    private final Plugin plugin;

    public TaskScheduler(Plugin plugin) {
        this.plugin = plugin;
    }

    public static boolean isFolia() {
        return FOLIA;
    }

    public void runAsync(Runnable task) {
        if (FOLIA) {
            try {
                Object asyncScheduler = Bukkit.getServer().getClass().getMethod("getAsyncScheduler").invoke(Bukkit.getServer());
                Method runNow = asyncScheduler.getClass().getMethod("runNow", Plugin.class, Consumer.class);
                Consumer<Object> consumer = t -> task.run();
                runNow.invoke(asyncScheduler, plugin, consumer);
                return;
            } catch (Throwable ignored) {
            }
        }
        Bukkit.getScheduler().runTaskAsynchronously(plugin, task);
    }

    public CancellableTask runAsyncLater(Runnable task, long delayTicks) {
        long safeTicks = Math.max(1L, delayTicks);
        if (FOLIA) {
            try {
                Object asyncScheduler = Bukkit.getServer().getClass().getMethod("getAsyncScheduler").invoke(Bukkit.getServer());
                Method runDelayed = asyncScheduler.getClass().getMethod("runDelayed", Plugin.class, Consumer.class, long.class, TimeUnit.class);
                Consumer<Object> consumer = t -> task.run();
                Object scheduled = runDelayed.invoke(asyncScheduler, plugin, consumer, safeTicks * 50L, TimeUnit.MILLISECONDS);
                return wrapFoliaTask(scheduled);
            } catch (Throwable ignored) {
            }
        }
        BukkitTask bt = Bukkit.getScheduler().runTaskLaterAsynchronously(plugin, task, safeTicks);
        return bt::cancel;
    }

    public CancellableTask runAsyncTimer(Runnable task, long delayTicks, long periodTicks) {
        long safeDelay = Math.max(1L, delayTicks);
        long safePeriod = Math.max(1L, periodTicks);
        if (FOLIA) {
            try {
                Object asyncScheduler = Bukkit.getServer().getClass().getMethod("getAsyncScheduler").invoke(Bukkit.getServer());
                Method runAtFixedRate = asyncScheduler.getClass().getMethod("runAtFixedRate", Plugin.class, Consumer.class, long.class, long.class, TimeUnit.class);
                Consumer<Object> consumer = t -> task.run();
                Object scheduled = runAtFixedRate.invoke(asyncScheduler, plugin, consumer, safeDelay * 50L, safePeriod * 50L, TimeUnit.MILLISECONDS);
                return wrapFoliaTask(scheduled);
            } catch (Throwable ignored) {
            }
        }
        BukkitTask bt = Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, task, safeDelay, safePeriod);
        return bt::cancel;
    }

    public void runGlobal(Runnable task) {
        if (FOLIA) {
            try {
                Object global = Bukkit.getServer().getClass().getMethod("getGlobalRegionScheduler").invoke(Bukkit.getServer());
                Method run = global.getClass().getMethod("run", Plugin.class, Consumer.class);
                Consumer<Object> consumer = t -> task.run();
                run.invoke(global, plugin, consumer);
                return;
            } catch (Throwable ignored) {
            }
        }
        Bukkit.getScheduler().runTask(plugin, task);
    }

    public CancellableTask runGlobalLater(Runnable task, long delayTicks) {
        long safeDelay = Math.max(1L, delayTicks);
        if (FOLIA) {
            try {
                Object global = Bukkit.getServer().getClass().getMethod("getGlobalRegionScheduler").invoke(Bukkit.getServer());
                Method runDelayed = global.getClass().getMethod("runDelayed", Plugin.class, Consumer.class, long.class);
                Consumer<Object> consumer = t -> task.run();
                Object scheduled = runDelayed.invoke(global, plugin, consumer, safeDelay);
                return wrapFoliaTask(scheduled);
            } catch (Throwable ignored) {
            }
        }
        BukkitTask bt = Bukkit.getScheduler().runTaskLater(plugin, task, safeDelay);
        return bt::cancel;
    }

    public CancellableTask runGlobalTimer(Runnable task, long delayTicks, long periodTicks) {
        long safeDelay = Math.max(1L, delayTicks);
        long safePeriod = Math.max(1L, periodTicks);
        if (FOLIA) {
            try {
                Object global = Bukkit.getServer().getClass().getMethod("getGlobalRegionScheduler").invoke(Bukkit.getServer());
                Method runAtFixedRate = global.getClass().getMethod("runAtFixedRate", Plugin.class, Consumer.class, long.class, long.class);
                Consumer<Object> consumer = t -> task.run();
                Object scheduled = runAtFixedRate.invoke(global, plugin, consumer, safeDelay, safePeriod);
                return wrapFoliaTask(scheduled);
            } catch (Throwable ignored) {
            }
        }
        BukkitTask bt = Bukkit.getScheduler().runTaskTimer(plugin, task, safeDelay, safePeriod);
        return bt::cancel;
    }

    public void runEntity(Entity entity, Runnable task) {
        if (entity == null) {
            return;
        }
        if (FOLIA) {
            try {
                Object scheduler = entity.getClass().getMethod("getScheduler").invoke(entity);
                Method run = scheduler.getClass().getMethod("run", Plugin.class, Consumer.class, Runnable.class);
                Consumer<Object> consumer = t -> task.run();
                run.invoke(scheduler, plugin, consumer, null);
                return;
            } catch (Throwable ignored) {
            }
        }
        Bukkit.getScheduler().runTask(plugin, task);
    }

    public CancellableTask runEntityLater(Entity entity, Runnable task, long delayTicks) {
        if (entity == null) {
            return () -> {};
        }
        long safeDelay = Math.max(1L, delayTicks);
        if (FOLIA) {
            try {
                Object scheduler = entity.getClass().getMethod("getScheduler").invoke(entity);
                Method runDelayed = scheduler.getClass().getMethod("runDelayed", Plugin.class, Consumer.class, Runnable.class, long.class);
                Consumer<Object> consumer = t -> task.run();
                Object scheduled = runDelayed.invoke(scheduler, plugin, consumer, null, safeDelay);
                return wrapFoliaTask(scheduled);
            } catch (Throwable ignored) {
            }
        }
        BukkitTask bt = Bukkit.getScheduler().runTaskLater(plugin, task, safeDelay);
        return bt::cancel;
    }

    public void runLocation(Location location, Runnable task) {
        if (location == null || location.getWorld() == null) {
            runGlobal(task);
            return;
        }
        if (FOLIA) {
            try {
                Object region = Bukkit.getServer().getClass().getMethod("getRegionScheduler").invoke(Bukkit.getServer());
                Method run = region.getClass().getMethod("run", Plugin.class, Location.class, Consumer.class);
                Consumer<Object> consumer = t -> task.run();
                run.invoke(region, plugin, location, consumer);
                return;
            } catch (Throwable ignored) {
            }
        }
        Bukkit.getScheduler().runTask(plugin, task);
    }

    public CancellableTask runLocationLater(Location location, Runnable task, long delayTicks) {
        if (location == null || location.getWorld() == null) {
            return runGlobalLater(task, delayTicks);
        }
        long safeDelay = Math.max(1L, delayTicks);
        if (FOLIA) {
            try {
                Object region = Bukkit.getServer().getClass().getMethod("getRegionScheduler").invoke(Bukkit.getServer());
                Method runDelayed = region.getClass().getMethod("runDelayed", Plugin.class, Location.class, Consumer.class, long.class);
                Consumer<Object> consumer = t -> task.run();
                Object scheduled = runDelayed.invoke(region, plugin, location, consumer, safeDelay);
                return wrapFoliaTask(scheduled);
            } catch (Throwable ignored) {
            }
        }
        BukkitTask bt = Bukkit.getScheduler().runTaskLater(plugin, task, safeDelay);
        return bt::cancel;
    }

    @SuppressWarnings("unchecked")
    public CompletableFuture<Boolean> teleportSafe(Entity entity, Location target) {
        if (entity == null || target == null || target.getWorld() == null) {
            return CompletableFuture.completedFuture(false);
        }
        if (PAPER_TELEPORT_ASYNC) {
            try {
                Method m = Entity.class.getMethod("teleportAsync", Location.class);
                return (CompletableFuture<Boolean>) m.invoke(entity, target);
            } catch (Throwable ignored) {
            }
        }
        CompletableFuture<Boolean> future = new CompletableFuture<>();
        runEntity(entity, () -> {
            try {
                future.complete(entity.teleport(target));
            } catch (Throwable t) {
                future.complete(false);
            }
        });
        return future;
    }

    @SuppressWarnings("unchecked")
    public CompletableFuture<Chunk> getChunkAsync(World world, int chunkX, int chunkZ) {
        if (world == null) {
            return CompletableFuture.completedFuture(null);
        }
        if (PAPER_CHUNK_ASYNC) {
            try {
                Method m = World.class.getMethod("getChunkAtAsync", int.class, int.class);
                return (CompletableFuture<Chunk>) m.invoke(world, chunkX, chunkZ);
            } catch (Throwable ignored) {
            }
        }
        CompletableFuture<Chunk> future = new CompletableFuture<>();
        Location loc = new Location(world, (chunkX << 4) + 8, 64, (chunkZ << 4) + 8);
        runLocation(loc, () -> {
            try {
                future.complete(world.getChunkAt(chunkX, chunkZ));
            } catch (Throwable t) {
                future.complete(null);
            }
        });
        return future;
    }

    public void cancelAll() {
        if (FOLIA) {
            try {
                Object global = Bukkit.getServer().getClass().getMethod("getGlobalRegionScheduler").invoke(Bukkit.getServer());
                global.getClass().getMethod("cancelTasks", Plugin.class).invoke(global, plugin);
            } catch (Throwable ignored) {
            }
            try {
                Object async = Bukkit.getServer().getClass().getMethod("getAsyncScheduler").invoke(Bukkit.getServer());
                async.getClass().getMethod("cancelTasks", Plugin.class).invoke(async, plugin);
            } catch (Throwable ignored) {
            }
            return;
        }
        Bukkit.getScheduler().cancelTasks(plugin);
    }

    private CancellableTask wrapFoliaTask(Object scheduledTask) {
        if (scheduledTask == null) {
            return () -> {};
        }
        return () -> {
            try {
                scheduledTask.getClass().getMethod("cancel").invoke(scheduledTask);
            } catch (Throwable ignored) {
            }
        };
    }

    @FunctionalInterface
    public interface CancellableTask {
        void cancel();
    }
}
