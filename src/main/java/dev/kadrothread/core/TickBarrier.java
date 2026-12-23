package dev.kadrothread.core;

import java.util.Collection;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.locks.LockSupport;

/**
 * Легковесный барьер синхронизации фаз тика без лишних аллокаций.
 */
public final class TickBarrier {
    private final String mode;

    public TickBarrier(String mode) {
        this.mode = mode;
    }

    public void awaitAll(Collection<Runnable> tasks, ForkJoinPool pool) {
        if (tasks.isEmpty()) return;
        CompletableFuture<?>[] futures = new CompletableFuture<?>[tasks.size()];
        int i = 0;
        for (Runnable task : tasks) {
            futures[i++] = CompletableFuture.runAsync(task, pool);
        }

        CompletableFuture<Void> all = CompletableFuture.allOf(futures);
        if ("STRICT_SYNC".equals(mode)) {
            all.join();
            return;
        }

        // Адаптивное ожидание снижает пиковые задержки планировщика ОС
        int spin = 0;
        while (!all.isDone()) {
            if (spin < 64) {
                Thread.onSpinWait();
            } else if ("ADAPTIVE_YIELD".equals(mode) && spin < 128) {
                Thread.yield();
            } else {
                LockSupport.parkNanos(50_000L);
            }
            spin++;
        }
        all.join();
    }
}
