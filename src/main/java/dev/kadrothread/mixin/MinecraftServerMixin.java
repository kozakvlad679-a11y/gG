package dev.kadrothread.mixin;

import dev.kadrothread.KadroThread;
import dev.kadrothread.core.TickBarrier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

@Mixin(MinecraftServer.class)
public abstract class MinecraftServerMixin {
    @Shadow public abstract Iterable<ServerLevel> getAllLevels();

    private long kadro$tickStartNanos;

    @Inject(method = "tickChildren", at = @At("HEAD"))
    private void kadro$onTickChildrenHead(BooleanSupplier hasTimeLeft, CallbackInfo ci) {
        this.kadro$tickStartNanos = System.nanoTime();
        KadroThread.getThreadPoolManager().heartbeat();
    }

    @Inject(method = "tickChildren", at = @At("TAIL"))
    private void kadro$onTickChildrenTail(BooleanSupplier hasTimeLeft, CallbackInfo ci) {
        // Откачиваем отложенные межмировые операции строго на главном потоке
        KadroThread.getThreadPoolManager().drainMainThreadQueue();

        if (KadroThread.getConfig().parallelDimensions) {
            List<Runnable> dimensionPrefetch = new ArrayList<>(3);
            for (ServerLevel level : getAllLevels()) {
                if (level.players().isEmpty()) continue;
                dimensionPrefetch.add(() -> level.getChunkSource().pollTask());
            }
            if (dimensionPrefetch.size() > 1) {
                new TickBarrier(KadroThread.getConfig().barrierMode)
                    .awaitAll(dimensionPrefetch, KadroThread.getThreadPoolManager().tickPool());
            }
        }

        long elapsed = System.nanoTime() - this.kadro$tickStartNanos;
        KadroThread.getTelemetry().recordTickDuration(elapsed);
    }
}
