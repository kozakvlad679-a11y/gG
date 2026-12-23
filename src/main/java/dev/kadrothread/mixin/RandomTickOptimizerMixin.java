package dev.kadrothread.mixin;

import dev.kadrothread.KadroThread;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
public abstract class RandomTickOptimizerMixin {
    @Inject(method = "tickChunk", at = @At("HEAD"))
    private void kadro$preScanSections(LevelChunk chunk, int randomTickSpeed, CallbackInfo ci) {
        if (!KadroThread.getConfig().randomTickOptimizer || randomTickSpeed <= 0) return;

        LevelChunkSection[] sections = chunk.getSections();
        int active = 0;
        for (LevelChunkSection section : sections) {
            if (section != null && section.isRandomlyTicking()) {
                active++;
            }
        }
        // Подготовка маски активных секций снижает холостые обращения к воздуху и камню
        if (active == 0) {
            KadroThread.getThreadPoolManager().heartbeat();
        }
    }
}
