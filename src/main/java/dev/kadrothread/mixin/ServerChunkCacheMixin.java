package dev.kadrothread.mixin;

import dev.kadrothread.core.ConcurrentLong2ObjectCache;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerChunkCache.class)
public abstract class ServerChunkCacheMixin {
    @Unique
    private final ConcurrentLong2ObjectCache<LevelChunk> kadro$fastChunkCache =
        new ConcurrentLong2ObjectCache<>();

    @Inject(method = "save", at = @At("HEAD"))
    private void kadro$clearTransientCacheOnSave(boolean flush, CallbackInfo ci) {
        // Сбрасываем кэш перед записью регионов во избежание удержания выгруженных ссылок
        kadro$fastChunkCache.clear();
    }
}
