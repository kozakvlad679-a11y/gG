package dev.kadrothread.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ModConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("kadrothread-config");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH =
        FabricLoader.getInstance().getConfigDir().resolve("kadrothread.json");

    public boolean autoDetectThreads = true;
    public int workerThreads = 4;
    public int entityBatchSize = 64;
    public int asyncQueueDepth = 1024;
    public long watchdogTimeoutMs = 4000L;
    public String barrierMode = "ADAPTIVE_YIELD";
    public boolean enableTelemetry = true;

    // Автоматический пропуск конфликтующих миксинов
    public boolean compatSkipLithium = true;
    public boolean compatSkipC2me = true;
    public boolean compatSkipMoonrise = true;

    // Активные модули оптимизации
    public boolean parallelDimensions = true;
    public boolean asyncEntities = true;
    public boolean concurrentCollections = true;
    public boolean asyncChunkIo = true;
    public boolean randomTickOptimizer = true;
    public boolean asyncPathfinding = true;
    public boolean gcAllocationOpt = true;

    public int resolveWorkerCount() {
        int cores = Runtime.getRuntime().availableProcessors();
        if (autoDetectThreads) {
            return Math.max(2, Math.min(16, (int) Math.floor(cores * 0.75)));
        }
        return Math.max(1, Math.min(Math.max(2, cores * 2), workerThreads));
    }

    public static ModConfig load() {
        if (Files.exists(CONFIG_PATH)) {
            try (Reader reader = Files.newBufferedReader(CONFIG_PATH)) {
                ModConfig loaded = GSON.fromJson(reader, ModConfig.class);
                if (loaded != null) {
                    loaded.save();
                    return loaded;
                }
            } catch (IOException ex) {
                LOGGER.warn("Не удалось прочитать конфиг, применяются значения по умолчанию", ex);
            }
        }
        ModConfig defaults = new ModConfig();
        defaults.save();
        return defaults;
    }

    public void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            try (Writer writer = Files.newBufferedWriter(CONFIG_PATH)) {
                GSON.toJson(this, writer);
            }
        } catch (IOException ex) {
            LOGGER.error("Ошибка записи файла конфигурации {}", CONFIG_PATH, ex);
        }
    }
}
