package dev.kadrothread.core;

import dev.kadrothread.config.ModConfig;
import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

public final class KadroThreadMixinPlugin implements IMixinConfigPlugin {
    private static final Logger LOGGER = LoggerFactory.getLogger("kadrothread-mixin");
    private ModConfig config;
    private boolean hasLithium;
    private boolean hasC2me;
    private boolean hasMoonrise;

    @Override
    public void onLoad(String mixinPackage) {
        this.config = ModConfig.load();
        FabricLoader loader = FabricLoader.getInstance();
        this.hasLithium = loader.isModLoaded("lithium");
        this.hasC2me = loader.isModLoaded("c2me");
        this.hasMoonrise = loader.isModLoaded("moonrise");
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.endsWith("RandomTickOptimizerMixin") && hasLithium && config.compatSkipLithium) {
            LOGGER.info("Обнаружен Lithium — пропуск RandomTickOptimizerMixin во избежание конфликта");
            return false;
        }
        if ((mixinClassName.endsWith("ChunkStorageIoMixin") || mixinClassName.endsWith("ServerChunkCacheMixin"))
                && hasC2me && config.compatSkipC2me) {
            LOGGER.info("Обнаружен C2ME — пропуск {} во избежание конфликта", mixinClassName);
            return false;
        }
        if (mixinClassName.endsWith("ServerLevelEntityMixin") && hasMoonrise && config.compatSkipMoonrise) {
            LOGGER.info("Обнаружен Moonrise — пропуск ServerLevelEntityMixin во избежание конфликта");
            return false;
        }
        return true;
    }

    @Override public String getRefMapperConfig() { return null; }
    @Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
    @Override public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}
