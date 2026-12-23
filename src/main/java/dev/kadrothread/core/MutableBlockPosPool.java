package dev.kadrothread.core;

import net.minecraft.core.BlockPos;

/**
 * Переиспользуемые мутабельные координаты на поток — убирает миллионы мелких аллокаций в минуту.
 */
public final class MutableBlockPosPool {
    private static final ThreadLocal<BlockPos.MutableBlockPos> SCRATCH =
        ThreadLocal.withInitial(BlockPos.MutableBlockPos::new);
    private static final ThreadLocal<double[]> VEC_SCRATCH =
        ThreadLocal.withInitial(() -> new double[4]);

    private MutableBlockPosPool() {}

    public static BlockPos.MutableBlockPos get(int x, int y, int z) {
        return SCRATCH.get().set(x, y, z);
    }

    public static double[] vector4() {
        return VEC_SCRATCH.get();
    }
}
