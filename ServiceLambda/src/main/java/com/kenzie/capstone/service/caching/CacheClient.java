package com.kenzie.capstone.service.caching;

import com.kenzie.capstone.service.dependency.CachingModule;
import redis.clients.jedis.Jedis;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * Small wrapper around Redis. Jedis is not thread safe, so every call opens its own
 * connection and closes it when done.
 */
public class CacheClient {
    private final Supplier<Jedis> connections;

    public CacheClient() {
        this(CachingModule::provideJedis);
    }

    CacheClient(Supplier<Jedis> connections) {
        this.connections = connections;
    }

    public void setValue(String key, int seconds, String value) {
        checkNonNullKey(key);
        try (Jedis cache = connections.get()) {
            cache.setex(key, seconds, value);
        }
    }

    public Optional<String> getValue(String key) {
        checkNonNullKey(key);
        try (Jedis cache = connections.get()) {
            return Optional.ofNullable(cache.get(key));
        }
    }

    public void invalidate(String key) {
        checkNonNullKey(key);
        try (Jedis cache = connections.get()) {
            cache.del(key);
        }
    }

    private static void checkNonNullKey(String key) {
        if (key == null) {
            throw new IllegalArgumentException("Cache key must not be null");
        }
    }
}
