package com.entitycontrol.events;

import com.entitycontrol.EntityControlMod;
import com.entitycontrol.command.ModCommands;
import com.entitycontrol.config.EntityConfigManager;
import com.entitycontrol.server.EntityScanner;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Ciclo de vida do servidor, comandos e integração com o /reload vanilla. */
@Mod.EventBusSubscriber(modid = EntityControlMod.MOD_ID)
public final class ServerEvents {
    private ServerEvents() {}

    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent event) {
        EntityConfigManager.load();
        EntityScanner.clearCache();
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        EntityScanner.clearCache();
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        ModCommands.register(event.getDispatcher());
    }

    /** O /reload vanilla também recarrega o EntityControl (datapacks + nossa config). */
    @SubscribeEvent
    public static void onAddReloadListener(AddReloadListenerEvent event) {
        event.addListener((ResourceManagerReloadListener) manager -> {
            EntityConfigManager.load();
            EntityScanner.clearCache();
            EntityControlMod.LOGGER.info("[EntityControl] Recarregado junto com /reload");
        });
    }
}
