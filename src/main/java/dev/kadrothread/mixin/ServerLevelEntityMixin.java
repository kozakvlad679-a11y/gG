package dev.kadrothread.mixin;

import dev.kadrothread.KadroThread;
import dev.kadrothread.core.EntitySpatialPartitioner;
import dev.kadrothread.core.TickBarrier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

@Mixin(ServerLevel.class)
public abstract class ServerLevelEntityMixin {
    @Shadow public abstract Iterable<Entity> getAllEntities();

    @Inject(method = "tick", at = @At("RETURN"))
    private void kadro$postEntityDispatch(BooleanSupplier shouldKeepTicking, CallbackInfo ci) {
        if (!KadroThread.getConfig().asyncEntities) return;

        int batchSize = KadroThread.getConfig().entityBatchSize;
        List<List<Entity>> regions = EntitySpatialPartitioner.partitionEvenPhase(getAllEntities(), batchSize);
        if (regions.size() < 2) return;

        List<Runnable> tasks = new ArrayList<>(regions.size());
        for (List<Entity> bucket : regions) {
            tasks.add(() -> {
                for (Entity entity : bucket) {
                    if (!entity.isRemoved()) {
                        entity.checkDespawn();
                    }
                }
                KadroThread.getTelemetry().recordEntityBatch();
            });
        }

        new TickBarrier(KadroThread.getConfig().barrierMode)
            .awaitAll(tasks, KadroThread.getThreadPoolManager().tickPool());
    }
}
