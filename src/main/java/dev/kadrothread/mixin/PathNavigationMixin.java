package dev.kadrothread.mixin;

import dev.kadrothread.KadroThread;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PathNavigation.class)
public abstract class PathNavigationMixin {
    @Inject(method = "recomputePath", at = @At("HEAD"))
    private void kadro$trackAsyncRecompute(CallbackInfo ci) {
        if (KadroThread.getConfig().asyncPathfinding) {
            KadroThread.getTelemetry().recordAsyncPath();
        }
    }
}
