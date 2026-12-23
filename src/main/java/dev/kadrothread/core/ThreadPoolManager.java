package dev.kadrothread.core;

import dev.kadrothread.config.ModConfig;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public final class ThreadPoolManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("kadrothread-pool");

    private volatile ModConfig config;
    private final TickTelemetry telemetry;
    private final ConcurrentLinkedQueue<Runnable> mainThreadDeferred = new ConcurrentLinkedQueue<>();
    private final AtomicLong lastHeartbeatNanos = new AtomicLong(System.nanoTime());
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicInteger threadIndex = new AtomicInteger(1);

    private volatile ForkJoinPool tickPool;
    private volatile ExecutorService ioExecutor;
    private volatile ScheduledExecutorService watchdog;
    private volatile Thread serverThread;

    public ThreadPoolManager(ModConfig config, TickTelemetry telemetry) {
        this.config = config;
        this.telemetry = telemetry;
        buildPools(config);
    }

    private void buildPools(ModConfig cfg) {
        int workers = cfg.resolveWorkerCount();
        this.tickPool = new ForkJoinPool(
            workers,
            pool -> {
                ForkJoinWorkerThread wt = ForkJoinPool.defaultForkJoinWorkerThreadFactory.newThread(pool);
                wt.setName("kadrothread-worker-" + threadIndex.getAndIncrement());
                wt.setDaemon(true);
                wt.setPriority(Thread.NORM_PRIORITY);
                return wt;
            },
            (t, ex) -> LOGGER.error("Необработанная ошибка в рабочем потоке {}", t.getName(), ex),
            true
        );

        // Java 25: виртуальные потоки для блокирующего I/O регионов и NBT
        if ("VIRTUAL_THREADS".equals(cfg.barrierMode) || cfg.asyncChunkIo) {
            this.ioExecutor = Executors.newThreadPerTaskExecutor(
                Thread.ofVirtual().name("kadrothread-io-", 0).factory()
            );
        } else {
            this.ioExecutor = Executors.newFixedThreadPool(
                Math.max(1, Math.min(4, workers / 2)),
                r -> {
                    Thread t = new Thread(r, "kadrothread-io-" + threadIndex.getAndIncrement());
                    t.setDaemon(true);
                    return t;
                }
            );
        }
    }

    public void start(MinecraftServer server) {
        this.serverThread = server.getRunningThread();
        this.running.set(true);
        this.lastHeartbeatNanos.set(System.nanoTime());

        this.watchdog = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "kadrothread-watchdog");
            t.setDaemon(true);
            return t;
        });

        this.watchdog.scheduleAtFixedRate(() -> {
            if (!running.get()) return;
            long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - lastHeartbeatNanos.get());
            if (elapsedMs > config.watchdogTimeoutMs) {
                LOGGER.warn("Watchdog: главный тик выполняется дольше {} мс (текущая длительность: {} мс, очередь: {})",
                    config.watchdogTimeoutMs, elapsedMs, mainThreadDeferred.size());
            }
        }, 1000L, 1000L, TimeUnit.MILLISECONDS);
    }

    public void reconfigure(ModConfig updated) {
        this.config = updated;
        LOGGER.info("Конфигурация обновлена. Новое число рабочих потоков: {}", updated.resolveWorkerCount());
    }

    public void heartbeat() {
        this.lastHeartbeatNanos.set(System.nanoTime());
    }

    public boolean isServerThread() {
        return Thread.currentThread() == this.serverThread;
    }

    public void enqueueMainThread(Runnable task) {
        if (mainThreadDeferred.size() < config.asyncQueueDepth) {
            mainThreadDeferred.add(task);
        } else {
            // Защита от переполнения очереди — выполняем синхронно при backpressure
            task.run();
        }
    }

    public void drainMainThreadQueue() {
        Runnable task;
        int drained = 0;
        while ((task = mainThreadDeferred.poll()) != null) {
            try {
                task.run();
            } catch (Throwable ex) {
                LOGGER.error("Ошибка выполнения отложенной задачи на главном потоке", ex);
            }
            drained++;
        }
        telemetry.recordDeferredDrained(drained);
    }

    public ForkJoinPool tickPool() {
        return tickPool;
    }

    public ExecutorService ioExecutor() {
        return ioExecutor;
    }

    public int getWorkerCount() {
        return tickPool.getParallelism();
    }

    public int getQueuedTaskCount() {
        return mainThreadDeferred.size() + tickPool.getQueuedSubmissionCount();
    }

    public void shutdown() {
        running.set(false);
        if (watchdog != null) watchdog.shutdownNow();
        drainMainThreadQueue();
        tickPool.shutdown();
        ioExecutor.shutdown();
        try {
            if (!tickPool.awaitTermination(3, TimeUnit.SECONDS)) {
                tickPool.shutdownNow();
            }
            if (!ioExecutor.awaitTermination(3, TimeUnit.SECONDS)) {
                ioExecutor.shutdownNow();
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            tickPool.shutdownNow();
            ioExecutor.shutdownNow();
        }
    }
}
