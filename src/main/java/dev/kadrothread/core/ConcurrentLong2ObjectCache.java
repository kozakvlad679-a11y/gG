package dev.kadrothread.core;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.locks.StampedLock;

/**
 * Потокобезопасный полосатый кэш (16 сегментов) с оптимистичным чтением без блокировки.
 */
public final class ConcurrentLong2ObjectCache<V> {
    private static final int STRIPES = 16;
    private static final int MASK = STRIPES - 1;

    private final StampedLock[] locks = new StampedLock[STRIPES];
    @SuppressWarnings("unchecked")
    private final Map<Long, V>[] tables = new Map[STRIPES];

    public ConcurrentLong2ObjectCache() {
        for (int i = 0; i < STRIPES; i++) {
            locks[i] = new StampedLock();
            tables[i] = new HashMap<>();
        }
    }

    private int stripe(long key) {
        return (int) ((key ^ (key >>> 32)) & MASK);
    }

    public V getOptimistic(long key) {
        int s = stripe(key);
        StampedLock lock = locks[s];
        long stamp = lock.tryOptimisticRead();
        V value = tables[s].get(key);
        if (!lock.validate(stamp)) {
            stamp = lock.readLock();
            try {
                value = tables[s].get(key);
            } finally {
                lock.unlockRead(stamp);
            }
        }
        return value;
    }

    public void put(long key, V value) {
        int s = stripe(key);
        long stamp = locks[s].writeLock();
        try {
            tables[s].put(key, value);
        } finally {
            locks[s].unlockWrite(stamp);
        }
    }

    public void remove(long key) {
        int s = stripe(key);
        long stamp = locks[s].writeLock();
        try {
            tables[s].remove(key);
        } finally {
            locks[s].unlockWrite(stamp);
        }
    }

    public void clear() {
        for (int i = 0; i < STRIPES; i++) {
            long stamp = locks[i].writeLock();
            try {
                tables[i].clear();
            } finally {
                locks[i].unlockWrite(stamp);
            }
        }
    }
}
