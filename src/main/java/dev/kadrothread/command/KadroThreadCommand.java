package dev.kadrothread.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import dev.kadrothread.KadroThread;
import dev.kadrothread.core.ThreadPoolManager;
import dev.kadrothread.core.TickTelemetry;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public final class KadroThreadCommand {
    private KadroThreadCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("kadrothread")
            .requires(src -> src.hasPermission(2))
            .then(Commands.literal("status").executes(ctx -> {
                ThreadPoolManager pool = KadroThread.getThreadPoolManager();
                TickTelemetry tel = KadroThread.getTelemetry();
                String msg = String.format(
                    "[%s] MSPT: %.2f мс | TPS: %.1f | Потоки: %d | Очередь: %d | Батчи: %d | Async-пути: %d",
                    "KadroThread",
                    tel.getAverageMspt(),
                    tel.getEstimatedTps(),
                    pool.getWorkerCount(),
                    pool.getQueuedTaskCount(),
                    tel.getEntityBatches(),
                    tel.getAsyncPaths()
                );
                ctx.getSource().sendSuccess(() -> Component.literal(msg), false);
                return 1;
            }))
            .then(Commands.literal("reload").executes(ctx -> {
                KadroThread.reloadConfig();
                ctx.getSource().sendSuccess(() -> Component.literal("[KadroThread] Конфигурация перезагружена."), false);
                return 1;
            }))
            .then(Commands.literal("threads")
                .then(Commands.argument("count", IntegerArgumentType.integer(1, 32))
                    .executes(ctx -> {
                        int count = IntegerArgumentType.getInteger(ctx, "count");
                        KadroThread.getConfig().autoDetectThreads = false;
                        KadroThread.getConfig().workerThreads = count;
                        KadroThread.getConfig().save();
                        KadroThread.reloadConfig();
                        ctx.getSource().sendSuccess(
                            () -> Component.literal("[KadroThread] Установлено потоков: " + count + " (полный перезапуск пула после рестарта)."),
                            false
                        );
                        return 1;
                    })))
        );
    }
}
