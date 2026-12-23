package dev.kadrothread;

import dev.kadrothread.config.ModConfig;
import dev.kadrothread.core.ThreadPoolManager;
import dev.kadrothread.core.TickTelemetry;
import dev.kadrothread.command.KadroThreadCommand;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * KadroThread — оптимизация и многопоточность для Minecraft 26.3 (Fabric, Java 25).
 */
public final class KadroThread implements ModInitializer {
    public static final String MOD_ID = "kadrothread";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static ModConfig config;
    private static ThreadPoolManager threadPoolManager;
    private static TickTelemetry telemetry;

    @Override
    public void onInitialize() {
        config = ModConfig.load();
        telemetry = new TickTelemetry();
        threadPoolManager = new ThreadPoolManager(config, telemetry);

        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            threadPoolManager.start(server);
            LOGGER.info("[{}] Пул запущен: {} рабочих потоков, барьер {}",
                MOD_ID, threadPoolManager.getWorkerCount(), config.barrierMode);
        });

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            LOGGER.info("[{}] Завершение рабочих потоков...", MOD_ID);
            threadPoolManager.shutdown();
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            KadroThreadCommand.register(dispatcher)
        );
        LOGGER.info("[{}] Инициализирован (Minecraft {}, Java {})",
            MOD_ID, "26.3", Runtime.version().feature());
    }

    public static ModConfig getConfig() {
        return config;
    }

    public static ThreadPoolManager getThreadPoolManager() {
        return threadPoolManager;
    }

    public static TickTelemetry getTelemetry() {
        return telemetry;
    }

    public static void reloadConfig() {
        config = ModConfig.load();
        if (threadPoolManager != null) {
            threadPoolManager.reconfigure(config);
        }
    }
}
