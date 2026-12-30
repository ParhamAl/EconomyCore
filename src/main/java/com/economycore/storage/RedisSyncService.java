package com.economycore.storage;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.function.BiConsumer;
import java.util.logging.Logger;

/**
 * Optional Redis Pub/Sub cross-server synchronization service.
 * Included free out of the box (replaces EconomySMP Core Enterprise paid tier!).
 * Never imports Jedis directly so single-server setups work cleanly without Jedis on the classpath.
 */
public final class RedisSyncService {

    private final FileConfiguration dbConfig;
    private final Logger logger;
    private volatile boolean enabled;
    private volatile Object backend; // RedisJedisBackend when REDIS.ENABLED=true and Jedis is present
    private BiConsumer<String, String> messageHandler = (type, payload) -> {};

    public RedisSyncService(FileConfiguration dbConfig, Logger logger) {
        this.dbConfig = dbConfig;
        this.logger = logger;
    }

    public void setMessageHandler(BiConsumer<String, String> messageHandler) {
        this.messageHandler = messageHandler != null ? messageHandler : (t, p) -> {};
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void init() {
        if (!dbConfig.getBoolean("REDIS.ENABLED", false)) {
            enabled = false;
            return;
        }
        try {
            Class.forName("redis.clients.jedis.JedisPool");
            RedisJedisBackend jedisBackend = RedisJedisBackend.tryCreate(dbConfig, messageHandler, logger);
            if (jedisBackend != null) {
                this.backend = jedisBackend;
                this.enabled = true;
                logger.info("Redis cross-server sync enabled on channel: " + jedisBackend.getChannel());
            } else {
                this.enabled = false;
            }
        } catch (ClassNotFoundException e) {
            this.enabled = false;
            logger.warning("REDIS.ENABLED is true, but Jedis is not present on the classpath. Running in single-server mode.");
        }
    }

    public void publish(String type, String payload) {
        if (!enabled || backend == null) {
            return;
        }
        try {
            ((RedisJedisBackend) backend).publish(type, payload);
        } catch (Throwable ignored) {
        }
    }

    public void close() {
        enabled = false;
        if (backend != null) {
            try {
                ((RedisJedisBackend) backend).close();
            } catch (Throwable ignored) {
            }
            backend = null;
        }
    }
}
