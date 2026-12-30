package com.economycore.storage;

import org.bukkit.configuration.file.FileConfiguration;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;
import redis.clients.jedis.JedisPubSub;

import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Lazy-loaded Jedis backend so RedisSyncService never triggers ClassNotFoundException
 * when Jedis is not installed on single-server setups.
 */
final class RedisJedisBackend {

    private final String serverId = UUID.randomUUID().toString();
    private final JedisPool pool;
    private final String channel;
    private final BiConsumer<String, String> messageHandler;
    private volatile boolean running = true;
    private Thread subThread;

    RedisJedisBackend(FileConfiguration dbConfig, BiConsumer<String, String> messageHandler) {
        this.messageHandler = messageHandler;
        String host = dbConfig.getString("REDIS.HOST", "127.0.0.1");
        int port = dbConfig.getInt("REDIS.PORT", 6379);
        String password = dbConfig.getString("REDIS.PASSWORD", "");
        this.channel = dbConfig.getString("REDIS.CHANNEL", "economycore:sync");

        JedisPoolConfig cfg = new JedisPoolConfig();
        cfg.setMaxTotal(8);
        if (password != null && !password.isBlank()) {
            this.pool = new JedisPool(cfg, host, port, 3000, password);
        } else {
            this.pool = new JedisPool(cfg, host, port, 3000);
        }
        startSubscriber();
    }

    private void startSubscriber() {
        subThread = new Thread(() -> {
            while (running && pool != null && !pool.isClosed()) {
                try (Jedis jedis = pool.getResource()) {
                    jedis.subscribe(new JedisPubSub() {
                        @Override
                        public void onMessage(String ch, String message) {
                            int p1 = message.indexOf('|');
                            int p2 = p1 >= 0 ? message.indexOf('|', p1 + 1) : -1;
                            if (p1 < 0 || p2 < 0) return;
                            String origin = message.substring(0, p1);
                            if (serverId.equals(origin)) return;
                            String type = message.substring(p1 + 1, p2);
                            String payload = message.substring(p2 + 1);
                            messageHandler.accept(type, payload);
                        }
                    }, channel);
                } catch (Throwable ignored) {
                    if (running) {
                        try {
                            Thread.sleep(3000L);
                        } catch (InterruptedException e) {
                            break;
                        }
                    }
                }
            }
        }, "EconomyCore-RedisSub");
        subThread.setDaemon(true);
        subThread.start();
    }

    String getChannel() {
        return channel;
    }

    void publish(String type, String payload) {
        if (pool == null || pool.isClosed()) return;
        try (Jedis jedis = pool.getResource()) {
            jedis.publish(channel, serverId + "|" + type + "|" + payload);
        } catch (Throwable ignored) {
        }
    }

    void close() {
        running = false;
        if (subThread != null) subThread.interrupt();
        if (pool != null && !pool.isClosed()) pool.close();
    }

    static RedisJedisBackend tryCreate(FileConfiguration dbConfig, BiConsumer<String, String> handler, Logger logger) {
        try {
            return new RedisJedisBackend(dbConfig, handler);
        } catch (Throwable t) {
            logger.log(Level.WARNING, "Failed to initialize Redis sync; continuing in single-server mode.", t);
            return null;
        }
    }
}
