package com.entitycontrol.server;

import com.entitycontrol.EntityControlMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Descobre quais EntityTypes são LivingEntity (vanilla + mods) e quais drops
 * cada uma pode ter. O resultado fica em cache até um reload/parada do servidor.
 */
public final class EntityScanner {
    private static volatile List<EntityType<?>> livingTypes;
    private static final Map<ResourceLocation, List<String>> DROPS = new ConcurrentHashMap<>();

    private EntityScanner() {}

    public static void clearCache() {
        livingTypes = null;
        DROPS.clear();
    }

    public static synchronized List<EntityType<?>> getLivingTypes(MinecraftServer server) {
        List<EntityType<?>> cached = livingTypes;
        if (cached != null) return cached;

        ServerLevel level = server.overworld();
        List<EntityType<?>> result = new ArrayList<>();
        for (EntityType<?> type : ForgeRegistries.ENTITY_TYPES.getValues()) {
            if (type == EntityType.PLAYER || type == EntityType.ARMOR_STAND) continue;
            Entity probe = null;
            try {
                // Instancia uma "sonda" (nunca adicionada ao mundo) para checar a classe real
                probe = type.create(level);
                if (probe instanceof LivingEntity && !(probe instanceof ArmorStand) && !(probe instanceof Player)) {
                    result.add(type);
                }
            } catch (Throwable t) {
                EntityControlMod.LOGGER.debug("[EntityControl] Não foi possível sondar {}", type, t);
            } finally {
                if (probe != null) {
                    try { probe.discard(); } catch (Throwable ignored) { }
                }
            }
        }
        result.sort(Comparator.comparing((EntityType<?> t) -> String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(t))));
        livingTypes = result;
        return result;
    }

    public static List<String> getDrops(MinecraftServer server, EntityType<?> type) {
        ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(type);
        if (key == null) return List.of();
        List<String> cached = DROPS.get(key);
        if (cached != null) return cached;

        ResourceLocation table = type.getDefaultLootTable();
        List<String> drops = BuiltInLootTables.EMPTY.equals(table) ? List.of() : LootTableScanner.scan(server, table);
        DROPS.put(key, drops);
        return drops;
    }
}
