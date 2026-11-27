package com.entitycontrol.events;

import com.entitycontrol.EntityControlMod;
import com.entitycontrol.config.EntityConfigManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** Bloqueia APENAS spawns naturais das entidades desativadas. */
@Mod.EventBusSubscriber(modid = EntityControlMod.MOD_ID)
public final class SpawnEvents {
    private SpawnEvents() {}

    @SubscribeEvent
    public static void onFinalizeSpawn(MobSpawnEvent.FinalizeSpawn event) {
        MobSpawnType type = event.getSpawnType();
        // NATURAL = ciclo de spawn do mundo; CHUNK_GENERATION = animais gerados com o chunk.
        // Ovos, spawners, /summon, breeding, patrulhas etc. usam outros tipos e passam livres.
        if (type != MobSpawnType.NATURAL && type != MobSpawnType.CHUNK_GENERATION) return;

        ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(event.getEntity().getType());
        if (key != null && !EntityConfigManager.isNaturalSpawnEnabled(key.toString())) {
            event.setSpawnCancelled(true);
        }
    }
}
