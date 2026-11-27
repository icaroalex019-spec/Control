package com.entitycontrol;

import com.entitycontrol.network.NetworkHandler;
import com.mojang.logging.LogUtils;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

/** Ponto de entrada do mod (client + server). */
@Mod(EntityControlMod.MOD_ID)
public class EntityControlMod {
    public static final String MOD_ID = "entitycontrol";
    public static final Logger LOGGER = LogUtils.getLogger();

    public EntityControlMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener(this::commonSetup);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        // Registro dos pacotes do SimpleChannel
        event.enqueueWork(NetworkHandler::register);
    }
}
