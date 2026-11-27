package com.entitycontrol.command;

import com.entitycontrol.config.EntityConfigManager;
import com.entitycontrol.network.NetworkHandler;
import com.entitycontrol.server.EntityScanner;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * /loot            -> abre a GUI (OP 2+)
 * /loot reload     -> recarrega entities.json e aplica na hora (OP 2+)
 * /entitycontrol   -> alias de /loot (evita conflito com o /loot vanilla)
 *
 * Observação: o /loot vanilla (give/insert/spawn/replace) continua funcionando; o Brigadier
 * mescla nossos nós no mesmo literal "loot". Já o /reload vanilla NÃO é sobrescrito: em vez
 * disso o mod se registra como reload listener (ver ServerEvents) e recarrega junto com ele.
 */
public final class ModCommands {
    private ModCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(build("loot"));
        dispatcher.register(build("entitycontrol"));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> build(String name) {
        return Commands.literal(name)
                .requires(src -> src.hasPermission(2))
                .executes(ctx -> openGui(ctx.getSource()))
                .then(Commands.literal("reload")
                        .requires(src -> src.hasPermission(2))
                        .executes(ctx -> reload(ctx.getSource())));
    }

    private static int openGui(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        NetworkHandler.sendEntityData(player, true);
        return 1;
    }

    private static int reload(CommandSourceStack src) {
        EntityConfigManager.load();
        EntityScanner.clearCache(); // força reler loot tables na próxima abertura da GUI
        int count = EntityConfigManager.ruleCount();
        src.sendSuccess(() -> Component.translatable("entitycontrol.msg.reloaded", count), true);
        return 1;
    }
}
