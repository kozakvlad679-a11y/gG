package dev.kadrothread.core;

import java.util.concurrent.atomic.AtomicLongArray;
import java.util.concurrent.atomic.LongAdder;

public final class TickTelemetry {
    private static final int WINDOW = 100;
    private final AtomicLongArray tickNanos = new AtomicLongArray(WINDOW);
    private final LongAdder tickCounter = new LongAdder();
    private final LongAdder entityBatches = new LongAdder();
    private final LongAdder asyncPaths = new LongAdder();
    private final LongAdder deferredDrained = new LongAdder();

    public void recordTickDuration(long nanos) {
        long idx = tickCounter.sum() % WINDOW;
        tickNanos.set((int) idx, nanos);
        tickCounter.increment();
    }

    public void recordEntityBatch() {
        entityBatches.increment();
    }

    public void recordAsyncPath() {
        asyncPaths.increment();
    }

    public void recordDeferredDrained(int count) {
        if (count > 0) deferredDrained.add(count);
    }

    public double getAverageMspt() {
        long count = Math.min(WINDOW, tickCounter.sum());
        if (count == 0) return 0.0;
        long total = 0L;
        for (int i = 0; i < count; i++) {
            total += tickNanos.get(i);
        }
        return (total / (double) count) / 1_000_000.0;
    }

    public double getEstimatedTps() {
        double mspt = getAverageMspt();
        if (mspt <= 0.0) return 20.0;
        return Math.min(20.0, 1000.0 / Math.max(50.0, mspt));
    }

    public long getEntityBatches() {
        return entityBatches.sum();
    }

    public long getAsyncPaths() {
        return asyncPaths.sum();
    }

    public long getDeferredDrained() {
        return deferredDrained.sum();
    }
}
