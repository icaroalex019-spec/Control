package com.entitycontrol.network;

import com.entitycontrol.EntityControlMod;
import com.entitycontrol.config.EntityConfigManager;
import com.entitycontrol.config.EntityRule;
import com.entitycontrol.server.EntityScanner;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Canal de rede do mod + utilitário de envio dos dados para a GUI. */
public final class NetworkHandler {
    private static final String PROTOCOL = "1";
    public static final int SYNC_BATCH = 40;
    public static final int SAVE_BATCH = 16;

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(EntityControlMod.MOD_ID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private static boolean registered;

    private NetworkHandler() {}

    public static synchronized void register() {
        if (registered) return;
        registered = true;
        int id = 0;
        CHANNEL.registerMessage(id++, SyncDataPacket.class, SyncDataPacket::encode, SyncDataPacket::decode,
                SyncDataPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, SaveConfigPacket.class, SaveConfigPacket::encode, SaveConfigPacket::decode,
                SaveConfigPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    /** Monta a lista (entidades vivas + drops + estado atual) e envia ao jogador em lotes. */
    public static void sendEntityData(ServerPlayer player, boolean openScreen) {
        MinecraftServer server = player.server;
        List<EntityPayload> all = new ArrayList<>();
        for (EntityType<?> type : EntityScanner.getLivingTypes(server)) {
            ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(type);
            if (key == null) continue;
            String id = key.toString();
            EntityRule rule = EntityConfigManager.getRule(id);
            boolean spawn = rule == null || rule.naturalSpawnEnabled;
            List<String> disabled = rule == null ? List.of() : rule.disabledLootEntries;
            all.add(new EntityPayload(id, spawn, EntityScanner.getDrops(server, type), disabled));
        }

        int total = Math.max(1, (all.size() + SYNC_BATCH - 1) / SYNC_BATCH);
        for (int i = 0; i < total; i++) {
            int from = Math.min(all.size(), i * SYNC_BATCH);
            int to = Math.min(all.size(), from + SYNC_BATCH);
            SyncDataPacket pkt = new SyncDataPacket(i == 0, i == total - 1, openScreen, new ArrayList<>(all.subList(from, to)));
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), pkt);
        }
    }
}
