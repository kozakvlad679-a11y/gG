package dev.kadrothread.core;

import dev.kadrothread.KadroThread;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

public final class AsyncPathDispatcher {
    private final AtomicInteger inFlight = new AtomicInteger(0);
    private final int maxInFlight;

    public AsyncPathDispatcher(int maxInFlight) {
        this.maxInFlight = Math.max(64, maxInFlight);
    }

    public <T> CompletableFuture<T> submit(Supplier<T> pathComputation) {
        if (inFlight.get() >= maxInFlight) {
            return CompletableFuture.completedFuture(null);
        }
        inFlight.incrementAndGet();
        KadroThread.getTelemetry().recordAsyncPath();
        return CompletableFuture.supplyAsync(pathComputation, KadroThread.getThreadPoolManager().tickPool())
            .whenComplete((result, error) -> inFlight.decrementAndGet());
    }

    public int activeRequests() {
        return inFlight.get();
    }
}
