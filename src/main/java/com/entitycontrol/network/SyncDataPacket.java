package com.entitycontrol.network;

import com.entitycontrol.client.ClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Servidor -> Cliente. A lista completa vai em lotes (limite de ~1 MiB por pacote);
 * o cliente só abre/atualiza a GUI ao receber o lote com last=true.
 */
public record SyncDataPacket(boolean first, boolean last, boolean openScreen, List<EntityPayload> entities) {

    public static void encode(SyncDataPacket p, FriendlyByteBuf buf) {
        buf.writeBoolean(p.first);
        buf.writeBoolean(p.last);
        buf.writeBoolean(p.openScreen);
        buf.writeVarInt(p.entities.size());
        for (EntityPayload e : p.entities) e.write(buf);
    }

    public static SyncDataPacket decode(FriendlyByteBuf buf) {
        boolean first = buf.readBoolean();
        boolean last = buf.readBoolean();
        boolean open = buf.readBoolean();
        int n = buf.readVarInt();
        List<EntityPayload> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) list.add(EntityPayload.read(buf));
        return new SyncDataPacket(first, last, open, list);
    }

    public static void handle(SyncDataPacket pkt, Supplier<NetworkEvent.Context> sup) {
        NetworkEvent.Context ctx = sup.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.onSync(pkt)));
        ctx.setPacketHandled(true);
    }
}
