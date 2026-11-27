package com.entitycontrol.network;

import com.entitycontrol.EntityControlMod;
import com.entitycontrol.config.EntityConfigManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Cliente -> Servidor. Só carrega entidades alteradas (limite de 32 KiB por pacote C2S),
 * em lotes. commit=true no último lote grava o JSON em disco.
 * A aplicação em memória é imediata: não é preciso reiniciar nem usar /reload.
 */
public record SaveConfigPacket(boolean commit, List<Change> changes) {

    public record Change(String id, boolean spawnEnabled, List<String> disabled) {}

    private static final int MAX_CHANGES = 256;

    public static void encode(SaveConfigPacket p, FriendlyByteBuf buf) {
        buf.writeBoolean(p.commit);
        buf.writeVarInt(p.changes.size());
        for (Change c : p.changes) {
            buf.writeUtf(c.id, 256);
            buf.writeBoolean(c.spawnEnabled);
            EntityPayload.writeStrings(buf, c.disabled);
        }
    }

    public static SaveConfigPacket decode(FriendlyByteBuf buf) {
        boolean commit = buf.readBoolean();
        int n = buf.readVarInt();
        if (n < 0 || n > MAX_CHANGES) throw new IllegalArgumentException("Lote grande demais: " + n);
        List<Change> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            String id = buf.readUtf(256);
            boolean spawn = buf.readBoolean();
            list.add(new Change(id, spawn, EntityPayload.readStrings(buf)));
        }
        return new SaveConfigPacket(commit, list);
    }

    public static void handle(SaveConfigPacket pkt, Supplier<NetworkEvent.Context> sup) {
        NetworkEvent.Context ctx = sup.get();
        ctx.enqueueWork(() -> {
            ServerPlayer sender = ctx.getSender();
            if (sender == null) return;
            // Nunca confie no cliente: revalida a permissão no servidor
            if (!sender.hasPermissions(2)) {
                EntityControlMod.LOGGER.warn("[EntityControl] {} tentou salvar config sem permissão", sender.getName().getString());
                return;
            }
            for (Change c : pkt.changes) {
                ResourceLocation id = ResourceLocation.tryParse(c.id);
                if (id == null || !ForgeRegistries.ENTITY_TYPES.containsKey(id)) continue;
                List<String> valid = new ArrayList<>();
                for (String s : c.disabled) {
                    ResourceLocation item = ResourceLocation.tryParse(s);
                    if (item != null) valid.add(item.toString());
                }
                EntityConfigManager.apply(id.toString(), c.spawnEnabled, valid);
            }
            if (pkt.commit) {
                EntityConfigManager.save();
                sender.sendSystemMessage(Component.translatable("entitycontrol.msg.saved"));
            }
        });
        ctx.setPacketHandled(true);
    }
}
