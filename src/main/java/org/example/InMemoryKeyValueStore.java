package org.example;

import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryKeyValueStore {

    private final ConcurrentHashMap<String, Entity> store = new ConcurrentHashMap<>();

    // Immutable entity (important for thread safety reasoning)
    static class Entity {
        final String value;
        final long ttlMillis;      // store consistently in millis
        final Instant startTime;

        Entity(String value, long ttlSeconds) {
            this.value = value;
            this.ttlMillis = ttlSeconds * 1000;
            this.startTime = Instant.now();
        }

        boolean isExpired(Instant now) {
            return now.isAfter(startTime.plusMillis(ttlMillis));
        }
    }

    // ---------- PUT (no TTL) ----------
    public void put(String key, String value) {
        store.put(key, new Entity(value, Long.MAX_VALUE)); // effectively no expiry
    }

    // ---------- PUT (with TTL) ----------
    public void put(String key, String value, long ttlSeconds) {
        store.put(key, new Entity(value, ttlSeconds));
    }

    // ---------- DELETE ----------
    public void delete(String key) {
        store.remove(key);
    }

    // ---------- GET (lazy TTL eviction) ----------
    public String get(String key) {
        return store.computeIfPresent(key, (k, node) -> {
            Instant now = Instant.now();

            if (node.isExpired(now)) {
                // safe conditional remove (prevents removing newer value)
                store.remove(key, node);
                return null;
            }
            return node;
        }) == null ? null:store.get(key).value;
    }
}
