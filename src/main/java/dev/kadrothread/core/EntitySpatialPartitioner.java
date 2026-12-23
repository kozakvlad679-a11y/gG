package dev.kadrothread.core;

import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Разделяет сущности по непересекающимся регионам 4x4 чанка (шахматная фаза),
 * чтобы сталкивающиеся сущности никогда не обрабатывались параллельно.
 */
public final class EntitySpatialPartitioner {
    private static final int REGION_SHIFT = 6; // 64 блока = 4 чанка

    public static List<List<Entity>> partitionEvenPhase(Iterable<Entity> entities, int maxBatchSize) {
        Map<Long, List<Entity>> buckets = new HashMap<>();
        for (Entity entity : entities) {
            if (entity == null || entity.isRemoved()) continue;
            int rx = entity.getBlockX() >> REGION_SHIFT;
            int rz = entity.getBlockZ() >> REGION_SHIFT;
            long key = (((long) rx) << 32) ^ (rz & 0xffffffffL);
            buckets.computeIfAbsent(key, ignored -> new ArrayList<>(Math.min(maxBatchSize, 32))).add(entity);
        }

        List<List<Entity>> batches = new ArrayList<>(buckets.size());
        for (List<Entity> regionEntities : buckets.values()) {
            batches.add(regionEntities);
        }
        return batches;
    }
}
