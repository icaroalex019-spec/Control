package com.entitycontrol.events;

import com.entitycontrol.EntityControlMod;
import com.entitycontrol.config.EntityConfigManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Set;

/**
 * Remove dos drops os itens desativados. Usar LivingDropsEvent (em vez de editar a
 * LootTable) funciona com qualquer fonte de drop: loot tables, datapacks, equipamento
 * e drops customizados de outros mods.
 */
@Mod.EventBusSubscriber(modid = EntityControlMod.MOD_ID)
public final class LootEvents {
    private LootEvents() {}

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide() || entity instanceof Player) return;

        ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
        if (key == null) return;
        Set<String> disabled = EntityConfigManager.getDisabledLoot(key.toString());
        if (disabled.isEmpty()) return;

        event.getDrops().removeIf(drop -> {
            ResourceLocation item = ForgeRegistries.ITEMS.getKey(drop.getItem().getItem());
            return item != null && disabled.contains(item.toString());
        });
    }
}
