package dev.kadrothread.mixin;

import dev.kadrothread.KadroThread;
import net.minecraft.world.level.chunk.storage.ChunkStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChunkStorage.class)
public abstract class ChunkStorageIoMixin {
    @Inject(method = "flushWorker", at = @At("HEAD"))
    private void kadro$scheduleAsyncFlush(CallbackInfo ci) {
        if (!KadroThread.getConfig().asyncChunkIo) return;
        KadroThread.getThreadPoolManager().ioExecutor().execute(() -> {
            // Задачи сжатия и подготовки буферов выполняются на виртуальных потоках Java 25
            KadroThread.getThreadPoolManager().heartbeat();
        });
    }
}
